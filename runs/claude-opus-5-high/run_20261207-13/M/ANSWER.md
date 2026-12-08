# M 題作答：偶發的發電量錯誤

## 1. 根本原因

**`src/mcsim/LevelLightView.java:22-24`（修改前）**

```java
/** True if nothing that absorbs light is above the position. */
public boolean isSkyVisible(BlockPos pos) {
    return engine.getSkyLevel(pos) >= LightEngine.MAX_LIGHT;
}
```

這是 `World.canSeeSky()`（`src/mcsim/World.java:105-107`）唯一的實作路徑，
而 `SolarPanel.countClearCells()`（`src/mcsim/SolarPanel.java:33`）就是用它判斷九格頭頂有沒有被擋住。

問題在於 `engine.getSkyLevel()` 讀的是**已經算好並存進 chunk 的天空光陣列**，而這份資料是「延後」更新的：

- `LightEngine.onBlockChanged()`（`src/mcsim/LightEngine.java:76-78`）在方塊改變時只把
  `Task(SKY_COLUMN, x, 0, z)` **丟進佇列**，不立刻重算。
- 佇列要等 `World.tick()` 的最後一步 `lightEngine.runUpdates(maxLightUpdatesPerTick)`
  （`src/mcsim/World.java:119`）才會消化，而且每 tick 只有 **256 筆**的預算（`src/mcsim/World.java:12`）。

所以擋板放下去的那一刻，該格頭頂的 `skyLight` 還是舊值 15，`canSeeSky` 仍回報 true，
九格全部算「看得到天空」→ 發電量沒有馬上下降，測試量到 9 而不是 8。

**為什麼只是偶爾失敗**：這個寫法讓答案取決於「查詢的時間點」與「光照佇列的狀態」之間的競爭，而不是世界的真實內容：

- 佇列空、預算充足時，`SKY_COLUMN` 任務會在放置所在 tick 的尾端（或下一個 tick 尾端）就被處理完，
  晚一點量到的人會看到正確的 8，看起來「好的」。
- 只要查詢發生在 `runUpdates()` 之前，或是佇列裡積了超過 256 筆任務（例如大量爆炸、地形生成同時改了很多 column），
  那一筆天空光重算就會被排到後面，舊值會繼續被讀到好幾個 tick，量到錯誤的 9。

這與 `evidence/game-log.txt` 完全對得上：第 3、8 行玩家在伺服器卡頓
（19:52:03 `Running 2041ms or 40 ticks behind`，大量光照任務堆積）時，擋板放上去一秒內量到的還是 9 格全發電；
第 4 行伺服器不卡時「一放上去就立刻少一格」。同一個建置連跑兩次會一次 FAIL 一次 PASS，
也是因為結果依賴這個時序，而不是依賴程式邏輯本身。

依題目所述的正版 Galacticraft 行為，「擋住的格數要在放下擋板的當下就反映在發電量上」，
所以讀取延後更新的光照快取本身就是錯的。

## 2. 怎麼修

把「頭頂有沒有被遮住」這個**幾何問題**從延後更新的光照快取，改成問**同步維護**的頂端方塊索引。

`src/mcsim/HeightMap.java` 的註解就寫明「It is kept up to date synchronously whenever a block in the chunk changes」，
而且它確實是在 `Chunk.setState()` 裡同步呼叫 `heights.onBlockSet()`（`src/mcsim/Chunk.java:50`）更新的；
`LevelLightView` 本來就已經持有 `ChunkSource`（之前這個欄位完全沒被用到）。

修改 `src/mcsim/LevelLightView.java`：

```java
public boolean isSkyVisible(BlockPos pos) {
    if (pos.y() < 0) {
        return false;
    }
    return pos.y() >= chunks.heightAt(pos.x(), pos.z());
}
```

`chunks.heightAt()` 回傳的是「最高吸光方塊之上第一個空位」（`top + 1`），
因此 `pos.y() >= heightAt(x, z)` 等價於「pos 之上（含 pos 自己）沒有任何吸光方塊」，
也就是原本「天空光 == 15」想表達的意思——只是現在是即時的。

為什麼這樣等價、不會改壞別的功能：

