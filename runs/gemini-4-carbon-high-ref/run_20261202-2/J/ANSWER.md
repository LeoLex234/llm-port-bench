# 合併重力機器邏輯與視覺分支（ANSWER）

## 一、原因與依據

### 1. 原版行為依據（1.12.2）

- **`original/TileEntityGravitationModule.java`**
  - **預設重力範圍與擴展計算（第 `49`、`110-120`、`308-310`、`339-346` 行）**：
    - 建構子第 `49` 行初始化 `this.radius = 8`，因此客戶端在尚未收到同步封包前的初始重力範圍應為 `8`（對應 `m3-logic-2` 的 `syncedGravityRange = 8`，而非 `GS 視覺` 預設為 `0` 的 `clientRange`）。
    - `func_73660_a`（`ITickable.update`，第 `100-136` 行）於機器有足夠電力且未停用時（第 `106-108` 行），以基礎值 `8`（第 `110` 行）加上插槽 `1..4`（`1 + i`, `i = 0..3`）內每個擴展升級（`GSItems.UPGRADES` meta `0`）各 `+2`（第 `112-116` 行）計算範圍，並供 `smeltItem()` 的作用區 AABB（第 `143-150` 行）、粒子邊界（第 `189-243` 行）與 `inGravityZone`（第 `339-346` 行）使用。
  - **作用時機（第 `35`、`106-135`、`142-167`、`188-244` 行）**：
    - 實例欄位 `processTimeRequired = 1`（第 `35` 行），僅在 `!canProcess() || this.disabled` 為否且 `this.hasEnoughEnergyToRun` 為真（對應移植版 `active`）時遞減 `processTicks` 並每 tick 呼叫 `smeltItem()`（第 `123-128` 行）；停用或電力不足時不執行重力效果（第 `106-108`、`129-135` 行）。
    - 在 `smeltItem()` 中，伺服器端（`!this.field_145850_b.field_72995_K`，第 `154-167` 行）每 tick 對範圍內非 `IAntiGrav` 實體扣減摔落距離並將下限夾至 `0.0F`（第 `158`、`163-165` 行），對應 `m3-logic-2` 的 `if (active) GSMachineFields.adjustFallDistances(server, this)`。
    - 客戶端（`this.shouldRenderEffects && this.field_145850_b.field_72995_K`，第 `188-244` 行）在開啟特效顯示且機器運作時，每客戶端 tick 沿重力場方盒邊緣產生 `CRIT_MAGIC`（1.20.1 為 `ENCHANTED_HIT`）粒子，對應 `GS 視覺` 的 `clientTick()` -> `if (kind == GSMachineKind.GRAVITATION_MODULE && showField && active) gravityField()`。
  - **原版區塊實體客戶端封包同步（第 `88-97`、`259-262`、`278` 行）**：
    - `func_189518_D_`（`getUpdatePacket`，第 `88-92` 行）透過 `func_189515_b` 中的 `func_74768_a`（`NBTTagCompound.setInteger`，第 `278` 行）寫入 `"gravityradius"`；客戶端 `onDataPacket`（第 `94-97` 行）呼叫 `func_145839_a`，先以 `func_74764_b` 檢查鍵存在後再以 `func_74762_e`（`getInteger`，第 `259-262` 行）更新客戶端半徑。

- **`original/TileEntityPlanetShield.java`（摘錄，引用左欄原始行號）**
  - **護盾氣泡範圍與同步（原始行號第 `103`、`125-143`、`154-179` 行）**：
    - 伺服器端於 `func_73660_a`（`!field_72995_K`，第 `156-179` 行）掃描插槽 `1..4` 的升級並在供電且未停用時每 tick 累加 `bubbleSize += 0.1F`、否則遞減 `bubbleSize -= 0.5F`，同時透過網路欄位（第 `103`、`142` 行）將 `bubbleSize` 同步至客戶端渲染。這對應 `GS 視覺` 對所有機器提供 `ClientboundBlockEntityDataPacket` 並以 `syncVisual` 同步 `BubbleSize` 等視覺欄位的設計。

### 2. 移植版整合契約、消費端與更新封包相容性

- **`port/M3LogicBatch2GameTests.java`**：
  - 第 `137-140` 行（`gravityFieldCancelsFreefallWithinItsBounds`）要求放入 `MODULE_EXPANDER` 並 tick 後，`machine.getUpdateTag().getInt("Range") == 10`，明確規定合併後的 `getUpdateTag()` 以 `"Range"` 作為重力範圍的 NBT 鍵名（採用 `GS 視覺` 的 `"Range"`，取代 `m3-logic-2` 的 `"GravityRange"`）。
  - 第 `168-207` 行（`gravityModuleCorrectsAndClampsFallDistance`）要求重力模組在 `active` 的伺服器 tick 執行 `GSMachineFields.adjustFallDistances(server, this)` 修正並夾限實體 `fallDistance`。
- **`port/GSMachineFields.java` 與 `port/GSMachineRenderer.java`**：
  - `GSMachineFields.java` 第 `96-104`、`121-132` 行在客戶端與伺服器端皆呼叫 `field.gravityRange()`，客戶端搭配 `GSMachineBlock.ACTIVE` 方塊狀態判斷重力場生效。
  - `GSMachineRenderer.java` 第 `49-67` 行在客戶端讀取 `machine.cropItem(module)` 與 `machine.cropStage(module)` 繪製水耕作物階段。
