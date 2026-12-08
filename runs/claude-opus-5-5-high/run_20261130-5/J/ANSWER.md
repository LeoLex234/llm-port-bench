# 合併重力機器邏輯與視覺分支：`port/GSMachineBlockEntity.java`

分支對照：`branches/ef90d4c7` = 共同祖先，`branches/9273dc29` = `m3-logic-2`，`branches/54a02430` = `GS 視覺`。
只編輯了 `port/GSMachineBlockEntity.java`，三處衝突標記已全部移除（已用搜尋確認沒有 `<<<<<<<`、`|||||||`、`=======`、`>>>>>>>` 殘留）。依題目規定，沒有編譯也沒有執行測試。

## 原因與依據

### 1. 重力範圍：伺服器自己算，客戶端用同步值
- 原版 `original/TileEntityGravitationModule.java`
  - 第 110–120 行：每次有效 tick 都重算範圍，基本值 `radius = 8`，每個擴充升級（`UPGRADES` meta 0）再 `+= 2`。
  - 第 143–150 行：作用盒的範圍是水平 ±radius、垂直 −4 到 +16。
- 客戶端拿到的範圍來自更新封包：
  - 第 87–92 行：`func_189518_D_` 把完整的 `func_189515_b` NBT 放進封包。
  - 第 278 行：其中包含 `gravityradius`。
  - 第 94–97 行：`onDataPacket` 用 `func_145839_a` 讀回這個值，結果在 259–262 行。
- 所以伺服器自己計算範圍，客戶端使用伺服器送來的值。兩個分支的做法都是這樣，只是各自建了一個客戶端欄位（`syncedGravityRange` 和 `clientRange`）。合併後只留 `syncedGravityRange` 一個欄位，刪掉 `clientRange`，讓客戶端的 `gravityRange()` 只有一個資料來源。

### 2. 更新標籤與封包：採用視覺分支的格式
- **鍵名用 `"Range"`**：`port/M3LogicBatch2GameTests.java:139` 的契約是 `machine.getUpdateTag().getInt("Range") == 10`，註解也寫明合併後的同步用 `"Range"` 傳範圍。邏輯分支的 `"GravityRange"` 沒有任何程式讀取，所以不寫入。
- **保留護盾泡泡與水耕作物的欄位**：`GSMachineRenderer.java` 讀取 `cropItem()`、`cropStage()`，`CLIENT_BUBBLES` 需要 `bubbleSize`。這些都靠視覺分支的 `BubbleSize`、`Active`、`ShowField`、`Stage*`、`Seed*` 欄位傳到客戶端，因此 `getUpdateTag` 和 `handleUpdateTag` 採用視覺分支的版本，`handleUpdateTag` 改寫入 `syncedGravityRange`。
- **`getUpdatePacket()` 對所有種類回傳封包**：邏輯分支只對重力模組回傳，其餘回 `null`。若照那樣合併，護盾、穩定器、水耕的視覺同步會全部失效，所以採用視覺分支的行為，並保留 `@Nullable` 簽名。
- **保留邏輯分支的 `onDataPacket` 覆寫，改成呼叫 `handleUpdateTag`**：Forge 預設的 `onDataPacket` 會拿這份只含視覺欄位的標籤去呼叫 `load()`，結果會清空客戶端的物品欄、重設能量與重力參數，範圍也讀不到。視覺分支沒有這個覆寫，這是兩個分支相容的關鍵。原版也是自己覆寫 `onDataPacket`（第 94–97 行）。

### 3. 伺服器 tick：兩邊的功能都保留
- 視覺分支的 `syncVisual(server)` 保留：每 5 tick 比對一次雜湊，有變化就送出。
- 邏輯分支的重力模組區塊完整保留：
  - `setLit(active)`
  - 範圍改變時立即 `sendBlockUpdated`，讓客戶端的 `inGravityField` 和 `Freefall` 預測不必等最多 5 tick。
  - 只在 `active` 時呼叫 `GSMachineFields.adjustFallDistances`。
- 作用時機依據原版：
  - 第 106–108 行：只有 `!disabled && hasEnoughEnergyToRun` 才進入 `smeltItem`。
  - 第 151–167 行：在伺服器端（第 154 行 `!field_72995_K`）修正並夾住 `fallDistance`。
- 客戶端粒子依據原版第 188–243 行（`shouldRenderEffects && isRemote`），由視覺分支的 `clientTick` 和 `gravityField()` 負責，條件是 `showField && active`。範圍來自 `syncedGravityRange`。

## 修改內容
1. `gravityRange()`：用邏輯分支的寫法，客戶端回傳 `syncedGravityRange`，伺服器回傳 `gravityRadius + 2 * 擴充數`。
2. 刪除欄位 `clientRange`。
3. 保留視覺分支的 `clientTick`、`gravityField`、`stage`、`syncVisual`、`getUpdateTag`（含 `"Range"`）、`getRenderBoundingBox`。
4. `getUpdatePacket()` 一律回傳 `ClientboundBlockEntityDataPacket.create(this)`。
5. 新增 `onDataPacket`，內容是在標籤不為 null 時呼叫 `handleUpdateTag`（來自邏輯分支）。
6. `handleUpdateTag` 用視覺分支的版本，範圍寫入 `syncedGravityRange`。
7. `tickServer`：先 `syncVisual(server)`，再執行邏輯分支的整個重力模組區塊。

## 不確定之處
- **可能多送一次封包**：範圍改變時，邏輯分支的立即同步和 `syncVisual` 的 5 tick 同步會各送一次。內容相同，不影響正確性，只是多一個封包。
- **對非重力機器，客戶端會收到 `syncedGravityRange = 0`**：這個值對它們沒有用途，所以沒有影響。
- **與原版的差異，沒有處理**：原版每次有效 tick 都把 radius 重設為 8 再加擴充（110–115 行），存檔時夾到 16（278 行），等於忽略玩家設定的半徑。移植版用 `gravityRadius`（0–16）加擴充，而且範圍沒有上限。這是兩個分支和共同祖先原本就有的行為，不在這次衝突範圍內，所以保持不變。
