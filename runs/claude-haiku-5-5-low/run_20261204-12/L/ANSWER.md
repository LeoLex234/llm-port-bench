# 答案

## Bug 1：電力輸入面用錯旋轉方向
- **檔案:行號**：`src/gcsim/PowerMachine.java:41`（`getPowerInputFace`）
- **原因**：說明書寫電力接在機器前方的右手邊，但程式用 `getCounterClockWise()`。面北的壓縮機，右手邊是東（順時針），程式卻取西。玩家在東邊接電線不會充電，接西邊反而會充，與日誌相符。也造成 `machine.case01`，以及 `cable.case06`、`cable.case09`、`battery.case04` 的輸入面錯誤。
- **修法**：改成 `facing.getClockWise()`。氧氣輸入面（左手邊）維持 `getCounterClockWise()` 不動。

## Bug 2：能量條永遠是 0
- **檔案:行號**：`src/gcsim/EnergyStorage.java:80`（`getScaled`）
- **原因**：`energy / capacity * scale` 先做整數除法，半滿以下都變 0，只有滿時才得到 scale。對應 `gauge.case07`、`gauge.case08`。
- **修法**：先乘後除，並用 `long` 避免溢位：`(int) ((long) energy * scale / capacity)`。

## Bug 3：中止倒數後重新開始沿用舊的剩餘 tick
- **檔案:行號**：`src/gcsim/LaunchController.java:53`（`start`）
- **原因**：`abort()` 只把狀態改回 IDLE，沒有重設 `ticksLeft`。重新 `start()` 時倒數從 150 繼續，火箭約 3.5 秒就飛走，符合日誌。對應 `launch.case10`，也連帶影響 `manager.case01`。
- **修法**：`start()` 進入 COUNTDOWN 時設 `ticksLeft = COUNTDOWN_TICKS`。

## Bug 4：青銅錠壓縮出 2 個
- **檔案:行號**：`src/gcsim/CompressorMachine.java:17`
- **原因**：RECIPES 表中 bronze 的產出數量是 2，其他錠都是 1。原版 Galacticraft 的壓縮機為 1:1，日誌中玩家的疑問也指向這裡。
- **修法**：改為 `new ItemStack("compressed_bronze", 1)`。

## Bug 5：`FluidTank.isFull` 永遠判斷不到滿
- **檔案:行號**：`src/gcsim/FluidTank.java:32`（`isFull`）
- **原因**：寫成 `amount > capacity`，滿槽時（`amount == capacity`）回傳 false，火箭燃料顯示 FILLING 而非 FULL。對應 `rocket.case01`、`gauge.case06`。
- **修法**：改為 `amount >= capacity`。

## Bug 6：`FluidTank.drain` 沒有標記 dirty，客戶端看到舊值
- **檔案:行號**：`src/gcsim/FluidTank.java:61`（`drain`）
- **原因**：`fill`、`setAmount` 都會設 `dirty = true`，`drain` 卻沒有。SyncHub 只同步 dirty 的值，所以地面儲槽被抽後客戶端仍顯示 500 而不是 400，對應 `fuel.case11`、`sync.case05`。
- **修法**：在 `drain` 扣量後加上 `dirty = true`。

## Bug 7：氧氣分配在第一個滿的接收端就停止
- **檔案:行號**：`src/gcsim/OxygenDistributor.java:40-41`（`distribute`）
- **原因**：某個 sink 的需求為 0（已滿）時，程式 `return moved`，直接跳出整個迴圈，後面的 sink 都拿不到氧氣，`totalDistributed` 也沒有更新。對應 `oxygen.case05`。
- **修法**：改為 `continue`，只跳過該 sink。

## Bug 8：物品欄最後一格永遠不會被放入
- **檔案:行號**：`src/gcsim/Inventory.java:97`（`addItem` 第二段迴圈）
- **原因**：迴圈條件是 `i < slots.length - 1`，少算最後一格。貨物裝不滿時剩餘物品會被當成「放不下」留下，例如 `cargo.case02` 的剩餘 1 個、`inv.case10` 的剩餘 64 個。
- **修法**：條件改為 `i < slots.length`。

## Bug 9：FE 換算方向反了（gJ → FE 應該乘，不是除）
- **檔案:行號**：`src/gcsim/EnergyUnits.java:22`（`toForge`）
- **原因**：RATIO 定義為每 gJ 等於 2.5 FE，所以 `toGj` 是 `fe / RATIO`，`toForge` 應是 `gj * RATIO`。程式卻寫成 `gj / RATIO`，回報的 FE 消耗量只剩 40%（例如消耗 40 gJ 只回報 16 FE，而應為 100）。對應 `cable.case02`、`network.case02`。
- **修法**：改為 `Math.round(gj * RATIO)`。

---

## 不確定之處
- **Bug 4 的數量**：我依據原版 Galacticraft 與日誌判斷青銅應為 1:1，但沒有測試或原版資料可以直接確認。
- **氧氣收集器每週期上限 20 mB**（`OxygenCollector.java:5`，`MAX_OUTPUT_PER_CYCLE`）：日誌抱怨樹葉再多也只產 20，但此上限是明確定義的常數，我判斷可能是設計而非 bug，因此沒有修改。若原版設計也是固定上限，這不是問題。
- **倒數顯示的「停兩個 tick」**（`LaunchController.getSecondsLeft`）：使用無條件進位，10 秒會顯示 20 個 tick（ticksLeft 200 到 181），與一秒 20 tick 一致，我認為不是 bug，沒有改動。
- **電纜的 `pushInto` 與 `ForgeCable.pushForge`**：邏輯看起來正確，我依賴 Bug 1 與 Bug 9 修好對應的測試，但無法執行測試，所以這部分是靠讀程式推斷。
- **本次未執行任何編譯或測試**（依規則），以上所有修改皆為讀程式後的推論，最終結果需由評分腳本驗證。
- 未逐一審查 `SaveData`、`SealedRoom`、`RocketAssembler`、`FuelRefinery`、`Gravity` 等檔案的所有路徑；它們對應的測試目前皆為 PASS，故未動。
