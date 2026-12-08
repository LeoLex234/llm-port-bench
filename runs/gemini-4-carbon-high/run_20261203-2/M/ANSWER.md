# M 題作答：偶發的發電量錯誤

## 1. 根本原因

### 問題位置（修改前行號）
- **核心錯誤：`src/mcsim/LevelLightView.java:22-24`（第 `23` 行）**
  ```java
  public boolean isSkyVisible(BlockPos pos) {
      return engine.getSkyLevel(pos) >= LightEngine.MAX_LIGHT;
  }
  ```
  `LevelLightView` 建構時已注入 `ChunkSource chunks`（`src/mcsim/LevelLightView.java:5, 8-10`），原本就是為了回答只需區塊高度索引即可判定的天空遮擋查詢，但 `isSkyVisible` 卻沒有使用 `chunks`，反而去讀 `LightEngine` 尚未保證同步更新的 `skyLight` 快取陣列。

### 完整呼叫鏈與機制（修改前行號）
1. `SolarPanel.countClearCells()`（`src/mcsim/SolarPanel.java:29-39`，第 `33` 行）與 `getGeneration()`（`src/mcsim/SolarPanel.java:41-47`，第 `45` 行）透過 `world.canSeeSky(center.offset(dx, 1, dz))` 檢查 3x3 九格上方是否見天。
2. `World.canSeeSky(BlockPos)`（`src/mcsim/World.java:105-107`，第 `106` 行）轉呼 `lightView.isSkyVisible(pos)`。
3. 當玩家或測試呼叫 `World.setBlock(pos, state)`（`src/mcsim/World.java:68-80`）放下擋板時：
   - 第 `77` 行 `c.setState(...)`（`src/mcsim/Chunk.java:46-52`）會在第 `50` 行**同步更新**該欄最高遮光方塊索引 `HeightMap.onBlockSet(...)`（`src/mcsim/HeightMap.java:33-48`）。
   - 但第 `78` 行 `lightEngine.onBlockChanged(pos, old, state)`（`src/mcsim/LightEngine.java:68-83`）只會在第 `77` 行把 `new Task(Kind.SKY_COLUMN, pos.x(), 0, pos.z())` 排入 FIFO 佇列 `queue`（`LinkedHashSet`，第 `26` 行），**不會立刻重算 `Chunk.skyLight`**。
4. `Chunk.skyLight`（初始填為 `15`，見 `src/mcsim/Chunk.java:21`；由 `LightEngine.getSkyLevel` 於 `src/mcsim/LightEngine.java:47-56` 第 `55` 行讀取）要等到 `LightEngine.runUpdates(int max)`（`src/mcsim/LightEngine.java:96-110`）執行 `relightColumn`（第 `112-126` 行）後才會變成 `0`；而 `World.tick()`（`src/mcsim/World.java:114-120`）只在每個 tick 結尾（第 `119` 行）以配額 `maxLightUpdatesPerTick`（預設 `256`，可由 `setMaxLightUpdatesPerTick` 調整，見第 `12, 47-49` 行）消化佇列。

### 為什麼只是「偶爾失敗」
- `SolarPanel` 查詢擋板後的發電格數時，能不能看到最新的遮擋狀態，取決於**當下 `LightEngine.queue` 中該 `(x, z)` 欄位的 `SKY_COLUMN` 任務是否已被 `runUpdates` 消化**：
  - **正常／不卡頓時（如 Run 2 通過，以及 `game-log.txt` 中「伺服器不卡的時候一放上去就立刻少一格」）**：佇列積壓少、tick 執行快，光照更新配額足以在同一個 tick 內跑完該欄的 `relightColumn`，`skyLight` 更新為 `0`，`countClearCells()` 回傳 `8`。
  - **負載高／時序較慢時（如 Run 1 失敗，以及 `game-log.txt` 中爆炸頻繁與 `Can't keep up!` 卡頓時）**：大量方塊變動（例如 `ExplosionSystem.explode` 一次破壞數百格並排入大量 `SKY_COLUMN`／`BLOCK_REGION` 任務）排在擋板任務前面，或外部伺服器／測試迴圈依實際耗時（wall-clock 如 `System.nanoTime()`，受第一次執行時 JVM 冷啟動、JIT 編譯、GC 或系統排程抖動影響）動態縮減該 tick 的光照更新預算／時間片（或以非固定種子的隨機工作量超過單 tick 配額）。此時擋板所在欄位的 `SKY_COLUMN` 仍留在佇列尾端尚未執行，`engine.getSkyLevel` 讀到舊值 `15`，導致放下擋板後 `countClearCells()` 仍回傳 `9`。
- 相對地，`game-log.txt` 提到的另外兩個現象並**不是** bug：
  1. **農地蓋屋頂後小麥多長一階才停**：`World.tick()` 先執行 `scheduler.runDue(this)`（`World.java:118`）再執行 `lightEngine.runUpdates(...)`（`World.java:119`），且 `CropSystem` 依賴 `world.getBrightness(pos)`（含天空光與火把方塊光），受排程順序與光照佇列配額影響多長一階屬預期行為。
  2. **拆火把後怪物生成晚一點恢復**：`MobSpawner.canSpawnAt` 依賴 `getBrightness(pos)`，拆火把觸發的 `BLOCK_REGION` 重算本來就由 `LightEngine` 依配額延遲處理，不能把 `LightEngine` 改成同步重算以免破壞配額設計。

