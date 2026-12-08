# ANSWER — M 題：偶發的發電量錯誤

## 1. 根本原因

- **`src/mcsim/LevelLightView.java:22-23`**（`isSkyVisible`）用 `engine.getSkyLevel(pos) >= MAX_LIGHT` 判斷「頭頂有沒有被擋住」，讀的是光照引擎**已經算好、存在 chunk 裡的天空光**。
- 呼叫路徑：`SolarPanel.countClearCells()`（`SolarPanel.java:33`）→ `World.canSeeSky()`（`World.java:105-106`）→ `LevelLightView.isSkyVisible()`。
- 光照不是同步更新的。`World.setBlock()`（`World.java:78`）只會呼叫 `LightEngine.onBlockChanged()`，把一個 `SKY_COLUMN` 任務排進佇列（`LightEngine.java:76-78`）。佇列要等 `World.tick()` 最後的 `lightEngine.runUpdates(maxLightUpdatesPerTick)`（`World.java:119`）才處理，而且每 tick 最多處理 256 個任務。佇列是先進先出的 `LinkedHashSet`。

**為什麼只是偶爾失敗：** 擋板放下後，太陽能板能不能立刻少一格，要看那時佇列裡已經積了多少光照工作。
- 佇列幾乎是空的時候（伺服器不卡），擋板那一欄的任務在當個 tick 結束就處理完，量到 8 格，測試通過。
- 前面剛有爆炸、地形生成、大量放拆方塊時，會排進幾百個以上的任務。擋板的任務排在後面，超出當 tick 的處理上限，要等幾個 tick 才輪到。這段期間存的天空光還是 15，所以量到 9 格，測試就失敗（`expected 8 but was 9`）。
- 玩家回報完全對得上：在大家炸東西、伺服器卡（`Can't keep up! ... 40 ticks behind`）的時候，擋板放上去一秒內還是 9 格；不卡的時候一放就少一格。測試會時好時壞，是因為跑到這個測試時，前面累積的光照佇列長度不一定相同。

## 2. 怎麼修

`isSkyVisible` 改用 `HeightMap`（top-block index）來判斷：

```java
public boolean isSkyVisible(BlockPos pos) {
    return pos.y() >= chunks.heightAt(pos.x(), pos.z());
}
```

- `HeightMap` 在 `Chunk.setState()` 裡**同步**更新（`Chunk.java:50`），所以放下擋板的當下就會反映出來，跟光照佇列的長度無關。
- 光照穩定時，結果和原本的判斷完全一樣。`relightColumn` 從上往下走，每經過一格就扣掉該格的 opacity，所以「天空光 == 15」等於「這格與上方都沒有 opacity > 0 的方塊」。這也正是 `pos.y() >= top + 1` 的意思。
- 邊界情況也一致：
  - chunk 沒載入時，高度是 0，y ≥ 0 都算看得到天空（原本是天空光 15）。
  - y < 0 時看不到天空。
  - y ≥ 128 時看得到天空。
- 天空光數值本身、`getBrightness()`（作物生長、怪物生成、草地都用它）仍然走原本的延遲光照，沒有改變。

只改了 `src/mcsim/LevelLightView.java`。

## 3. 不確定之處

- **其他用到 `canSeeSky` 的地方也一起變成即時了**：`MobSpawner.shouldBurn`（怪物在陽光下燃燒）、`GrassSystem.tick`（草地變泥土的條件之一）、`WorldStats.skyExposure`、`LightProbe`。我認為「頭頂有沒有被擋」本來就應該即時，但如果某個隱藏測試刻意驗證這些地方要延遲，結果可能會不同。草地那邊另外還要求 `getBrightness < 4`，這個仍然是延遲的。
- **日誌裡我判斷不是 bug、所以沒動的部分**：
  - 「蓋了屋頂以後小麥還多長一階」：作物用的是 `getBrightness()`（延遲光照），生長又是每 20 tick 才檢查一次，玩家也認為這是正常的。
  - 「火把拿掉後怪物生成晚一點才恢復」：方塊光是延遲更新的，屬於預期中的延遲。
- `LightEngine` 每 tick 的處理上限，以及 `relightRegion` 每次都掃整個 29×29 區域，在大量爆炸時效能很差。這是伺服器會卡的原因之一，但不是這次的正確性 bug，所以沒有改。
- 測試原始碼沒有提供，也不能編譯或跑測試，所以這個修正還沒實際跑過測試。