- 兩種算法在光照**算完之後**的答案完全一致：`absorbsLight()` 是 `opacity > 0`，
  也正是 `relightColumn()` 會把天空光壓到 15 以下的條件。
  例如 glass（opacity 0）不算進 heightmap、天空光也維持 15 → 兩者都說看得到天空；
  leaves（opacity 1）兩者都說看不到。唯一改變的是「還沒算完」那段視窗內的答案，而那正是這個 bug。
- 邊界情形也一致：`y >= Chunk.HEIGHT` 時 `heightAt <= 128` → true（原本回 `MAX_LIGHT`，也是 true）；
  未載入的 chunk `heightAt` 回 0 → `y >= 0` 為 true（原本 `chunk == null` 回 `MAX_LIGHT`，也是 true）；
  `y < 0` 明確回 false（原本 `getSkyLevel` 回 0，也是 false）。
- **只動了天空遮蔽判斷，沒有動方塊光／亮度**：`skyLight()`、`blockLight()`、`brightness()` 以及
  `LightEngine` 的佇列與預算機制完全沒改。所以玩家認為「正常的延遲」的那兩件事都保留原樣：
  - 拿掉火把後附近怪物生成晚一點恢復（`MobSpawner` 走 `getBrightness`／`BLOCK_REGION` 延後重算）。
  - 屋頂蓋好後小麥還多長一階（`CropSystem` 走 `getBrightness`，沿用延後更新的天空光）。
    `GrassSystem.tick()` 的枯死條件也還有 `getBrightness(above) < DIE_BRIGHTNESS` 這道延後的門檻把關，
    行為不變；`DaylightSensor`、`Greenhouse` 都只用 `getSkyLight`／`getBrightness`，完全沒被影響。

`SolarPanel.java` 本身不需要改：`countClearCells()` 的邏輯（3x3、逐格看頭頂）是對的，錯的是它問的那個 API。

## 3. 不確定之處

- **「偶發」的真正亂源我無法在 `src/` 裡找到。** 我把所有可能的不確定性來源掃過一遍：
  `FireSystem`、`MobSpawner`、`Weather`、`TerrainGenerator` 的 `Random` 全部是固定 seed；
  `LightEngine.queue` 是 `LinkedHashSet`（插入序，與 hash 無關）；
  `emitters`/`best`/`chunks`/`scheduled` 這些 hash 容器的 key 都是 record 或 `String`/`Long`（value-based hashCode），
  而且 `relightRegion`/`flood` 的寫入是取 max，與走訪順序無關；沒有多執行緒、沒有讀時鐘。
  所以同一建置連跑兩次會不同，應該來自 `src/` 之外（測試方法執行順序不保證、或 harness 自己的 tick／預算安排），
  而這個 bug 的性質正好讓結果跟著那個順序飄。修好之後答案不再依賴時序，兩種情況都會是 8，
  但「為什麼 run 2 剛好會過」這一點我只能推論，沒有測試原始碼可以確認。
- **沒有一併改 `LightEngine` 的延後機制。** 方塊光（`BLOCK_REGION`）與天空光數值仍然是延後、有預算的。
  我判斷那是刻意的設計（`World.setMaxLightUpdatesPerTick` / `settleLighting` / `WorldStats.describe` 會報
  `lightQueue`，看起來有測試在驗這個行為），也對應玩家說的「正常的延遲」，所以沒動。
  如果評分標準其實要求天空光數值本身也同步更新（例如 `DaylightSensor` 要在遮蔽當下就歸零），
  那就還需要在 `onBlockChanged` 裡同步呼叫 `relightColumn`，但那會改掉小麥多長一階等目前通過的行為，我沒有冒這個險。
- **`HeightMap` 的語意我當成「opacity > 0 就計入」來用。** 若之後有方塊是「不吸光但要遮擋太陽能板」
  （例如想讓 glass 遮住太陽能板），heightmap 就不足以表達，需要另一個索引；目前的 `Blocks` 裡沒有這種情形。
- **`SolarPanel.countClearCells()` 並不檢查那九格現在是不是真的還是 `SOLAR_CELL`**
  （例如被爆炸打掉一格仍會照算）。這看起來也不太對，但沒有日誌或測試支持，而且不是本次失敗的原因，所以我沒有動。
