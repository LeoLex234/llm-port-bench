# M 題：偶發的發電量錯誤

## 1. 根本原因

**`src\mcsim\LevelLightView.java:22-24`**（修改前的 `isSkyVisible`）：天空可見性是讀 `LightEngine` 存的天空光值（`engine.getSkyLevel(pos) >= MAX_LIGHT`），而不是讀即時的方塊高度索引。

相關的延遲機制：

- `src\mcsim\World.java:68-80`：`setBlock` 只呼叫 `lightEngine.onBlockChanged`，後者在 `src\mcsim\LightEngine.java:76-78` 只把 `SKY_COLUMN` 任務排進佇列。天空光值不會在放方塊的當下更新。
- `src\mcsim\World.java:119`：天空光值只在 `tick()` 結尾由 `lightEngine.runUpdates(maxLightUpdatesPerTick)` 處理，每 tick 預算是 `World.java:12` 的 256 個任務。
- `src\mcsim\LightEngine.java:96-110`：佇列是 `LinkedHashSet`，先進先出。擋板所在欄的任務排在其他任務後面時，要等前面的任務處理完才會輪到它。

**為什麼只偶爾失敗：** 正常情況下佇列是空的或很短，擋板欄的任務在第一個 tick 就被處理。佇列積壓時（日誌中的「Can't keep up ... 40 ticks behind」、大家炸東西的時候，一次放很多方塊造成大量 `SKY_COLUMN` 任務），擋板欄的任務可能要排很多 tick 才會被處理。在那段時間裡 `SolarPanel.countClearCells`（`src\mcsim\SolarPanel.java:29-39`）讀到的仍是舊的天空光值，所以發電量還是 9 格。這和日誌「卡的時候要等幾秒才掉、不卡的時候立刻掉」的描述一致。

## 2. 怎麼修

只改 `src\mcsim\LevelLightView.java` 的 `isSkyVisible`，改為讀 `ChunkSource.heightAt`（底層是 `HeightMap`）：

```java
public boolean isSkyVisible(BlockPos pos) {
    if (pos.y() < 0) {
        return false;
    }
    if (pos.y() >= Chunk.HEIGHT) {
        return true;
    }
    return pos.y() >= chunks.heightAt(pos.x(), pos.z());
}
```

`HeightMap`（`src\mcsim\HeightMap.java`）的註解寫明它「在方塊變動時同步更新」，`Chunk.setState` 會在放方塊時立即呼叫它，所以不需要等光照佇列。語意與舊版一致：`pos` 及其上方沒有任何吸光方塊才為 true。

- `HeightMap.getHeight` = 最高吸光方塊的 y + 1，所以 `pos.y() >= getHeight` 等同於 `pos` 及以上沒有吸光方塊。
- 吸光判定一致：`absorbsLight()` 是 `opacity > 0`，而 `relightColumn` 中只要 opacity > 0 天空光就會小於 15。
- 邊界情況與舊版相同：未載入的區塊視為可見（y 在 `[0, HEIGHT)` 範圍內）；`y < 0` 為不可見；`y >= HEIGHT` 為可見。

這樣擋板放下或拿掉的當下，`canSeeSky` 就會反映最新狀態，不受光照佇列積壓影響。

**沒有動的部分：** `LightEngine`、`World`、`GrassSystem`、`MobSpawner` 的程式碼都沒有改。`brightness()`（方塊光加天空光）仍然是延遲更新的。

## 3. 不確定之處

- **沒有執行任何測試或編譯**（依題目規定），以上都是讀程式碼推論的結果。
- **為什麼第二次會通過，我沒有找到確定的來源。** 測試原始碼沒有提供。光照路徑中我沒有找到隨機數、時間或雜湊順序等不確定來源：`LinkedHashSet` 依插入順序迭代，`Task` 的雜湊值不影響順序。兩次執行的差異很可能來自測試框架的時序或測試之間的狀態，我無法從題目資料確認。
- **副作用：** `canSeeSky` 現在是即時的，所以 `GrassSystem.tick`（草地枯萎條件中的 `!canSeeSky`）與 `MobSpawner.shouldBurn`（白天曝露的怪物燒死）的時機也會變成即時。這符合設計意圖，但如果 `grass.case*` 或 `mobs.case*` 測試依賴舊的延遲行為，可能會失敗。
- **日誌中其他描述我沒有修改：**
  - 「拿掉火把後怪物生成晚一點恢復」：怪物生成的亮度來自方塊光，方塊光本來就是延遲更新（`LightEngine.runUpdates` 的設計），我判斷這是預期行為，沒有修改。但我沒有查證原版 Galacticraft 是否也如此。
  - 「農地加屋頂後小麥多長一階」：我沒有深入追查 `CropSystem`，沒有修改。
- **`LightProbe` 與 `WorldStats` 讀的仍是延遲的天空光值**，它們顯示的值在積壓時仍可能與 `canSeeSky` 不一致。這些是診斷工具，我沒有改。
