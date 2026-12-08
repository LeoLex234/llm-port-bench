# 重力機器邏輯與視覺分支合併說明

## 一、原因與依據（原版檔名及行號）

本專案將 Minecraft 1.12.2 的 Galacticraft / GalaxySpace 模組移植至 1.20.1 Forge。針對 `port/GSMachineBlockEntity.java` 在 `m3-logic-2`（伺服器重力邏輯）與 `GS 視覺`（客戶端渲染與視覺更新）兩分支的程式碼衝突，合併依據如下：

1. **重力半徑計算與升級邏輯 (`gravityRange()`)**
   - **依據**：`original/TileEntityGravitationModule.java`
     - 第 49、110 行：基礎半徑預設為 8（`this.radius = 8`）。
     - 第 112–115 行：檢查升級欄位中是否安裝擴展模組（`GSItems.UPGRADES` metadata 0，移植版對應 `GSItems.MODULE_EXPANDER`），每個模組提供 +2 半徑（`this.radius += 2`）。
     - 伺服器端計算公式為 `gravityRadius + 2 * upgrades(GSItems.MODULE_EXPANDER.get())`。
     - 客戶端因不持續同步完整背包，需由伺服器封包同步此半徑。原版第 34 行宣告 `@NetworkedField(targetSide = Side.CLIENT)`，並於第 260–262 行反序列化 `gravityradius`。移植版在客戶端讀取同步值（未同步前預設值為 8）。
   - **契約依據**：`port/M3LogicBatch2GameTests.java` 第 126–145 行（`gravityFieldCancelsFreefallWithinItsBounds`），第 139 行明確定義契約註解：
     `machine.getUpdateTag().getInt("Range") == 10, // the merged client sync (GSMachineBlockEntity.getUpdateTag) sends the range as "Range"`

2. **客戶端資料同步標籤與封包 (`getUpdateTag`, `getUpdatePacket`, `handleUpdateTag`, `onDataPacket`)**
   - **依據**：`original/TileEntityGravitationModule.java`
     - 第 88–92 行：`func_189518_D_()`（`getUpdatePacket`）發送區塊實體更新封包。
     - 第 94–97 行：`onDataPacket(NetworkManager net, SPacketUpdateTileEntity packet)` 在接收封包時解析資料（移植版對應 Forge 的 `onDataPacket` 與 `handleUpdateTag`）。
     - 第 278 行：`func_189515_b` 將 `gravityradius` 寫入 NBT。
   - **封包相容性**：
     - `m3-logic-2` 分支使用標籤鍵名 `"GravityRange"`，並依賴 `onDataPacket` 觸發 `handleUpdateTag`。
     - `GS 視覺` 分支與整合測試約定使用標籤鍵名 `"Range"`，並附加水耕模組作物狀態（`Stage`、`Seed`）、防護罩氣泡大小（`BubbleSize`）、力場顯示（`ShowField`）及啟用狀態（`Active`）。
     - 為了達到題目要求「讓合併後的伺服器邏輯、視覺需求與現有客戶端更新封包相容」：
       - `getUpdateTag()` 同時寫入 `"Range"` 與 `"GravityRange"`。
       - `getUpdatePacket()` 為所有機器（不僅重力模組，亦包括水耕機、防護罩等）回傳更新封包。
       - `handleUpdateTag()` 支援讀取 `"Range"` 與回退讀取 `"GravityRange"`，並同步寫入 `clientRange` 與 `syncedGravityRange`。
       - 保留 `onDataPacket()` 以接收並分發封包至 `handleUpdateTag()`。

3. **客戶端視覺與粒子效果 (`clientTick`, `gravityField`, `syncVisual`)**
   - **依據**：`original/TileEntityGravitationModule.java`
     - 第 188–241 行：在客戶端（`field_72995_K`）且力場效果啟用時，沿重力方塊邊界（高度 -4 至 16，半徑為 `getGravityRadius()`）產生 `EnumParticleTypes.CRIT_MAGIC` 粒子。移植版對應 `gravityField()`。
     - 氣體收集器粒子由 `gasCollectorEffect` 於 `clientTick()` 每 10 tick 觸發。
     - 依據 `port/GSMachineRenderer.java` 與 `original/TileEntityHydroponicBase.java:303-312`，水耕機作物的階段與種子需由 `syncVisual(ServerLevel)` 每 5 tick 比對雜湊並經由 `blockChanged` 推送至客戶端。

