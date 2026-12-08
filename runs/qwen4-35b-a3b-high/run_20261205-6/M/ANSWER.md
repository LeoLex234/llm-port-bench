# ANSWER

## 1. 根本原因

**`src/mcsim/SolarPanel.java:33-41`（`countClearCells()`）→ `src/mcsim/World.java`（`canSeeSky`）→ `src/mcsim/LevelLightView.java:22-24`（`isSkyVisible`）**

`SolarPanel.countClearCells()` 用 `world.canSeeSky(...)` 判断每一格頭上有沒有被擋，而 `canSeeSky` →
`LevelLightView.isSkyVisible()` 讀的是 **LightEngine 快取的天空光數值**（`engine.getSkyLevel(pos) >= 15`）。

但這個快取值是**非同步**更新的：

- `World.setBlock()`（World.java）放下擋板時，只是透過 `LightEngine.onBlockChanged()`
  （LightEngine.java:74-90）把一個 `SKY_COLUMN` 任務**塞進佇列**，並不會立刻重算該行的天空光。
- 佇列要到 `World.tick()` 結尾（World.java:121-128）才由 `lightEngine.runUpdates(maxLightUpdatesPerTick)`
  消化，而且**每 tick 有 256 個任務的預算上限**。

因此「放下擋板的當下」，`getSkyLevel()` 回傳的仍是舊值 15，`countClearCells()` 還是數到 9 格。
要等某個 tick 結束、且該行的 `SKY_COLUMN` 任務在預算內被處理掉之後，發電量才会掉下來。

**為什麼「有時對、有時錯」**：量測結果取決於「計量當下，該行的天空光是否已經被補算過」——
這取决于計量與 `world.tick()` 的相對時機，以及佇列當下的積壓量（伺服器卡頓／爆炸等大量方块變動時，
256 的每-tick 預算要先消化其他任務，該行的任務被延後；不卡時幾乎下一個 tick 就補完）。
測試 `solar.nineClearCellsAfterBaffleSameTick` 在兩種時序下分別得到 9（錯）與 8（對），
所以同一個建置兩次跑會一敗一過；日誌中「不卡時立刻少一格、卡時過幾秒才掉」也是同一個原因。

（對照：`HeightMap`（src/mcsim/HeightMap.java）是**同步**維護的「每行最高吸光方块」索引，
註解也明說 "kept up to date synchronously whenever a block in the chunk changes"，
但 `isSkyVisible()` 原本沒有用它。）

## 2. 怎麼修

只改 `src/mcsim/LevelLightView.java` 的 `isSkyVisible()`：不再讀非同步的天空光快取，
改問同步維護的 `Chunk.HeightMap`——若該行的最高吸光方块（`getTop()`）低於查詢位置，
即表示頭頂沒有東西擋住天空，回傳 true。邊界行為與原本一致：

- `y >= Chunk.HEIGHT` → true（原本 `getSkyLevel` 回傳 15）；
- `y < 0` → false（原本回傳 0）;
- 區塊未載入 → true（原本 `getSkyLevel` 對 null chunk 回傳 15）。

這樣「能否看到天空」在 `setBlock()` 回傳的同一瞬間就是正確值（所有方块改動都經過
`Chunk.setState()` → `HeightMap.onBlockSet()`，索引永遠是新的），太陽能板放下擋板的當下
發電量就會反映擋住的格數，與原版 Galacticraft 的設計相符，也不再受光照佇列積壓／tick 預算影響。

沒有動 `LightEngine`、`World.tick()` 的顺序或其他系統：光照渲染數值（`getSkyLight`/`getBrightness`）
維持原本的延後補算設計。

## 3. 不確定之處

- **測試原始碼未提供**：我無法確知 `solar.nineClearCellsAfterBaffleSameTick` 計量的確切時序
  （例如是否有 `world.tick()`、是否用 `countClearCells()` 或 `getGeneration()`），但無論哪種時序，
  同步化的 `canSeeSky` 都應得到正確結果。
- **`MobSpawner.shouldBurn()` 也用到 `canSeeSky`**：修復後怪物日曬判定也變成即時精確。
  我認為這是正確方向（原版語義即如此），但若某測試刻意依賴旧的延遲行為，會受到影響——
  我判斷這種依賴不合理，故未特別迴避。
- **`World.tick()` 內 `scheduler.runDue()` 在 `lightEngine.runUpdates()` 之前**：排程tick（農作、火等）
  在同一 tick 內讀到的光照數值仍是上一輪的快取值。這是既有設計，動它風險較大，我没有改。
  日誌中「蓋屋頂後小麥多長一階才停」是 GLASS 的 opacity 為 0（玻璃透光），屬正常行為；
  「火把拿掉後怪物生成晚一點恢復」是方块光區域重算本来就排程化，也是正常延遲——这两點我判斷不是 bug。
- **`HeightMap` 以 `absorbsLight()`（opacity>0）為基準，`LightEngine.relightColumn` 以 `blocksLight()`
  （opacity>=15）歸零**：在本專案的方块表裡 opacity 只有 0 或 15，兩者一致；若将来加入
  0<opacity<15 的方块（如部分遮光的方块），`isSkyVisible` 的語義（有任何吸光即視為被擋）
  會與天空光的「衰減」語義略有差異，届时需要再確認。
- 未執行編譯與測試（依題目規則），改動僅為一個方法的多行替換，語意上與舊版對所有
  「全透明或全不透光」的既有方块情境等價。