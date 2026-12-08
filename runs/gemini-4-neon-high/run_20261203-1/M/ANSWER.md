# M 題解答：偶發的發電量錯誤

## 1. 根本原因

- **問題位置（修改前）**：`src/mcsim/LevelLightView.java:22-24`（特別是第 23 行）

```java
/** True if nothing that absorbs light is above the position. */
public boolean isSkyVisible(BlockPos pos) {
    return engine.getSkyLevel(pos) >= LightEngine.MAX_LIGHT;
}
```

### 呼叫鏈與原因分析
1. 太陽能板計算未被遮擋的格數時，`SolarPanel.countClearCells()`（`src/mcsim/SolarPanel.java:29-39`，第 33 行）對 3×3 每格上方一格呼叫 `world.canSeeSky(center.offset(dx, 1, dz))`。
2. `World.canSeeSky(BlockPos pos)`（`src/mcsim/World.java:105-107`）委派給 `lightView.isSkyVisible(pos)`。
3. 放置擋板時，`World.setBlock(BlockPos pos, BlockState state)`（`src/mcsim/World.java:68-80`）會做兩件事：
   - 第 77 行呼叫 `c.setState(...)`，在 `Chunk.setState`（`src/mcsim/Chunk.java:46-52`，第 50 行）**同步**呼叫 `heights.onBlockSet(...)`（`src/mcsim/HeightMap.java:33-48`），立刻更新該欄位的最高吸光方塊高度（`HeightMap`）。
   - 第 78 行呼叫 `lightEngine.onBlockChanged(pos, old, state)`（`src/mcsim/LightEngine.java:68-83`），但這裡**不會立刻重算天空光**，只會把 `Task(Kind.SKY_COLUMN, pos.x(), 0, pos.z())` 塞進 FIFO 佇列 `queue`（第 77 行）。
4. 真正重算天空光（`relightColumn`）要等到 `World.tick()`（`src/mcsim/World.java:114-120`）結尾執行 `lightEngine.runUpdates(maxLightUpdatesPerTick)`（第 119 行，預設預算 `maxLightUpdatesPerTick = 256`，見第 12 行）時，才會從佇列依序取出處理。
5. 然而 `LevelLightView` 雖然在建構時就已經持有 `private final ChunkSource chunks;`（`src/mcsim/LevelLightView.java:5`），卻完全沒使用它，反而讓 `isSkyVisible(pos)` 去讀 `engine.getSkyLevel(pos) >= LightEngine.MAX_LIGHT`（`src/mcsim/LightEngine.java:47-56`，讀取 `Chunk.skyLight` 陣列中尚未更新的舊值，預設為 15）。

### 為什麼只是偶爾失敗
- **佇列不塞車時（正常／負載低）**：若擋板放下去時，`LightEngine` 佇列中排在它前面的待處理任務少於當個 tick 的預算 `maxLightUpdatesPerTick`，那在同一個 tick 呼叫 `world.tick()` 結尾的 `lightEngine.runUpdates(maxLightUpdatesPerTick)` 就會把這筆 `SKY_COLUMN` 任務處理完，把 `skyLight` 降到 `< 15`，此時 `isSkyVisible` 就會剛好回傳 `false`，`countClearCells()` 回傳 `8`（測試碰巧通過，也對應玩家回報「伺服器不卡的時候一放上去就立刻少一格」）。
- **佇列積壓超過單 tick 預算時（爆炸／大量方塊更動／負載高，或在 `runUpdates` 執行前查詢）**：擋板的 `SKY_COLUMN` 任務排在 FIFO 佇列尾端；該 tick 的 `maxLightUpdatesPerTick` 預算被前面的任務用完，擋板這欄的 `relightColumn` 被延後到後續 tick 才執行。在這段期間 `Chunk.skyLight` 仍是舊值 `15`，導致 `isSkyVisible(pos)` 誤判為 `true`，`SolarPanel.countClearCells()` 回傳 `9` 而非 `8`（對應 `FAIL solar.nineClearCellsAfterBaffleSameTick: expected 8 but was 9`，以及玩家在爆炸卡頓時看到的「擋板放上去後一秒內量到的還是 9 格都能發電，過幾秒才變」）。

### 關於 `evidence/game-log.txt` 中非 bug 的現象
- **農地蓋屋頂後小麥多長一階才停**：`CropSystem.onScheduledTick`（`src/mcsim/CropSystem.java:40`）依賴 `world.getBrightness(pos)`（使用 `LightEngine` 計算的光照），且 `World.tick()` 中 `scheduler.runDue(this)`（`src/mcsim/World.java:118`）在 `lightEngine.runUpdates(...)`（第 119 行）之前執行，因此屬於延遲光照引擎與排程順序下的正常設計行為。
- **火把拿掉後怪物生成晚一點才恢復**：`MobSpawner.canSpawnAt`（`src/mcsim/MobSpawner.java:56`）同樣依賴 `world.getBrightness(pos)`，需等 `LightEngine` 處理 `BLOCK_REGION` 任務後亮度才下降，亦為設計上預期的延遲。

