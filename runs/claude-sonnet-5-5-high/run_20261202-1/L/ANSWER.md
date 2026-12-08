# ANSWER

以下行號皆為修改前的行號。未編譯、未跑測試，修正依讀碼推論，與 test-output 對照。

## 1. 電力輸入面左右相反
- 檔案:行號：`src/gcsim/PowerMachine.java:40-42`（`getPowerInputFace`）
- 原因：類別註解說電力在機器右手邊、氧氣在左手邊，但電力輸入面用了 `getCounterClockWise()`，與氧氣面（左側）相同。面向北時電力面變成西，而不是東。玩家回報「接東邊不充電、接西邊會充」就是這個。連帶造成 machine.case01、cable.case06、cable.case09、battery.case04 失敗（電池、電纜是靠 `receiveEnergy` 的面判斷）。
- 修法：改成 `facing.getClockWise()`。氧氣面維持 `getCounterClockWise()`。

## 2. FE 換算方向錯誤
- 檔案:行號：`src/gcsim/EnergyUnits.java:18-23`（`toForge`）
- 原因：1 gJ = 2.5 FE，`toGj` 是 `fe / 2.5`，但 `toForge` 也用 `gj / RATIO`，兩邊都在除，沒有互為反運算。50 FE 換成 20 gJ 後，回報成 8 FE。造成 cable.case02（預期 50，得 8）、network.case02（預期 100，得 16）。
- 修法：改成 `Math.round(gj * RATIO)`。

## 3. 電量條用整數除法
- 檔案:行號：`src/gcsim/EnergyStorage.java:76-81`（`getScaled`）
- 原因：`energy / capacity * scale` 先做整數除法，只要沒滿就變 0。半滿的 16 格條應為 8 格，結果是 0 格。造成 gauge.case07、gauge.case08。
- 修法：改成 `(int) ((long) energy * scale / capacity)`，與 `FluidTank.getScaled` 一致。

## 4. 油槽「滿」判斷錯誤
- 檔案:行號：`src/gcsim/FluidTank.java:31-33`（`isFull`）
- 原因：用 `amount > capacity`，但 amount 最多只會等於 capacity，所以永遠不會是 true。火箭加滿後仍顯示 FILLING。造成 rocket.case01、gauge.case06。
- 修法：改成 `amount >= capacity`。

## 5. 抽取流體沒有標記 dirty
- 檔案:行號：`src/gcsim/FluidTank.java:55-64`（`drain`）
- 原因：`fill`、`setAmount` 會設 `dirty = true`，`drain` 實際扣量時沒設。SyncHub 只送 dirty 的值，所以地面油槽被抽走後，客戶端仍看到舊值（fuel.case11：預期 400，得 500）。drain 之後沒有封包（sync.case05：預期 1 個，得 0）。
- 修法：真正扣量時加上 `dirty = true`。

## 6. 物品欄放入物品時漏掉最後一格
- 檔案:行號：`src/gcsim/Inventory.java:97`（`addItem` 第二個迴圈）
- 原因：迴圈條件是 `i < slots.length - 1`，最後一個空格永遠不會用到。物品欄剩最後一格時，整疊 64 個回傳為剩餘。造成 inv.case10（leftover 預期 0，得 64）與 cargo.case02（箱子剩 1 個）。
- 修法：改成 `i < slots.length`。

## 7. 氧氣分配遇到「已滿」的接收端就整個結束
- 檔案:行號：`src/gcsim/OxygenDistributor.java:40-42`（`distribute`）
- 原因：某個 sink 的 `demand() <= 0`（已滿）時用 `return moved`。排在它後面、還沒滿的 sink 就分不到氧氣，`totalDistributed` 也沒累加。造成 oxygen.case05（預期 10，得 0）。
- 修法：改成 `continue`，跳過這個 sink，繼續處理下一個。

## 8. 中止倒數後沒有重設剩餘 tick
- 檔案:行號：`src/gcsim/LaunchController.java:57-62`（`abort`）
- 原因：`abort()` 只把狀態設回 IDLE，`ticksLeft` 維持中止時的值（遊戲日誌中是 150）。重新開始後只剩 150 tick 就起飛，玩家看到的就是「才倒數三秒半火箭就飛走」（日誌 `LAUNCHED after 150 ticks`）。造成 launch.case10（預期 200，得 150）與 manager.case01（預期 COUNTDOWN，得 LAUNCHED）。燃料用完時 `tick()` 內呼叫的也是 `abort()`，同樣會受影響。
- 修法：`abort()` 內加 `ticksLeft = COUNTDOWN_TICKS;`。

## 不確定之處
- 氧氣收集器上限 `OxygenCollector.MAX_OUTPUT_PER_CYCLE = 20`（`OxygenCollector.java:5,33`）。日誌說樹葉再多也只產 20 mB。這是明確寫出的常數，oxygen.* 測試全過，我判斷是設計值，沒有動。不確定原版數值是否更高。
- 青銅錠壓縮出 2 個（`CompressorMachine.java:17`）。我認為這是原版配方（壓縮青銅 ×2），不是 bug，沒有動。
- 倒數畫面 10 秒會停兩個 tick（`LaunchController.getSecondsLeft`）。這個函式用無條件進位，200 到 181 tick 都顯示 10，是正常行為，沒有動。
- 火箭貨艙大小（`Rocket.java:18`，1 階 0 格、2 階 18 格、3 階 36 格）、`Gravity` 的數值與 `SealedRoom` 把貼著邊界的格子視為洩漏，我沒有原版資料可對照。相關測試都通過，沒有動。
- `EnergyUnits.toGj` 用截斷、`toForge` 用四捨五入，來回換算可能差 1。測試都過，沒有動。
- `SaveData` 有 `writeMachine`，但沒有對應的 `readMachine`（`SaveData.java:74-78`）。相關測試都過，可能是原本就沒有這個功能，沒有動。