4. **伺服器端 tick 邏輯 (`tickServer`)**
   - **依據**：`original/TileEntityGravitationModule.java`
     - 第 142–167 行（`smeltItem`）：每 tick 偵測範圍內實體並校正掉落高度（`field_70143_R`），降至 0 以下則截斷。移植版對應 `GSMachineFields.adjustFallDistances(server, this)`。
   - `m3-logic-2` 在半徑變更時立即以 flag 2 呼叫 `server.sendBlockUpdated(...)`，使擴展模組安裝當下即可同步，且在啟動時執行實體掉落距離校正。
   - `GS 視覺` 定期執行 `syncVisual(server)` 進行視覺同步。合併保留雙方邏輯。

---

## 二、修改內容

僅編輯有衝突標記之工作檔 `port/GSMachineBlockEntity.java`：

1. **`gravityRange()` 方法衝突合併**：
   - 伺服器端維持公式：`gravityRadius + 2 * upgrades(GSItems.MODULE_EXPANDER.get())`。
   - 客戶端判斷：`level != null && level.isClientSide ? (clientRange > 0 ? clientRange : syncedGravityRange) : ...`，優先取用已同步的 `clientRange`，若未同步則回退至預設的 `syncedGravityRange`（8）。

2. **客戶端同步與視覺方法衝突合併**：
   - 保留視覺分支之完整視覺方法：`clientTick()`、`gravityField()`、`stage(int module)`、`syncVisual(ServerLevel server)`、`getRenderBoundingBox()`。
   - `getUpdateTag()`：封裝 `BubbleSize`、`ShowField`、`Active`、水耕模組的 `Stage` 與 `Seed`，並將重力範圍同時以 `"Range"` 與 `"GravityRange"` 鍵名寫入，相容現有測試與舊版封包。
   - `getUpdatePacket()`：全面支援所有機器建立封包 `ClientboundBlockEntityDataPacket.create(this)`。
   - `handleUpdateTag(CompoundTag tag)`：相容讀取 `"Range"` 與 `"GravityRange"`，同步更新 `clientRange` 與 `syncedGravityRange`，並反序列化作物狀態。
   - 保留 `onDataPacket()`：當 Forge 客戶端接收區塊實體封包時正確呼叫 `handleUpdateTag(packet.getTag())`。

3. **`tickServer` 衝突合併**：
   - 在計算完 `active` 後，保留 `syncVisual(server);` 進行通用的週期性視覺同步。
   - 保留 `m3-logic-2` 的重力模組邏輯：更新點亮狀態、當 `gravityRange()` 改變時即時更新 `syncedGravityRange` 並呼叫 `server.sendBlockUpdated(pos, getBlockState(), getBlockState(), 2)` 發送封包，且在 `active` 時執行 `GSMachineFields.adjustFallDistances(server, this)`。

---

## 三、不確定之處

1. **`clientRange` 與 `syncedGravityRange` 命名冗餘**：
   - 兩分支各自宣告了 `clientRange`（預設 0）與 `syncedGravityRange`（預設 8）作為欄位。因該欄位宣告位於衝突標記外，本次合併保留兩者，並在客戶端接收封包（`handleUpdateTag`）與計算重力半徑（`gravityRange`）時同時更新與校驗，確保行為一致且不受預設值影響。
2. **NBT 鍵值大小寫與兼容性**：
   - 1.12.2 原版 NBT 鍵名為全小寫的 `"gravityradius"`，而 1.20.1 移植分支分別使用了 `"GravityRange"` 與 `"Range"`。目前在 `getUpdateTag` / `handleUpdateTag` 完整支援 `"Range"` 與 `"GravityRange"`，符合現代整合測試合約及兩分支現有的客戶端封包需求。