---

## 2. 怎麼修

只修改 `src/mcsim/LevelLightView.java`，將 `isSkyVisible(BlockPos pos)`（第 22-24 行）改為直接查詢同步維護的 `HeightMap`（透過既有的 `chunks.heightAt(...)`）：

```java
/** True if nothing that absorbs light is above the position. */
public boolean isSkyVisible(BlockPos pos) {
    return pos.y() >= chunks.heightAt(pos.x(), pos.z());
}
```

### 正確性與邊界檢查
- **與光照收斂後完全等價**：`HeightMap` 追蹤欄位中最高 `BlockState.absorbsLight()`（`opacity > 0`）的方塊，`chunks.heightAt(x, z)` 回傳 `top + 1`（空欄為 `0`）。而 `LightEngine.relightColumn`（`src/mcsim/LightEngine.java:112-126`）從頂往下扣減 `opacity`，某格 `skyLight == 15` 成立若且唯若該格與其上方都沒有任何 `opacity > 0` 的方塊，即 `pos.y() >= top + 1 == chunks.heightAt(pos.x(), pos.z())`。
  - 透明方塊（如 `GLASS`，`opacity == 0`）不計入 `HeightMap`，故玻璃下仍為 `true`。
  - 半吸光／不透光方塊（如 `LEAVES` `opacity == 1`、`STONE` `opacity == 15`）計入 `HeightMap`，故其所在格與其下方皆立即為 `false`；移除時 `HeightMap.onBlockSet` 會同步往下掃描更新，恢復為 `true`。
- **邊界條件**：
  - `pos.y() < 0`：`heightAt` 恆 `>= 0`，結果為 `false`（與原 `getSkyLevel` 回傳 `0` 一致）。
  - `pos.y() >= Chunk.HEIGHT`：`heightAt` 最大為 `Chunk.HEIGHT`，結果為 `true`（與原 `getSkyLevel` 回傳 `MAX_LIGHT` 一致）。
  - 未載入的區塊：`chunks.heightAt` 回傳 `0`（不觸發建立區塊），`pos.y() >= 0` 時為 `true`、`pos.y() < 0` 時為 `false`（與原 `getSkyLevel` 一致）。
  - 負數座標：`ChunkSource.heightAt` 使用 `x >> 4`、`z >> 4` 與 `x & 15`、`z & 15`，與 `BlockPos`／`World.setBlock` 完全一致。
- **不破壞其他系統**：`LightEngine` 的非同步佇列與每 tick 預算機制、`skyLight()`、`blockLight()`、`brightness()` 都未改動，農作物、怪物生成／清除、日光感測器、溫室等系統行為皆保持不變。

---

## 3. 不確定之處

1. **未檢視測試原始碼且依規則未執行編譯／測試**：無法直接確認 `solar.nineClearCellsAfterBaffleSameTick` 在同一個建置連跑兩次時「第一次失敗、第二次通過」的具體測試實作細節（例如是否以未固定種子的隨機數製造爆炸／方塊變更使佇列長度落於 `maxLightUpdatesPerTick` 附近，或其他非決定性條件）；只能依程式碼與 `evidence/game-log.txt` 推斷根本機制在於 `isSkyVisible` 依賴 `LightEngine` 延遲佇列。
2. **受限於工具無法列出完整目錄**：本環境無內建列目錄與全域搜尋工具且禁止執行終端指令，我是依類別引用與 `test-output.txt` 測試前綴逐一以 `read_file` 閱讀了 `src/mcsim/` 下 31 個 Java 檔；雖然已完整追蹤 `SolarPanel` → `World` → `LevelLightView` → `LightEngine` / `ChunkSource` / `HeightMap` 的整條路徑，但無法 100% 擔保 `src/` 中不存在未被這些類別引用到的其他檔案。
3. **`World.canSeeSky` 的其他既有呼叫端**：修正 `LevelLightView.isSkyVisible` 會同時讓 `MobSpawner.shouldBurn()`（`src/mcsim/MobSpawner.java:75`）與 `GrassSystem.tick()`（`src/mcsim/GrassSystem.java:33`）立刻讀到最新遮擋狀態。`GrassSystem` 仍有 `world.getBrightness(above) < DIE_BRIGHTNESS` 把關應無回歸，而 `MobSpawner.shouldBurn` 在有遮蔽時立刻停止燃燒也符合預期；但若隱藏測試中有刻意斷言 `MobSpawner.shouldBurn` 會因光照佇列延遲而繼續燃燒的案例，則可能受影響。
4. **`DaylightSensor` 與 `SolarPanel` 其他細節未更動**：`DaylightSensor.getSignal()`（`src/mcsim/DaylightSensor.java:19`）讀的是 `world.getSkyLight(pos)`（0..15 光照值而非布林可見性），仍走 `LightEngine` 延遲更新；`SolarPanel.countClearCells()` 也未額外檢查 `center.offset(dx, 0, dz)` 是否仍為 `Blocks.SOLAR_CELL`。兩者皆依原設計與既通過測試保留不動。
