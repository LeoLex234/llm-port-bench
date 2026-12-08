# ANSWER：合併重力機器邏輯（m3-logic-2）與視覺（GS 視覺）分支

只編輯了 `port/GSMachineBlockEntity.java`。我沒有執行任何指令、編譯或測試，也沒有修改測試。結果只靠讀程式碼確認。

## 衝突與解法

檔案共有 3 個衝突區塊，已全部解開，檔內不再有 `<<<<<<<`、`|||||||`、`=======`、`>>>>>>>` 標記。

### 1. `gravityRange()`
- 伺服器端維持祖先與邏輯分支的算法：`gravityRadius + 2 * 擴展模組數`。
- 客戶端改讀 `clientRange`，也就是視覺分支那份由封包同步的鏡像。
- 邏輯分支原本讀 `syncedGravityRange`。這個欄位現在只在伺服器端使用，不再給客戶端讀。

### 2. 同步方法（`getUpdateTag`、`getUpdatePacket`、`handleUpdateTag`、`onDataPacket`）
這是兩邊真正衝突的地方，因為兩邊用不同的標籤鍵名，`getUpdatePacket` 的行為也不同。

| 項目 | 邏輯分支 | 視覺分支 | 合併結果 |
|---|---|---|---|
| 範圍的標籤鍵 | `"GravityRange"` | `"Range"` | **`"Range"`** |
| `getUpdatePacket` | 只有重力模組回傳封包，其餘為 `null` | 所有機器都送 | **所有機器都送** |
| `handleUpdateTag` | 只處理重力模組 | 處理泡泡、顯示場、運作中、作物 | **視覺分支版本** |
| `onDataPacket` | 覆寫並呼叫 `handleUpdateTag` | 沿用預設 | **保留邏輯分支覆寫** |

- 現有整合測試 `M3LogicBatch2GameTests.java:139` 讀的是 `getUpdateTag().getInt("Range") == 10`。鍵名因此必須是 `"Range"`。
- 如果沿用邏輯分支的 `getUpdatePacket`，行星護盾、輻射穩定器、水耕農場和集氣器的視覺資料就送不出去，所以採用視覺分支。
- `getUpdateTag` 使用視覺分支版本，不呼叫 `super`。移植版的區塊實體資料包只需要這份標籤。
- `handleUpdateTag` 只在標籤含 `"Range"` 時才更新 `clientRange`，避免缺鍵時被覆寫成 0。
- `clientRange` 預設改成 8，與原版建構子 `radius = 8` 一致，也與邏輯分支 `syncedGravityRange = 8` 的預設相同（原版 `TileEntityGravitationModule.java:49`）。視覺分支原本預設為 0，在第一包封包到達前客戶端範圍會是 0。
- `onDataPacket` 的行為與 Forge 預設相同，只是保留邏輯分支的明確寫法。
- 原版 `func_189518_D_`（`TileEntityGravitationModule.java:88-92`）也是把整份 NBT 包進 `SPacketUpdateTileEntity`，客戶端再讀回，所以整體方向一致。

### 3. `tickServer` 中 `active` 計算之後
- 兩邊都保留，順序是 `syncVisual(server)`，接著重力模組區塊。
- 重力模組區塊內依序為：`setLit(active)`、範圍變動時立即 `sendBlockUpdated`、`active` 時呼叫 `GSMachineFields.adjustFallDistances`。
- `syncVisual` 放在前面，是沿用視覺分支「`active` 算完就同步」的位置。
- 範圍改變後的立即同步（邏輯分支功能）不依賴 `ticks % 5` 的視覺同步週期。
- `adjustFallDistances` 只在伺服器 tick、`active`（有電、未停用、未被紅石鎖住）時執行。這與原版 `func_73660_a` 只有 `hasEnoughEnergyToRun` 才呼叫 `smeltItem()` 的時機一致（`TileEntityGravitationModule.java:100-136`，`smeltItem` 內 `!field_72995_K` 才改 `fallDistance`，行 154-167）。
- 原版範圍框是 `x ± radius`、`y -4 ~ +16`、`z ± radius`（行 143-150），與 `GSMachineFields.inGravityZone`、`adjustFallDistances` 一致，因此沒有改動。

## 保留的雙方獨立功能
- 邏輯分支：範圍變動即時同步、落下距離修正、`hasStabiliser`（衝突區外已合併）。
- 視覺分支：`clientTick` 粒子（行 146-173，對應原版 `TileEntityGravitationModule.java:188-241`）、`syncVisual`、`CLIENT_BUBBLES`、作物鏡像、`getRenderBoundingBox`、`gasCollectorEffect`。
- 雙方共用的衝突區外程式碼我沒有動。

## 不確定之處
- 客戶端範圍同步有兩條路：範圍變動時的即時 `sendBlockUpdated`，以及 `syncVisual` 的雜湊（內含 `gravityRange()`）。範圍變動後最多會多送一次內容相同的封包。這只多花一點流量，不影響正確性。我沒有刪掉任一邊，是為了保留雙方各自的行為。
- 我沒有看到 `GSMachineBlock` 和 `clientTick` 的註冊位置，因為本題只給了這個工作檔。我假設客戶端 ticker 已在別處註冊。
- 原版 `smeltItem` 的實際觸發頻率與移植版逐 tick 修正略有差異（`processTimeRequired` 與 `processTicks` 的計數，行 123-128）。現有測試要求第一次 tick 就修正，所以保留現有行為。
- 原版 `this.radius` 只在有電運作時才重算（行 108-121）。移植版的 `gravityRange()` 隨時由升級模組推算，這是兩個分支共同的既有行為，我沒有更動。
- 我無法執行編譯或測試，所以沒有驗證整檔能編譯。我只確認了衝突標記已清除，也確認了合併區塊內的欄位和方法互相對得上。
