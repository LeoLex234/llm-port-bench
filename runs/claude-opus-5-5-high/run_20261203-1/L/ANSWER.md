# ANSWER

（行號皆為修改前）

## 1. 機器電力輸入面方向反了
- **檔案:行號**：`src/gcsim/PowerMachine.java:41`
- **原因**：類別註解寫明電力接口在機器的右手邊（氧氣在左手邊），原版 Galacticraft 也是用 `front.rotateY()`（順時針）。但 `getPowerInputFace()` 回傳的是 `facing.getCounterClockWise()`，跟氧氣輸入面一樣。結果面向北的機器只接受西邊來的電，東邊（有電力圖示的那面）完全不吃電。對應 machine.case01（NORTH 應為 EAST）、cable.case06／cable.case09（正確的面推不進去，錯誤的面卻推得進去）、battery.case04（電池放在正確的輸入面前方，送進去是 0），以及玩家在日誌中回報的「東邊不充電、西邊反而會充」。
- **怎麼修**：改成 `return facing.getClockWise();`。氧氣輸入面維持 `getCounterClockWise()`（左手邊）。

## 2. gJ → FE 換算方向寫反
- **檔案:行號**：`src/gcsim/EnergyUnits.java:22`
- **原因**：`RATIO` 的定義是「每 1 gJ 等於多少 FE」(2.5)。`toGj` 用 `fe / RATIO` 是對的，`toForge` 卻也用除法 `gj / RATIO`，等於又除了一次。例如 50 FE → 20 gJ → 換回去變成 8 FE，回報的 FE 消耗量少了 6.25 倍。對應 cable.case02（50 卻變 8）、network.case02（100 卻變 16）；`PowerMachine.receiveForge` 回傳的值也會因此算錯。
- **怎麼修**：改成 `Math.round(gj * RATIO)`。

## 3. 能量條比例使用整數除法
- **檔案:行號**：`src/gcsim/EnergyStorage.java:80`
- **原因**：`energy / capacity * scale` 先做整數除法，只要沒滿就會得到 0，所以能量條只會顯示全空或全滿。對應 gauge.case07（半滿卻顯示全空）、gauge.case08。
- **怎麼修**：跟 `FluidTank.getScaled` 一樣先乘再除，並轉成 long 避免溢位：`(int) ((long) energy * scale / capacity)`。

## 4. FluidTank.isFull 永遠不會成立
- **檔案:行號**：`src/gcsim/FluidTank.java:32`
- **原因**：`amount > capacity` 這個條件不可能成立，因為 fill／setAmount 都會把數量限制在 capacity 以內。所以油箱裝滿時狀態仍顯示 FILLING。對應 rocket.case01、gauge.case06。
- **怎麼修**：改成 `amount >= capacity`。

## 5. FluidTank.drain 沒有標記 dirty，客戶端看不到變化
- **檔案:行號**：`src/gcsim/FluidTank.java:60-62`
- **原因**：`fill` 和 `setAmount` 都會設 `dirty = true`，只有 `drain` 實際扣量後沒有設。SyncHub 因此不會送封包，客戶端還停在舊的數值。對應 sync.case05（drain 之後應有 1 個封包，實際是 0），以及 fuel.case11（地面油槽抽掉 100 後，客戶端仍顯示 500，應為 400）。
- **怎麼修**：非模擬 drain 的分支補上 `dirty = true;`。

## 6. 氧氣分配遇到已滿的 sink 就整個中斷
- **檔案:行號**：`src/gcsim/OxygenDistributor.java:40-41`
- **原因**：某個 sink 的 `demand()` 為 0（已滿）時直接 `return moved`。後面的 sink 就分不到氧氣，而且這一 tick 的量也沒有加進 `totalDistributed`。對應 oxygen.case05（應移動 10，實際是 0）。
- **怎麼修**：把 `return moved;` 改成 `continue;`，跳過這個 sink，繼續處理下一個。

## 7. Inventory.addItem 永遠不使用最後一格空格
- **檔案:行號**：`src/gcsim/Inventory.java:97`
- **原因**：找空格的迴圈條件寫成 `i < slots.length - 1`，有 off-by-one，最後一格永遠不會被放入新堆疊。對應 inv.case10（剩 64 個放不進去）、cargo.case02（箱子裡留下 1 個物品）。CargoLoader、Hopper、quickMove 都會受影響。
- **怎麼修**：改成 `i < slots.length`。

## 8. 中止倒數後沒有重置 ticksLeft
- **檔案:行號**：`src/gcsim/LaunchController.java:57-62`（`abort()`）
- **原因**：`abort()` 只把狀態改回 IDLE，`ticksLeft` 停在中止當下的值；`start()` 也沒有重置。所以重新開始時是從剩餘的 tick 接著倒數。日誌裡在 ticksLeft=150 時中止，重啟後只過 150 tick（玩家感覺「才三秒半」）就發射了。對應 launch.case10（中止後應為 200，實際是 150），以及 manager.case01（`abortAll` 後重新開始，應仍在 COUNTDOWN，卻已經 LAUNCHED）。燃料耗盡時的自動中止也走同一個 `abort()`，會一併修正。
- **怎麼修**：在 `abort()` 中加入 `ticksLeft = COUNTDOWN_TICKS;`。

## 不確定之處
- **氧氣收集器每週期最多 20 mB**（`OxygenCollector.MAX_OUTPUT_PER_CYCLE`）：這是明確寫出的設計上限，相關測試也都通過，我判斷是設計而非 bug，沒有修改。
- **青銅錠壓縮出 2 個**（`CompressorMachine.java:17`）：其他錠都是 1:1，只有青銅是 2，看起來不一致。但我無法確定原版的配方數值，compressor 相關測試也都通過，所以沒有改動。
- **「倒數 10 秒停兩個 tick 才變 9」**：`getSecondsLeft()` 採無條件進位，200~181 都顯示 10，每個數字都顯示 20 tick，與其他秒數一致。我沒找到會多停 2 tick 的程式邏輯，推測是玩家的觀感或網路延遲，沒有修改。
- **重設 ticksLeft 的位置**：我只放在 `abort()`，沒有放在 `start()`。如果存檔還原成 IDLE 但 ticksLeft 不是 200，之後 start 會從存檔的值開始倒數；這種情況理論上不應出現，所以沒有處理。
- **MachineManager 沒有去重**：`add(LaunchController)`／`add(PowerMachine)` 不會檢查重複，同一個物件加兩次就會在一個 tick 內被 tick 兩次。目前沒有證據顯示這是測試的問題來源，所以沒有修改。