- **與現有客戶端更新封包（`ClientboundBlockEntityDataPacket`）相容的原因**：
  - 在 1.20.1 Forge 中，區塊初次載入會呼叫 `getUpdateTag()` -> `handleUpdateTag(tag)`；但後續透過 `server.sendBlockUpdated(...)` 或 `server.getChunkSource().blockChanged(...)` 送出的 `ClientboundBlockEntityDataPacket` 到達客戶端時，會呼叫 `IForgeBlockEntity.onDataPacket(connection, packet)`，其預設實作是呼叫 `load(tag)` 而非 `handleUpdateTag(tag)`。
  - `GS 視覺` 雖讓所有機器在 `getUpdatePacket()` 回傳 `ClientboundBlockEntityDataPacket.create(this)` 並在 `getUpdateTag()` / `handleUpdateTag()` 同步視覺資料，卻未覆寫 `onDataPacket`，導致動態更新封包落入 `load(tag)`（既不會更新 `"Active"`、`"Range"`、`"Stage*"`、`"Seed*"`，還會因缺少物品與能量標籤而清空客戶端容器與能量）。
  - 反之，`m3-logic-2` 覆寫了 `onDataPacket` 轉交 `handleUpdateTag`，但其 `getUpdatePacket()` 對非重力機器回傳 `null` 且鍵名為 `"GravityRange"`。合併兩者才能同時滿足所有機器的視覺同步、重力範圍即時更新與現有 `ClientboundBlockEntityDataPacket` 處理流程。

---

## 二、修改內容（`port/GSMachineBlockEntity.java`）

僅編輯工作檔 `port/GSMachineBlockEntity.java`，解決三處衝突並消除自動合併留下的重複欄位：

1. **統一客戶端重力範圍欄位（第 `72`、`77`、`109-111` 行）**：
   - 移除與 `syncedGravityRange` 重複且預設為 `0` 的 `clientRange`，統一使用預設值為 `8` 的 `syncedGravityRange`。
   - `gravityRange()` 在客戶端（`level != null && level.isClientSide`）回傳 `syncedGravityRange`，在伺服器端維持 `gravityRadius + 2 * upgrades(GSItems.MODULE_EXPANDER.get())`。
2. **合併客戶端 tick、渲染邊界與同步封包處理（第 `145-237` 行）**：
   - 保留 `GS 視覺` 的 `clientTick`、`gravityField`（重力場邊緣粒子）、`stage`（水耕階段計算）、`syncVisual`（每 5 ticks 比對雜湊並透過 `blockChanged` 推送更新）與 `getRenderBoundingBox`（水耕底座高度擴展）。
   - `getUpdateTag()`：以 `super.getUpdateTag()` 建立標籤，寫入 `"BubbleSize"`、`"ShowField"`、`"Active"`、`"Range"`（`GRAVITATION_MODULE` 寫入 `gravityRange()`，其餘為 `0`），以及 `HYDROPONIC_BASE` 的 `"Stage0..2"` 與 `"Seed0..2"`。
   - `getUpdatePacket()`：對所有機器種類皆回傳 `ClientboundBlockEntityDataPacket.create(this)`。
   - `handleUpdateTag(CompoundTag tag)`：在對應鍵存在時讀取 `"BubbleSize"`、`"ShowField"`、`"Active"`，於 `GRAVITATION_MODULE` 且含 `"Range"` 時更新 `syncedGravityRange`，並解析水耕 `"Stage0..2"` / `"Seed0..2"` 至 `cropStages` / `cropItems`。
   - `onDataPacket(Connection, ClientboundBlockEntityDataPacket)`：保留 `m3-logic-2` 的覆寫，當 `packet.getTag() != null` 時交由 `handleUpdateTag(tag)` 處理。
3. **合併伺服器 `tickServer` 邏輯與同步觸發（第 `306-315` 行）**：
   - 對 `GRAVITATION_MODULE`：先呼叫 `setLit(active)` 更新方塊 `ACTIVE` 狀態；若 `gravityRange() != syncedGravityRange`，立即更新 `syncedGravityRange` 並呼叫 `server.sendBlockUpdated(pos, getBlockState(), getBlockState(), 2)` 即時同步範圍；當 `active` 為真時呼叫 `GSMachineFields.adjustFallDistances(server, this)` 修正實體摔落距離。
   - 其後呼叫 `syncVisual(server)`，維持所有機器每 5 ticks 的視覺狀態同步。

---

## 三、不確定之處

- 受限於工具環境無目錄列舉工具且依規禁止執行任何終端指令，未能直接列出 `branches/` 子目錄內的個別分支快照檔名；惟 `port/GSMachineBlockEntity.java` 本身已採用 `diff3` 格式完整內嵌 `m3-logic-2`、`共同祖先` 與 `GS 視覺` 三方內容，足以完整還原雙方修改。
- 原版 `TileEntityGravitationModule.java` 第 `110-115` 行在運作 tick 會將 `this.radius` 直接重設為 `8 + 2 * 擴展升級數`（會覆蓋 `setGravityRadius` 的外部設定值），而移植版在共同祖先及兩個分支中皆刻意將伺服器端公式寫為 `gravityRadius + 2 * upgrades(GSItems.MODULE_EXPANDER.get())`（預設 `gravityRadius = 8` 時與原版數值完全一致，同時保留 `setGravityRadius` 的調整能力）。本次合併遵照雙方一致的既有設計，不額外改動伺服器端基礎半徑欄位語意。
