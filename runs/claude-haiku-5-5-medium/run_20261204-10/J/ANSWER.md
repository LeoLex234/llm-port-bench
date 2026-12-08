# ANSWER：合併 `GSMachineBlockEntity.java` 的重力機器邏輯與視覺分支

只編輯了 `port/GSMachineBlockEntity.java`（唯一有衝突標記的工作檔）。未修改測試、未執行任何指令。

## 衝突來源

- 左側 `m3-logic-2`（對應 `branches/ef90d4c7`）：重力範圍改由 `syncedGravityRange` 提供客戶端值，`getUpdateTag` / `handleUpdateTag` 使用鍵 `"GravityRange"`，`tickServer` 內呼叫 `GSMachineFields.adjustFallDistances`。
- 右側 `GS 視覺`（對應 `branches/9273dc29`）：重力範圍改由 `clientRange` 提供客戶端值，`getUpdateTag` 使用鍵 `"Range"`，新增 `syncVisual`、客戶端 tick、重力場粒子、輸送作物狀態等同步。
- 共同祖先（`branches/54a02430`）：沒有任何客戶端同步程式碼，`gravityRange()` 只回傳 `gravityRadius + 2 * upgrades(...)`。

## 原因與依據

1. **重力範圍的客戶端來源採用右側 `clientRange`。**
   `port/M3LogicBatch2GameTests.java:139` 的契約是 `machine.getUpdateTag().getInt("Range") == 10`，註解也寫明合併後的同步鍵為 `"Range"`。因此客戶端讀取的欄位必須與 `"Range"` 一致，也就是 `clientRange`。左側的 `syncedGravityRange` 在客戶端不再使用。

2. **`getUpdateTag` / `getUpdatePacket` / `handleUpdateTag` 採用右側版本。**
   右側的 `getUpdatePacket()` 對所有機器都回傳封包，這是水耕農場作物狀態同步所必需的（`syncVisual`、`getRenderBoundingBox` 依賴它）。左側只對 `GRAVITATION_MODULE` 回傳封包，會讓水耕機的視覺同步失效，因此不能保留。

3. **保留左側的伺服器邏輯。**
   - 落下距離修正：`port/GSMachineBlockEntity.java` 的 `tickServer` 仍在重力機器啟動時呼叫 `GSMachineFields.adjustFallDistances(server, this)`。依據：原版 `original/TileEntityGravitationModule.java:142-167`（`smeltItem` 內 `entity.field_70143_R` 的修正與 0 下限）。
   - 範圍變動時立即推送：保留 `syncedGravityRange` 作為**伺服器端**的上次送出值，變動時呼叫 `server.sendBlockUpdated`。
   - `syncedGravityRange` 欄位仍保留（於 `port/GSMachineBlockEntity.java:72`）。

4. **`syncVisual(server)` 放在 `setLit` 之前。**
   依右側原本的順序保留，它只讀取 `active`、`gravityRange()` 等已算好的狀態。

5. **`onDataPacket` 保留左側的覆寫。**
   它只是把 `packet.getTag()` 轉交 `handleUpdateTag`，與右側的 `handleUpdateTag` 相容，不影響結果，所以一併保留（`port/GSMachineBlockEntity.java:226`）。

## 修改內容

- `gravityRange()`：客戶端改回傳 `clientRange`，伺服器端維持 `gravityRadius + 2 * upgrades(MODULE_EXPANDER)`。
- 移除左側的 `getUpdateTag`、`getUpdatePacket`（回傳 null 的版本）、`handleUpdateTag`（`"GravityRange"` 版本），改用右側版本（`"Range"`、全機器封包）。
- 保留左側 `onDataPacket`，放在右側 `handleUpdateTag` 之後。
- `tickServer`：先呼叫 `syncVisual(server)`，再執行左側的重力分支（`setLit`、範圍變動的 `sendBlockUpdated`、啟動時 `adjustFallDistances`）。
- 確認 `port/GSMachineBlockEntity.java` 已無 `<<<<<<<` / `|||||||` / `=======` / `>>>>>>>` 標記（搜尋無結果）。

## 不確定之處

- **未編譯、未執行測試**（依題目限制）。以閱讀程式碼驗證：方法沒有重複定義、欄位都存在、`ClientboundBlockEntityDataPacket` 等匯入仍被使用，但沒有實際編譯確認。
- **範圍同步有兩條路徑**：`sendBlockUpdated`（立即）與 `syncVisual`（每 5 tick 且 hash 含 `gravityRange()`）。兩者都會透過區塊變更路徑送出 BE 封包，我沒有逐行驗證 1.20.1 的 `ChunkHolder` 行為，因此是否有重複封包只能從程式碼推測。
- **`getUpdatePacket` 行為改變**：左側原本對非重力機器回傳 `null`，合併後對所有機器回傳封包。這是為了水耕視覺需求而採用右側的決定，但會增加封包量。
- **測試 `gravityFieldCancelsFreefallWithinItsBounds`** 的 `getUpdateTag().getInt("Range") == 10` 依賴伺服器端 `gravityRange()` 在 tick 後為 10（8 + 2 × 擴充模組）。依程式碼推算成立，但未實際執行確認。
- 原版對照只涵蓋 `TileEntityGravitationModule.java` 的 `smeltItem`（142-167、188-241）；`original/TileEntityPlanetShield.java` 與本題無直接關係。
