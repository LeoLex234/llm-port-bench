# 合併重力機器邏輯與視覺分支 — 解答

只編輯了 `port/GSMachineBlockEntity.java` 的 4 個衝突區塊（已確認檔內不再有 `<<<<<<<` / `|||||||` / `=======` / `>>>>>>>` 標記）。未執行任何指令、編譯或測試。

## 原因與依據

**1. 重力範圍（`gravityRange()`）**
- 原版 `TileEntityGravitationModule.java:110-117`：每個擴充模組使範圍 `radius += 2`，伺服器端以 `radius` 為準。
- 伺服器仍用 `gravityRadius + 2 * upgrades(MODULE_EXPANDER)`（與 `M3LogicBatch2GameTests` 的 `Range == 10` 期望一致）。
- 客戶端改讀 `clientRange`（由封包寫入），不再讀伺服器端的 `syncedGravityRange`。`clientRange` 是視覺分支的封包欄位，GSMachineRenderer / 粒子特效都依賴它。

**2. 客戶端同步封包（`getUpdateTag` / `handleUpdateTag` / `getUpdatePacket`）**
- 採用視覺分支的整組實作：欄位 key 為 `"Range"`（不是 `"GravityRange"`）。
- 整合測試 `port/M3LogicBatch2GameTests.java:139` 明確依賴 `machine.getUpdateTag().getInt("Range")`，所以封包 key 必須是 `"Range"`。
- `getUpdatePacket()` 對所有機器回傳封包（視覺分支），不再只限重力模組，以支援水耕與護盾的視覺同步。
- 保留分支一的 `onDataPacket` 覆寫，讓收到的封包仍走 `handleUpdateTag`。

**3. 伺服器 tick（`tickServer`）**
- 兩分支的功能都保留，順序為：
  1. `syncVisual(server)`（視覺分支：每 5 tick 比對雜湊、必要時 `blockChanged`）
  2. 重力模組區塊：`setLit(active)`、範圍變化時 `sendBlockUpdated`（分支一，保留 `syncedGravityRange` 作為伺服器端「上次送出的範圍」）、`active` 時 `GSMachineFields.adjustFallDistances`（分支一）。
- 原版作用時機：`TileEntityGravitationModule.java:151-158` 與 `func_73660_a`（`:106-136`）— 僅在 `active`（有電、未停用）時作用，與 `if (active)` 判斷一致。

## 修改內容
| 位置 | 處理 |
|---|---|
| `gravityRange()` | 採用 `clientRange` 版本（客戶端）＋伺服器公式 |
| `getUpdateTag` / `getUpdatePacket` / `handleUpdateTag` / `clientTick` / `gravityField` / `stage` / `syncVisual` / `getRenderBoundingBox` | 採用視覺分支 |
| `onDataPacket` | 保留分支一的覆寫，置於 `getRenderBoundingBox` 之後 |
| `tickServer` 重力區塊 | 合併：先 `syncVisual`，再保留分支一的範圍推送與 `adjustFallDistances` |

未改動的部分（已在工作檔中正確合併）：`syncedGravityRange`、`clientRange`、`cropItems` 等欄位宣告；`hasStabiliser()`（`GSMachineFields.java` 使用此名稱）。

## 不確定之處
- **未實際編譯或測試**（依題目要求）。`onDataPacket` 與 1.20.1 `BlockEntity` 的預設實作我無法在此確認，但覆寫仍把封包導向 `handleUpdateTag`，行為應與原本一致。
- 分支一的 `sendBlockUpdated`（範圍變化時立即推送）與視覺分支的 `syncVisual`（每 5 tick 以雜湊比對，雜湊含 `gravityRange()`）對重力模組會重複推送範圍變化。這不影響正確性，只多一次封包；如需要可再移除其中一種。
- 原版 `TileEntityGravitationModule` 的 `getUpdatePacket`（`:88-92`）只對重力模組同步；本合併改為所有機器都回傳封包（沿用視覺分支）。若某些機器不需要同步，可能會增加封包量。
- `GSMachineFields.inGravityField` 在客戶端仍以 `getBlockState().getValue(ACTIVE)` 判斷，未改動。
