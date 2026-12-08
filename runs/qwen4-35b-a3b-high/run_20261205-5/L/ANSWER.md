# ANSWER.md

以下為找到的 bug 與修法（行號以修改前為準）。

## 1. 機器電源輸入面方向錯誤（PowerMachine.java:41）
- **原因**：`getPowerInputFace()` 使用 `facing.getCounterClockWise()`，但規格（類別註解與說明書）是「電源接在機器正面右側」。面向北時右側應為東（EAST），CCW 卻给出西（WEST）。因此電纜接在正確面（右側）時 `canConnectPower` 拒絕收電、接在錯誤面（左側）反而收電。這解釋了 `machine.case01`（NORTH 應为 EAST 卻是 WEST）、`cable.case06`（應 pushed 10 卻是 0）、`cable.case09`（應 0 卻是 10）、`battery.case04`（放電時目標機器以錯誤面檢查而拒絕收電，moved 為 0），以及玩家回報「電纜接東邊不充電、接西邊反而會充」。氧氣面（左側）用 CCW 是正確的，不動。
- **修法**：改為 `return facing.getClockWise();`。

## 2. gJ 轉 FE 換算方向相反（EnergyUnits.java:22）
- **原因**：`RATIO = 2.5` 的註解是「FE per gJ」（1 gJ = 2.5 FE），`toGj` 正確地用 `fe / RATIO`，但 `toForge` 却寫成 `Math.round(gj / RATIO)`，把乘寫成除。消耗回報因此縮小 6.25 倍：`cable.case02`（應 50 FE 回報 8）、`network.case02`（應 100 回報 16）。
- **修法**：改為 `return Math.round(gj * RATIO);`。

## 3. EnergyStorage.getScaled 整數除法先除後乘（EnergyStorage.java:80）
- **原因**：`energy / capacity * scale` 中 `energy / capacity` 是先做 int 除法，未滿容量時恒為 0，所以能量條永遠是空的。`gauge.case07`（半格應 8 却是 0）、`gauge.case08`（應 6 卻是 0）。
- **修法**：改為先乘後除：`return (int) ((long) energy * scale / capacity);`（用 long 避免溢出）。

## 4. FluidTank.isFull 用錯比較（FluidTank.java:32）
- **原因**：`amount > capacity` 在恰滿時（amount == capacity）回傳 false，導致狀態顯示「FILLING」而非「FULL」。`rocket.case01`、`gauge.case06`。
- **修法**：改為 `return amount >= capacity;`。

## 5. FluidTank.drain 沒有標記 dirty（FluidTank.java:60-62）
- **原因**：`drain` 扣量後未設 `dirty = true`，SyncHub 不會把變更送給客戶端。`sync.case05`（drain 後應有 1 個封包卻是 0）、`fuel.case11`（客戶端看地面儲槽仍停留在舊值 500，應为 400）。
- **修法**：在 `amount -= drained;` 後加上 `dirty = true;`。

## 6. OxygenDistributor.distribute 遇到無需求的 sink 就提前結束（OxygenDistributor.java:41）
- **原因**：`if (want <= 0) { return moved; }` 只要碰到一個不需要氧氣的 sink 就終止整輪分配，後面的 sink 完全分不到。`oxygen.case05`（應 moved 10 卻是 0）。
- **修法**：改為 `continue;`，只跳過該 sink。

## 7. LaunchController.abort 未重設計時器（LaunchController.java:57-62）
- **原因**：`abort()` 只把 state 改回 IDLE，`ticksLeft` 停留在中斷時的值（例如 150）。重新 `start()` 後倒數從舊值繼續，火箭提前起飛（日誌「LAUNCHED after 150 ticks」、`launch.case10` 應 200 却是 150），也解釋 `manager.case01`（中止後重新開始再跑，預期仍在 COUNTDOWN 卻因舊倒數歸零而 LAUNCHED）。
- **修法**：在 `abort()` 中加上 `ticksLeft = COUNTDOWN_TICKS;`。

## 8. Inventory.addItem 放入空_slot 時跳過最後一格（Inventory.java:96）
- **原因**：第二個迴圈條件是 `i < slots.length - 1`，永遠不使用最後一個空 slot。當唯一空 slot 是最後一格時，物品放不進去而以 leftover 返回。`inv.case10`（leftover 應 0 卻是 64）、`cargo.case02`（貨艙最後一格放得下的 1 個物品留在箱子裡）。
- **修法**：改為 `for (int i = 0; i < slots.length && !rest.isEmpty(); i++)`。

---

# 不確定之處

1. **CompressorMachine 青銅錠壓縮出 2 個（CompressorMachine.java:20）**：日誌玩家覺得怪，但 `compressor.case01-07` 全部 PASS，代表測試就是預期 bronze ×2，因此未動。若原版設計是 1 個，這是另一個未爆的 bug，但改了會弄壞測試。
2. **OxygenCollector.MAX_OUTPUT_PER_CYCLE = 20**：日誌說「樹葉再多也一樣」，與此上限一致，且 oxygen 測試除 case05 外全 PASS，判斷為預期行為，未動。
3. **倒數畫面「10 秒停兩個 tick 才變 9」**：`getSecondsLeft()` 用無條件進位，開頭顯示 10 約 1 秒属正常；此描述較像觀察錯覺或輕微顯示延遲，未找到對應的明確 bug，未動。
4. **EnergyUnits.toGj 的 int 截斷**：`fe / 2.5F` 無條件捨入（如 3 FE → 1 gJ），可能造成轻微损耗，但所有 power/network 測試通過，未改動捨入策略。
5. **Battery.discharge 假設機器電源面正對電池**：修好 PowerMachine 的 CW 面後，`battery.case04` 應可通過（電池在機器右手邊時 face 相符），但我看不到測試原始碼，無法 100% 確認幾何設定。