# 合併重力機器邏輯與視覺分支 — 答案

只編輯了有衝突標記的工作檔 `port/GSMachineBlockEntity.java`。未修改測試、未修改 `branches/`、`original/`、其他 `port/` 檔案。未執行 gradle、未編譯、未跑測試（依題目限制）；以下驗證皆為讀檔比對。

## 衝突來源對照

| 來源 | 內容 |
|---|---|
| `<<<<<<< m3-logic-2`（重力分支） | `syncedGravityRange`、`GravityRange` 鍵、`sendBlockUpdated`、`adjustFallDistances` |
| `GS 視覺` | `clientRange`、`cropItems`/`cropStages`、`syncVisual`、`clientTick`、`getRenderBoundingBox`、`"Range"` 鍵 |
| `共同祖先` | `branches/ef90d4c7/GSMachineBlockEntity.java`（無上述兩組功能） |

## 原因與依據

1. **客戶端範圍的資料來源必須是 `clientRange`。** `M3LogicBatch2GameTests.java:139` 的契約是 `machine.getUpdateTag().getInt("Range") == 10`，註解明確寫「合併後的客戶端同步（`GSMachineBlockEntity.getUpdateTag`）以 `"Range"` 傳送範圍」。因此封包鍵採用視覺分支的 `"Range"`，`handleUpdateTag` 寫入 `clientRange`。若保留重力分支的 `syncedGravityRange` 作為客戶端範圍，客戶端會永遠讀不到封包內的範圍，`GSMachineFields.inGravityField`（`GSMachineFields.java:100`）與粒子框會錯。
2. **原版範圍公式不變。** `TileEntityGravitationModule.java:110`（`radius = 8`）與 `:112-115`（每個 meta 0 的擴張器 +2）即 `gravityRadius + 2 * upgrades(MODULE_EXPANDER)`，兩分支的伺服器端公式一致，保留該公式。
3. **作用時機。** 原版 `:106-108` 以 `canProcess() && !disabled && hasEnoughEnergyToRun` 為門檻，`:123-128` 才執行效果；移植版的 `active = ready && !disabled && powered`（`port/GSMachineBlockEntity.java` 伺服器 tick）對應同一組條件，`if (active) adjustFallDistances(...)` 沿用重力分支的寫法。
4. **效果範圍。** 原版 `:143-150` 的 AABB 與 `GSMachineFields.adjustFallDistances`（`GSMachineFields.java:121-132`）一致，`:158-165` 的摔落距離修正亦由該函式處理。

## 修改內容

1. `gravityRange()`：採用視覺分支版本——客戶端回傳 `clientRange`，伺服器回傳 `gravityRadius + 2 * upgrades(MODULE_EXPANDER)`。
2. `getUpdateTag()` / `handleUpdateTag()`：採用視覺分支版本（`"Range"`、`BubbleSize`、`ShowField`、`Active`、`Stage*`、`Seed*`）。移除重力分支的 `"GravityRange"` 鍵與僅限重力模組的條件判斷。
3. `getUpdatePacket()`：採用視覺分支版本（所有機器都回傳封包），因為盾牌泡泡與作物渲染需要所有種類的同步資料。
4. `onDataPacket(...)`：保留重力分支的覆寫（轉交 `handleUpdateTag`），放在 `handleUpdateTag` 之後、`getRenderBoundingBox` 之前。
5. `tickServer` 的伺服器 tick：先呼叫 `syncVisual(server)`（視覺分支，依雜湊值用 `blockChanged` 推送），接著保留重力分支的區塊：`setLit(active)`、範圍變化時 `syncedGravityRange` + `server.sendBlockUpdated(...)`、`if (active) adjustFallDistances(...)`。
6. 移除所有衝突標記（`<<<<<<<`、`|||||||`、`=======`、`>>>>>>>`），確認檔案內已無殘留標記。

## 不確定之處

- **範圍同步重複推送：** `syncedGravityRange` 的 `sendBlockUpdated` 與 `syncVisual` 的雜湊 `blockChanged` 都會因範圍變化而觸發推送（雜湊內含 `gravityRange()`）。兩者都是兩分支各自的獨立功能，我保留了兩者；不影響正確性，但會多一次更新。若要精簡，需要你決定是否移除其中一個。
- **客戶端預設值不同：** 重力分支的 `syncedGravityRange` 在客戶端預設為 8，視覺分支的 `clientRange` 預設為 0。合併後，客戶端在第一個封包抵達前範圍為 0。非衝突行 `port/GSMachineBlockEntity.java:78` 未改動；若要與重力分支行為一致，可改為 `= 8`。
- **封包範圍擴大：** `getUpdatePacket()` 改為所有機器都回傳封包（視覺分支行為），比重力分支（僅重力模組）多了非重力機器的同步封包。
- **未驗證執行結果：** 依限制未編譯或跑 `M3LogicBatch2GameTests`，上述正確性皆基於讀檔推論。
- **分支命名差異（未改動）：** `branches/ef90d4c7` 使用 `meteorRecovery()`，而 `port` 的非衝突程式碼使用 `hasStabiliser()`（`GSMachineFields.java:101`、`:182` 亦使用後者）。本題不涉及，未更動。
