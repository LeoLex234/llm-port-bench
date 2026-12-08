# M 題答案：偶發的發電量錯誤

## 1. 根本原因

- `src/mcsim/SolarPanel.java:33`：`countClearCells()` 用 `world.canSeeSky(...)` 判斷每一格頭頂是否有天空。
- `src/mcsim/World.java:105-107` → `src/mcsim/LevelLightView.java:22-24`：`canSeeSky` 讀的是 `LightEngine.getSkyLevel`，也就是「已經算好的」天空光值（`Chunk` 裡的 `skyLight`），要求值等於 15。
- `src/mcsim/World.java:68-80`：`setBlock` 放擋板時，`LightEngine.onBlockChanged`（`src/mcsim/LightEngine.java:76-78`）只把 `SKY_COLUMN` 任務排進佇列，並不立即重算。
- `src/mcsim/LightEngine.java:96-110` `runUpdates(max)`：佇列只在每個 tick 結束時（`World.tick()`，`World.java:119`）依預算（`maxLightUpdatesPerTick`，預設 256）處理。

所以放擋板後、下一次 tick 處理佇列之前，`canSeeSky` 讀到的仍是舊的天空光值，擋板頭頂那格仍算「看得到天」，發電量還是 9 格。

為什麼只偶爾失敗：正常情況下，測試在放擋板後會立刻量，佇列裡只有這一個任務，可能恰好在 tick 內處理過或結果被其他路徑更新，因此看起來正確。當佇列積壓（日誌中的「Can't keep up」、大家同時炸東西產生大量光照任務）時，`runUpdates` 的預算會讓這個任務排在很多 tick 之後才處理，於是「要等一下才掉」「一秒內還是 9 格」。這與玩家回報的症狀完全吻合。測試輸出中的第一次失敗與第二次通過，符合佇列積壓量不同所造成的時序差異，但我沒有看到測試原始碼，這一點只是推論。

## 2. 怎麼修

- `src/mcsim/World.java:109-112`（新增）：加入 `isSkyExposedNow(BlockPos)`，直接用同步更新的高度索引 `getHeight(x, z)` 判斷：`pos.y() >= getHeight(x, z)` 即為露天。`HeightMap` 在 `Chunk.setState` 時同步更新（`Chunk.java:46-52`），不會因佇列而落後。
- `src/mcsim/SolarPanel.java:33`：`countClearCells()` 改呼叫 `world.isSkyExposedNow(...)`。

邏輯等價性：天空光值經 `relightColumn` 計算，只要上方有 `opacity > 0` 的方塊，光值就會小於 15；`HeightMap` 的 `absorbsLight()`（`opacity > 0`）正是同一組方塊。超出建置高度時兩者都視為露天；未載入區塊時兩者也都視為露天（`ChunkSource.heightAt` 回 0，`LightEngine.getSkyLevel` 回 15）。y<0 時兩者都視為非露天。

我刻意沒有改 `canSeeSky` 本身，因為 `MobSpawner.java:75` 和 `GrassSystem.java:33` 也用它。日誌中玩家認為怪物生成與小麥延遲是正常的，改了全域行為可能會破壞那些功能。

## 3. 不確定之處

- 我沒有看到測試原始碼，也沒有執行測試（依規定），所以「測試 `solar.nineClearCellsAfterBaffleSameTick` 會通過」是根據程式碼推論，未實際驗證。
- 「兩次連跑結果不同」的確切機制我只推論為佇列積壓造成的時序差異。`LightEngine` 的佇列是 `LinkedHashSet`、`emitters` 是 `HashSet<BlockPos>`，但它們的迭代順序在相同輸入下是確定的（`BlockPos` 是 record，雜湊值固定）；我沒有找到其他隨機或牆鐘時間的來源。若測試框架本身有並行或計時因素，這部分可能還有別的原因。
- `canSeeSky` 本身仍是延遲的。怪物生成、作物/草地判斷在放置或移除方塊後仍會晚幾個 tick 才反應。我認為這符合日誌中玩家的預期，但如果測試或設計要求它們也要即時，就需要另外處理（例如讓 `canSeeSky` 也改用 `isSkyExposedNow`）。
- 日誌中「火把拿掉後怪物生成晚一點」和「農地屋頂後小麥多長一階」我視為正常延遲，沒有改動。
- `LightProbe.java:11` 的除錯輸出仍用 `canSeeSky`，不影響發電，我沒有改。
- `SolarPanel.getGeneration()` 的白天判斷與雨天減半（`SolarPanel.java:41-47`）我沒有檢查是否還有其他潛在問題，本次只處理發電格數的時序錯誤。