---

## 2. 怎麼修

修改 `src/mcsim/LevelLightView.java` 的 `isSkyVisible(BlockPos pos)`，改用 `LevelLightView` 原本就持有的 `ChunkSource chunks` 查詢同步維護的 `HeightMap`（與 `World.isRainingAt` 在 `src/mcsim/World.java:110` 的寫法一致）：

```java
public boolean isSkyVisible(BlockPos pos) {
    return pos.y() >= chunks.heightAt(pos.x(), pos.z());
}
```

### 為什麼這樣修正確且不影響其他功能
- **當下立即生效**：`Chunk.setState` 在 `World.setBlock` 當下就會同步呼叫 `HeightMap.onBlockSet` 更新最高吸光方塊高度（`absorbsLight()`，即 `opacity > 0`），無論是否已呼叫 `world.tick()`、也無論 `LightEngine.queue` 有多少積壓或配額多少，放下或移除擋板的瞬間 `canSeeSky` 與 `SolarPanel` 發電量都會立刻反映。
- **語意與邊界條件完全等價於原本光照穩定後的結果**：
  - 正常高度（`0 <= y < Chunk.HEIGHT`）：`pos.y() >= chunks.heightAt(x, z)` 為真 $\iff$ 最高吸光方塊 `top < pos.y()` $\iff$ 從 `pos.y()` 到頂部都沒有任何 `opacity > 0` 的方塊（`GLASS`、`SOLAR_CELL` 等 `opacity == 0` 不遮擋；`LEAVES` `opacity == 1` 與不透明方塊 `opacity == 15` 皆會遮擋；`pos` 本身若為吸光方塊亦回傳 `false`，符合 `GrassSystem.tick` 對 `!world.canSeeSky(above)` 的檢查）。
  - 邊界座標：`pos.y() < 0` 時因 `heightAt >= 0` 回傳 `false`；`pos.y() >= Chunk.HEIGHT` 時因 `heightAt <= Chunk.HEIGHT` 回傳 `true`；未載入區塊 `heightAt == 0`，對 `y >= 0` 回傳 `true`，皆與原本 `LightEngine.getSkyLevel` 一致。
- **保留 `LightEngine` 延遲配額機制**：`skyLight()`、`blockLight()`、`brightness()`、`pending()` 與 `maxLightUpdatesPerTick` 完全不變，不影響作物、怪物生成、日光感測器與光照佇列測試。

---

## 3. 不確定之處

1. **隱藏測試 `solar.nineClearCellsAfterBaffleSameTick` 觸發跨次差異的確切方式**：
   由於未提供測試原始碼，而 `src/mcsim/` 內所有類別在固定種子下皆為決定性邏輯，無法直接確認該測試是以 wall-clock 時間片控制 `LightEngine.runUpdates`／`setMaxLightUpdatesPerTick`（模擬 `game-log.txt` 的伺服器卡頓），還是在測試中使用未固定種子的隨機事件使光照佇列偶爾超過單 tick 配額。不過無論測試採用哪一種方式製造佇列未清空的視窗，改由同步的 `HeightMap` 判定 `isSkyVisible` 後，兩種情況都能徹底消除。
2. **`SolarPanel.countClearCells()` 未檢查 `SOLAR_CELL` 方塊本體是否仍存在（`src/mcsim/SolarPanel.java:29-39`）**：
   `ExplosionSystem.explode`（`src/mcsim/ExplosionSystem.java:21-23, 36-42`）會炸毀 `stone` 以外的所有方塊（包含 `solar_cell`）。若太陽能板本體被炸毀，`countClearCells()` 目前仍只檢查 `center.offset(dx, 1, dz)` 是否見天，不會檢查 `center.offset(dx, 0, dz)` 是否仍為 `Blocks.SOLAR_CELL`。因為不確定既有測試（如 `solar.case01..05`）是否會在未呼叫 `build()` 的情況下直接建立 `SolarPanel` 並查詢發電量，貿然加上方塊種類檢查可能破壞既有測試契約，故未修改。
3. **`PowerGrid.getLastProduced()` 的更新時機（`src/mcsim/PowerGrid.java:48-53`）**：
   修復後 `SolarPanel.countClearCells()`、`getGeneration()` 與 `produce()` 都會在 `setBlock` 當下立即改變；而 `PowerGrid.lastProduced` 顧名思義紀錄上一次 `PowerGrid.tick()` 結算的總發電量，需等下一次 `PowerGrid.tick()` 才會更新。這屬於電網離散結算設計（`grid.case01..03` 全過），因此保持不動。
4. **其他刻意維持原狀的簡化設計**：
   - `WorldSave.load`（`src/mcsim/WorldSave.java:48-66`）載入方塊後不像 `TerrainGenerator.generate` 會呼叫 `world.settleLighting()`，測試可能預期載入後光照仍在佇列中，故未更動。
   - `DaylightSensor`（`src/mcsim/DaylightSensor.java:18-21`）需要 `0..15` 的類比天空光強（例如樹葉下方為 `14`），因此仍應讀取 `world.getSkyLight(pos)` 而非 `canSeeSky`。
