# ANSWER

## 1. 根本原因

`src/mcsim/LevelLightView.java:22-24`（修改前）的 `isSkyVisible()` 用 `engine.getSkyLevel(pos) >= 15` 判斷「頭頂有沒有被擋」。`World.canSeeSky()`（`World.java:105-107`）呼叫它，`SolarPanel.countClearCells()`（`SolarPanel.java:33`）又靠它算發電格數。

`getSkyLevel()` 讀的是 chunk 裡存的天空光。這個值不是在 `setBlock` 當下更新的。`LightEngine.onBlockChanged()`（`LightEngine.java:76-78`）只是把 `SKY_COLUMN` 工作排進佇列。佇列要等 `World.tick()` 尾端的 `lightEngine.runUpdates(maxLightUpdatesPerTick)`（`World.java:119`）才處理，而且每 tick 最多處理 256 件（`World.java:12`）。

所以時序會影響結果：
- 擋板放下後，如果在 `tick()` 之前查詢，或佇列前面還積著別的工作（爆炸、大量方塊變更，也就是玩家回報的伺服器卡頓時），這一格的天空光還是舊的 15。
- 結果是 `countClearCells()` 多算，發電量遲遲不降，要等佇列跑到那個 task 才變。
- 佇列是否積壓、積壓多少，取決於前面做過什麼，不一定每次都一樣，所以測試 `solar.nineClearCellsAfterBaffleSameTick` 才會「有時 9 有時 8」。

## 2. 怎麼修

只改 `LevelLightView.isSkyVisible()`。改成讀 `HeightMap`（透過 `ChunkSource.heightAt`），判斷 `pos.y() >= 該欄第一個空位高度`。高度圖在 `Chunk.setState → HeightMap.onBlockSet` 裡是同步更新的，所以擋板放下的同一刻結果就正確，和燈光佇列的積壓無關。

邊界行為和原本一致：
- `y < 0` 回傳 false。
- 未載入的 chunk，`heightAt` 回傳 0，所以回傳 true，和原本對未載入 chunk 回傳 15 相同。
- `y >= HEIGHT` 回傳 true。

沒有動燈光引擎和 `getSkyLight()`。亮度、日光感測器仍然用延遲更新的天空光。

## 3. 不確定之處

- 我沒有測試原始碼，也不能編譯或執行，所以沒有驗證過修改。「`isSkyVisible` 與高度圖等價」是我讀程式碼推出來的結論。
- 高度圖追蹤的是 `opacity > 0` 的方塊。如果有半透明方塊（例如樹葉、水）擋在上面，新版會判定為被擋，舊版在燈光穩定後也是因為光 <15 而判定為被擋。兩者在穩定狀態下一致，但我沒有逐一檢查所有方塊的 opacity 定義。
- `GrassSystem`、`MobSpawner`、`WorldStats` 也用 `canSeeSky`，現在行為會變成即時的。我認為這符合預期，但沒有實際驗證。
- `DaylightSensor` 直接讀 `getSkyLight`，仍會有同樣的延遲。日誌沒有提到它，所以我沒有改。
- 日誌裡有兩項我認為不是 bug，所以沒有動：農地蓋屋頂後小麥多長一階，以及火把移除後怪物生成延遲恢復。這是依我讀日誌的判斷，沒有去查 `CropSystem` 和 `MobSpawner` 的實作。
- `LightEngine.onBlockChanged` 只在 opacity 改變時才排天空光工作，我沒有深入檢查這個條件。
- 佇列用 `LinkedHashSet<Task>` 去重，是否有其他遺漏的情況我沒有檢查。
