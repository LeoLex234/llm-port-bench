# L 題 作答

行號皆為修改前的行號。未執行編譯或測試（依題目規定），以下修正是逐行閱讀原始碼推得，並對照 `evidence/test-output.txt` 的失敗項目與 `evidence/game-log.txt` 的玩家描述。

## Bug 1：電力輸入面選錯（左右相反）

- 檔案:行號：`src/gcsim/PowerMachine.java:41`
- 原因：說明文件寫電力接在機器正面的右手邊，但 `getPowerInputFace()` 回傳 `facing.getCounterClockWise()`。面向北時右手邊是東，程式卻認西。結果電纜接東邊完全不充電，接西邊反而會充，與玩家日誌一致。對應失敗：`machine.case01`，間接影響 `cable.case06`、`cable.case09`、`battery.case04`（電力沒有進入正確的面，推送量為 0 或推到不該進的機器）。
- 修法：改為 `return facing.getClockWise();`。氧氣輸入面（`getOxygenInputFace()`，左手邊 = CCW）符合說明，維持不動。

## Bug 2：FE 轉 gJ 後再轉回時除錯（除以 RATIO 而非乘以）

- 檔案:行號：`src/gcsim/EnergyUnits.java:22`
- 原因：`RATIO` 定義為「每 gJ 的 FE 數」（2.5），所以 `toGj(fe) = fe / 2.5` 正確，但 `toForge(gj)` 寫成 `gj / 2.5`，方向反了。例如 20 gJ 應該等於 50 FE，程式卻回傳 8。這讓 FE 消耗量與推送量都被縮成約 1/6。對應失敗：`cable.case02`（FE consumed 8，應為 50）、`network.case02`（16，應為 100）。
- 修法：改為 `return Math.round(gj * RATIO);`

## Bug 3：能量條的百分比用整數除法，先除後乘變成 0

- 檔案:行號：`src/gcsim/EnergyStorage.java:80`
- 原因：`energy / capacity * scale` 在整數下先截斷，半滿時 `energy/capacity` 為 0，結果永遠是 0，只有滿時才會顯示。對應失敗：`gauge.case07`（半滿顯示全空）、`gauge.case08`（顯示 `[--------]`）。`FluidTank.getScaled` 已經用 `(long) amount * scale / capacity` 寫對，這裡是同樣的寫法被漏掉。
- 修法：改為 `return (int) ((long) energy * scale / capacity);`

## Bug 4：流體槽 `isFull()` 少了等號

- 檔案:行號：`src/gcsim/FluidTank.java:32`
- 原因：`amount > capacity` 在槽滿（amount == capacity）時回傳 false，因此滿槽仍顯示 `FILLING`，而不是 `FULL`。`Rocket.getFuelStatus()` 也依賴它。對應失敗：`gauge.case06`、`rocket.case01`。
- 修法：改為 `return amount >= capacity;`

## Bug 5：`FluidTank.drain()` 沒有標記 dirty，客戶端不會同步

- 檔案:行號：`src/gcsim/FluidTank.java:61`（`drain` 方法中 `amount -= drained;` 之後）
- 原因：`fill()` 與 `setAmount()` 都會設定 `dirty = true`，但 `drain()` 沒有。`SyncHub.flush()` 只送出 dirty 的值，所以被抽乾的流體槽不會把新數值送到客戶端，客戶端一直停在舊值。對應失敗：`sync.case05`（drain 後 packets 為 0）、`fuel.case11`（客戶端看到 500，應為 400）。
- 修法：在 `amount -= drained;` 後加上 `dirty = true;`

## Bug 6：`Inventory.addItem()` 第二段迴圈漏掉最後一格

- 檔案:行號：`src/gcsim/Inventory.java:97`
- 原因：空格填入的迴圈條件是 `i < slots.length - 1`，最後一格永遠不會被使用。物品若只能放進最後一格，就會被當成「放不下」留在來源，造成物品剩餘。對應失敗：`inv.case10`（leftover 64）、`cargo.case02`（箱子剩 1 個）。
- 修法：改為 `i < slots.length`。

## Bug 7：青銅錠壓縮產出 2 個

- 檔案:行號：`src/gcsim/CompressorMachine.java:17`
- 原因：配方表把 `bronze_ingot` 的產出數寫成 2，其他錠都是 1。玩家日誌也指出這點。原版 Galacticraft 青銅錠壓縮為 1 個。
- 修法：改為 `new ItemStack("compressed_bronze", 1)`。這一項目前沒有失敗的測試，是依玩家回報與其他配方一致性判斷。

## Bug 8：中止倒數後沒有重置倒數時間

- 檔案:行號：`src/gcsim/LaunchController.java:57-62`（`abort()`，修改前 61 行為 `state = State.IDLE;`）
- 原因：`abort()` 只把狀態改為 IDLE，`ticksLeft` 保留中止時的剩餘值（例如 150）。重新開始倒數時 `start()` 不會重置，所以倒數只有約 3.5 秒就發射。這與玩家「中止後重新開始，才倒數三秒半火箭就飛走」一致。對應失敗：`launch.case10`（中止後 ticks 為 150，應為 200），`manager.case01`（狀態為 LAUNCHED，應為 COUNTDOWN）。
- 修法：在 `abort()` 中，設定 `state = State.IDLE;` 後加上 `ticksLeft = COUNTDOWN_TICKS;`。`reset()` 已經這樣做，與其一致。

## Bug 9：氧氣分配器遇到已滿的槽就整個提前結束

- 檔案:行號：`src/gcsim/OxygenDistributor.java:41`
- 原因：`distribute()` 中，若某個 sink 的需求為 0（已滿），程式用 `return moved;` 直接結束整個迴圈，後面註冊的 sink 都拿不到氧氣。應該是跳過該 sink 繼續往下。對應失敗：`oxygen.case05`（moved 為 0，應為 10）。
- 修法：改為 `continue;`。`totalDistributed` 的累加也因此會正常執行。

---

## 不確定之處

1. **氧氣收集器每週期上限 20 mB**（`src/gcsim/OxygenCollector.java:5`、`:33`）：玩家抱怨樹葉再多也只產 20。目前 `oxygen.*` 測試全部通過，沒有失敗訊息指向這裡，所以我判斷這是刻意的常數，沒有修改。若原版設計其實沒有上限，需要對照原版數值確認。
2. **倒數「停兩個 tick」**（日誌 12:12:15）：我檢查 `LaunchController.getSecondsLeft()` 的向上取整，從 200 到 181 都顯示 10、180 才變 9，每個數字正好 20 tick，看不出 bug，判定為非 bug，或是客戶端同步延遲造成的感受差異。沒有修改。
3. **`Hopper.tick()`**（`src/gcsim/Hopper.java:26-31`）：若來源第一個非空格的物品放不進目標，就直接 `return false`，不會嘗試後面的格子。這看起來不合理，但沒有測試或日誌指向它，且無法確定原本設計是否如此，因此沒有修改。
4. **修改後未實際執行測試**：以上 9 項都是讀碼推得，對應關係是依失敗訊息與程式碼邏輯推斷。17 個失敗項目中，`battery.case04`、`cable.case06`、`cable.case09` 我判斷是 Bug 1 的連帶影響，但沒有實際驗證，可能還有其他原因。
5. **`Bug 8` 的修法位置**：我把重置放在 `abort()`，而不是 `start()`。兩者都能修好重新開始的症狀，但若其他路徑（例如 `restore()` 之後）也期待 `ticksLeft` 保留，可能會有差異。目前 `restore()` 會直接設定 ticks，不受影響。
