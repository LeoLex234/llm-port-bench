# 修復說明

## `EnergyStorage.java:80`

`getScaled` 先做 `energy / capacity` 的整數除法，再乘上刻度；未滿時結果會先被截成 0，導致半滿或部分充電的能量條顯示為空。改成先以 `long` 計算 `energy * scale / capacity`，保留正確的整數比例。

## `FluidTank.java:32`

`isFull` 使用 `amount > capacity`，但填充到容量上限時永遠不會回報滿載，造成火箭與燃料面板仍顯示 `FILLING`。改為 `amount >= capacity`。

## `FluidTank.java:60`

實際排出流體後只更新 `amount`，沒有標記 `dirty`；因此地面燃料槽的伺服器數值雖已減少，客戶端同步與排空後的封包流程仍看不到變化。排出成功時一併設為 dirty，讓 `SyncHub` 能送出更新。

## `EnergyUnits.java:22`

註解定義的是每 1 gJ 對應 2.5 FE，但 `toForge` 卻用除法，將 20 gJ 錯算成 8 FE，造成 Forge Energy 電纜消耗量偏低。改用 `gj * RATIO` 並四捨五入，與 `toGj` 的方向一致。

## `Inventory.java:97`

加入新堆疊的迴圈條件是 `i < slots.length - 1`，刻意漏掉最後一格；當前面格子無法容納時，物品會錯誤地留在來源箱。改為遍歷到 `slots.length`，使最後一格也能接收物品。

## `PowerMachine.java:41`

機器說明定義電力輸入在面向正面時的右側，但實作使用 `getCounterClockWise()`，因此 NORTH 面向的機器把 WEST 當輸入面，與電池、電纜及玩家看到的 EAST 接口相反。改用 `getClockWise()`；氧氣輸入面仍維持左側設定。

## `LaunchController.java:61`

中止倒數時只切回 `IDLE`，沒有把 `ticksLeft` 恢復為完整的 200 tick；重新開始會沿用剩餘倒數，導致中止後提早點火。中止時重設為 `COUNTDOWN_TICKS`，讓重新開始是完整十秒倒數。

## `OxygenDistributor.java:41`

遇到已滿、需求量為 0 的氧氣接收端時直接 `return`，後續仍有需求的接收端因此拿不到氧氣。改為 `continue`，跳過目前接收端並繼續分配給其他接收端。

## 不確定之處

未執行編譯、GameTest 或回歸測試，因本任務明確禁止執行；修正結果是依 `evidence/test-output.txt`、`evidence/game-log.txt` 與程式碼靜態比對推導。未發現需要修改但沒有足夠證據的其他問題。
