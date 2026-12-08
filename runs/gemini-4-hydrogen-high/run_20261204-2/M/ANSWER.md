# M 題作答說明

## 1. 根本原因（檔案與行號以修改前為準）

### 真正出問題的位置
- `src/mcsim/LevelLightView.java:22-24`（`isSkyVisible(BlockPos pos)`）
- 相關呼叫鏈：`src/mcsim/SolarPanel.java:29-39`（`countClearCells()`）→ `src/mcsim/World.java:105-107`（`canSeeSky(BlockPos pos)`）→ `src/mcsim/LevelLightView.java:22-24`
- 非同步光照排隊：`src/mcsim/World.java:12,78,119` 與 `src/mcsim/LightEngine.java:68-83,96-110,112-126`

### 成因說明
1. `SolarPanel.countClearCells()`（`SolarPanel.java:33`）透過 `world.canSeeSky(center.offset(dx, 1, dz))` 判斷太陽能板每一格上方是否被擋住。
2. `World.canSeeSky(pos)` 委派給 `LevelLightView.isSkyVisible(pos)`。修改前，`LevelLightView.isSkyVisible(pos)`（`LevelLightView.java:23`）實作為：
   ```java
   return engine.getSkyLevel(pos) >= LightEngine.MAX_LIGHT;
   ```
   它去讀取 `LightEngine` 儲存在 `Chunk.skyLight` 中的快取天空亮度，而完全沒有使用建構子已經傳入、且未曾被用到的 `ChunkSource chunks`（`LevelLightView.java:5,8-11`）。
3. 當玩家或測試呼叫 `world.setBlock(...)` 放上擋板時：
   - `Chunk.setState(...)`（`Chunk.java:46-52`）會**同步**更新 `HeightMap`（`HeightMap.java:33-48`），把該欄最高吸光方塊高度即時記錄下來。
   - 但 `lightEngine.onBlockChanged(...)`（`LightEngine.java:76-78`）**只把 `SKY_COLUMN` 任務放進 `queue`**，並不會立刻重算 `Chunk.skyLight`。
   - `Chunk.skyLight` 只有在 `World.tick()` 最後呼叫 `lightEngine.runUpdates(maxLightUpdatesPerTick)`（`World.java:119`，預設預算 `maxLightUpdatesPerTick = 256`、`World.java:12`）時才會逐步消化佇列。

### 為什麼只是「有時對、有時錯」
- **平常（不卡頓 / 佇列小於預算）**：放置擋板後，當 tick 結束時 `lightEngine.runUpdates(256)` 就能把該欄的 `SKY_COLUMN` 任務處理掉，所以下一次讀取發電量時 `skyLight` 已經變成 0，看起來就像「立刻下降」。
- **卡頓或同 tick 立即檢查時**：
  - 若在同一 tick 放完擋板後、`lightEngine.runUpdates(...)` 尚未處理到該欄之前就呼叫 `countClearCells()` / `getGeneration()`，或系統中有大量方塊變動（例如玩家引爆大量方塊 `ExplosionSystem`，排進超過 256 筆 `SKY_COLUMN` / `BLOCK_REGION` 任務）導致該欄任務在 `LinkedHashSet` 佇列後方排隊延遲好幾個 tick，此時 `engine.getSkyLevel(pos)` 仍回傳舊值 `15`，使 `canSeeSky` 誤判為 `true`、`countClearCells()` 回傳 `9` 而非 `8`（對應 `evidence/test-output.txt` 的 `expected 8 but was 9` 及 `evidence/game-log.txt` 的卡頓回報）。

### 日誌中屬於正常行為（非 bug）的部分
- `evidence/game-log.txt` 第 5 行「農地蓋屋頂後小麥多長一階才停」與第 6 行「拿掉火把後怪物生成晚一點恢復」：兩者分別依賴 `world.getBrightness(pos)`（`CropSystem.java:40`、`MobSpawner.java:56`），使用的是 `LightEngine` 計算出的亮度；且 `World.tick()` 中 `scheduler.runDue(this)`（`World.java:118`）在 `lightEngine.runUpdates(...)`（`World.java:119`）之前執行，加上 `LightEngine` 本身有每 tick 預算限制，因此亮度變化有延遲是預期行為，不應取消 `LightEngine` 的延遲佇列機制。

