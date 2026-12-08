# 衝突解決說明：`port/GSMachineBlockEntity.java`

## 1. 原因與依據

本次合併 `m3-logic-2` 與 `GS 視覺` 兩個分支在 `port/GSMachineBlockEntity.java` 中的三處衝突，目標是同時保留伺服器端重力邏輯、客戶端視覺／粒子／渲染同步，以及符合整合測試與消費端契約。

### 原版依據
- `original/TileEntityGravitationModule.java`
  - **L39, L49, L106–120, L142–150, L304–310, L339–346**：重力模組基礎半徑為 `8`，每個範圍擴展升級（`GSItems.UPGRADES` meta `0`）增加 `2`，並以 `getGravityRadius()` 作為伺服器端重力區域與客戶端邊界粒子效果的共同範圍。
  - **L100–136, L142–167**：伺服器端 `func_73660_a`（對應 `tickServer`）在啟用且能量足夠時執行 `smeltItem()`，於 `!field_72995_K`（伺服器端）減少非 `IAntiGrav` 實體的 `fallDistance`（`field_70143_R`）並將負值夾限為 `0.0F`。
  - **L188–244**：客戶端 `field_72995_K` 在 `shouldRenderEffects` 為真時，依 `getGravityRadius()` 於範圍邊緣產生 `CRIT_MAGIC` 粒子。
  - **L87–97, L248–282**：`func_189518_D_`（`getUpdatePacket`）與 `onDataPacket` 將方塊實體同步資料傳送到客戶端並套用更新。
- `original/TileEntityPlanetShield.java`（以下引用左欄 `原始行號`）
  - **原始行號 103–105, 142–143**：伺服器端將 `bubbleSize` 同步至客戶端。
  - **原始行號 107–117**：提供客戶端渲染邊界需求。
  - **原始行號 153–180**：伺服器端 `func_73660_a` 持續更新 `bubbleSize` 與升級狀態。

### 移植版契約與消費端依據
- `port/M3LogicBatch2GameTests.java`
  - **L139**：明確斷言並註明 `machine.getUpdateTag().getInt("Range") == 10`（`// the merged client sync (GSMachineBlockEntity.getUpdateTag) sends the range as "Range"`），因此同步標籤鍵名必須使用 `"Range"` 而非 `m3-logic-2` 原先的 `"GravityRange"`。
  - **L166–208**：驗證 `GRAVITATION_MODULE` 在伺服器 tick 時呼叫 `GSMachineFields.adjustFallDistances` 修正並歸零實體摔落距離。
- `GSMachineFields.java`
  - **L96–104**：`inGravityField` 在客戶端與伺服器端皆會呼叫 `field.gravityRange()`，故客戶端必須取得伺服器同步後的擴展範圍。
  - **L121–132**：`adjustFallDistances` 由 `GSMachineBlockEntity.tickServer` 呼叫。
- `GSMachineRenderer.java`
  - **L48–67**：渲染水耕農場作物時讀取 `machine.cropItem(module)` 與 `machine.cropStage(module)`，依賴 `getUpdateTag` / `getUpdatePacket` / `handleUpdateTag` / `onDataPacket` 同步 `"Stage0..2"` 與 `"Seed0..2"`。

---

## 2. 修改內容（僅編輯 `port/GSMachineBlockEntity.java`）

1. **客戶端範圍預設值與 `gravityRange()`（L78, L110–112）**
   - 將 `clientRange` 預設值設為 `8`（與 `gravityRadius = 8` 一致），保留 `syncedGravityRange = 8` 供伺服器端偵測範圍變化使用，避免兩端概念混用。
   - `gravityRange()` 在 `level != null && level.isClientSide` 時回傳 `clientRange`，伺服器端回傳 `gravityRadius + 2 * upgrades(GSItems.MODULE_EXPANDER.get())`。

2. **客戶端／視覺同步與封包處理（L146–236）**
   - 保留 `GS 視覺` 分支的 `clientTick`、`gravityField`、`stage`、`syncVisual` 與 `getRenderBoundingBox`。
   - `getUpdateTag()` 改用 `super.getUpdateTag()` 建立標籤，並保留 `GS 視覺` 所需的全部欄位：`"BubbleSize"`、`"ShowField"`、`"Active"`、`"Range"`（重力模組寫入 `gravityRange()`，其餘為 `0`，符合 `M3LogicBatch2GameTests.java:139`），以及 `HYDROPONIC_BASE` 的 `"Stage" + i` / `"Seed" + i`。
   - `getUpdatePacket()` 對所有機種回傳 `ClientboundBlockEntityDataPacket.create(this)`，確保護盾、穩定器、集氣機、水耕農場與重力模組皆能透過 `syncVisual` 或 `sendBlockUpdated` 推送更新封包。
   - `handleUpdateTag(CompoundTag tag)` 更新 `bubbleSize`、`showField`、`active`、水耕作物 `cropStages`/`cropItems`，並以 `"Range"` 更新 `clientRange`（同時保留 `"GravityRange"` 作為向後相容後備鍵）。
   - 保留 `m3-logic-2` 分支的 `onDataPacket(Connection, ClientboundBlockEntityDataPacket)` 覆寫，將封包內的 tag 轉交 `handleUpdateTag`（否則 Forge 預設 `onDataPacket` 會呼叫 `load(tag)`，導致 `"Active"`、`"Range"`、`"Stage*"`、`"Seed*"` 無法在增量更新封包套用到客戶端，且可能清空客戶端容器資料）。

3. **伺服器端 tick 邏輯（L305–314）**
   - 在 `active = ready && !disabled && powered;` 之後同時執行：
     - `syncVisual(server);`（每 5 ticks 同步視覺與渲染狀態）。
     - 若為 `GSMachineKind.GRAVITATION_MODULE`：執行 `setLit(active);`、於 `gravityRange() != syncedGravityRange` 時更新 `syncedGravityRange` 並立即呼叫 `server.sendBlockUpdated(pos, getBlockState(), getBlockState(), 2);`，並在 `active` 時呼叫 `GSMachineFields.adjustFallDistances(server, this);`。

---

## 3. 不確定之處

- **未執行編譯與遊戲測試**：依題目規定禁止執行指令、Gradle、編譯或啟動遊戲，故本解答未實際編譯或執行 `M3LogicBatch2GameTests`，僅透過靜態閱讀與逐行檢查確認語法、型別、匯入與整合測試斷言。
- **`branches/` 目錄檔案名稱未知**：本環境未提供列目錄或搜尋工具，無法列出 `branches/` 下的具體檔案名稱；但 `port/GSMachineBlockEntity.java` 內已包含完整的 `diff3` 衝突標記（`m3-logic-2`、`共同祖先`、`GS 視覺`），再配合 `original/TileEntityGravitationModule.java`、`original/TileEntityPlanetShield.java`、`GSMachineFields.java`、`GSMachineRenderer.java` 與 `port/M3LogicBatch2GameTests.java` 已足夠完整還原雙方變更並驗證衝突解法。