---

## 2. 怎麼修

修改 `src/mcsim/LevelLightView.java` 的 `isSkyVisible(BlockPos pos)`（`src/mcsim/LevelLightView.java:22-24`），改用已同步維護的 `HeightMap`（透過 `chunks.heightAt(x, z)`）判斷位置上方是否沒有任何吸光方塊：

```java
    /** True if nothing that absorbs light is above the position. */
    public boolean isSkyVisible(BlockPos pos) {
        return pos.y() >= chunks.heightAt(pos.x(), pos.z());
    }
```

### 設計與影響檢查
- `HeightMap` 追蹤的是所有 `absorbsLight()`（`opacity > 0`）的方塊，包含 `STONE`（opacity 15）與 `LEAVES`（opacity 1），不包含 `AIR`、`GLASS`、`SOLAR_CELL`（opacity 0），並在 `Chunk.setState` 時同步更新。
- 當 `LightEngine` 光照完全結算後，`engine.getSkyLevel(pos) >= 15` 與 `pos.y() >= chunks.heightAt(pos.x(), pos.z())` 在所有情況（含未載入區塊、`y < 0`、`y >= Chunk.HEIGHT`、含樹葉或玻璃的欄位）下的結果完全一致，但後者不受 `LightEngine` 排程佇列與 tick 預算延遲影響。
- 保留了 `LightEngine` 的排程與 `maxLightUpdatesPerTick` 預算機制，不影響 `getSkyLight`、`getBlockLight`、`getBrightness` 與依賴它們的作物、樹苗、日光感測器、怪物生成亮暗判斷等系統。

---

## 3. 不確定之處

1. **未編譯與未執行測試**：依題目規則沒有執行 gradle、編譯或測試，因此僅透過靜態閱讀所有 `src/mcsim/*.java` 確認語法型別與邏輯相容性，實際編譯與全部 95 個測試案例是否通過須以評分腳本結果為準。
2. **`evidence/test-output.txt` 兩次執行結果不同的確切觸發方式**：由於測試原始碼未提供，無法確定 `solar.nineClearCellsAfterBaffleSameTick` 在原本程式碼下為何第一次失敗、第二次通過（例如測試內部是否使用了無固定種子的隨機數、背景爆炸/方塊負載使 `LightEngine` 佇列時而超過 256、或與執行時機/順序有關）。不過無論測試是在 `world.tick()` 前立即檢查，或是在有大量光影佇列積壓下執行 `world.tick()` 後檢查，改用 `chunks.heightAt` 皆為同步即時結果。
3. **其他 `canSeeSky` 呼叫點的預期行為**：除了 `SolarPanel` 外，`MobSpawner.shouldBurn`（`MobSpawner.java:75`）、`GrassSystem.tick`（`GrassSystem.java:33`）、`WorldStats.skyExposure`（`WorldStats.java:39`）及 `LightProbe.sample`（`LightProbe.java:11`）也呼叫 `world.canSeeSky(...)`。依各處註解與原版 Minecraft 設計，`canSeeSky` 皆應即時反映上方是否有遮蔽；但因看不到 `sim.case01..36` 等測試，無法 100% 確認是否有任何測試刻意預期 `MobSpawner.shouldBurn` 或 `WorldStats.skyExposure` 在未結算光照前仍回傳舊值。
4. **`SolarPanel.countClearCells()` 是否需檢查太陽能板方塊本身存在**：`SolarPanel.countClearCells()`（`SolarPanel.java:29-39`）目前只檢查 `center.offset(dx, 1, dz)` 是否能見天空，並未檢查 `center.offset(dx, 0, dz)` 是否仍為 `Blocks.SOLAR_CELL`（例如太陽能板若僅被建構而未呼叫 `build()` 時也能計算上方遮蔽）。為避免改壞既有 `solar.case01..05`，此處維持原設計未動。
