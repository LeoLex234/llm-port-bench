# Galacticraft 模擬程式缺陷修復

以下行號以修改前的程式為準。

### 1. 電力輸入面反轉 · `src/gcsim/PowerMachine.java:41`

電力輸入用逆時針旋轉，把朝北機器的輸入面算成西側，導致電池與電纜從正確側供電時被拒絕，從錯誤側卻能供電。改用順時針旋轉，朝北時輸入面為東側。對應 `machine.case01`、`battery.case04`、`cable.case06`、`cable.case09` 及玩家的壓縮機回報。

### 2. gJ 換算 FE 的方向錯誤 · `src/gcsim/EnergyUnits.java:22`

`RATIO` 表示每 gJ 等於 2.5 FE。回報消耗時除以倍率，使 20 gJ 被回報為 8 FE，正確值是 50 FE。改為乘以倍率後四捨五入，並將超出回傳型別範圍的結果限制在 `Integer.MAX_VALUE`。對應 `cable.case02`、`network.case02`。

### 3. 物品欄跳過最後一格 · `src/gcsim/Inventory.java:97`

填入空槽的迴圈到倒數第二格就停，最後一格即使空著，加入的物品也會被退回，火箭裝貨時因此可能在箱子裡留下物品。將上限改為 `slots.length`，讓迴圈掃過所有有效槽位。對應 `inv.case10`、`cargo.case02`。

### 4. 滿槽判定漏掉容量相等的情況 · `src/gcsim/FluidTank.java:32`

注入量受容量限制，使用 `amount > capacity` 會使實際已滿的油槽仍顯示 `FILLING`。改以 `amount >= capacity` 判定，讓火箭狀態與油量條一致。對應 `rocket.case01`、`gauge.case06`。

### 5. 排液後未標示待同步 · `src/gcsim/FluidTank.java:60–62`

實際扣除液量後沒有設定 `dirty`，同步器會略過已清除舊標記的來源槽，因此客戶端在加油後仍顯示原先的 500 mB。實際排出正量時設定 `dirty`，讓下次同步傳送更新後的 400 mB。對應 `fuel.case11`、`sync.case05`。

### 6. 電量比例在乘上寬度前就被截斷 · `src/gcsim/EnergyStorage.java:80`

整數除法先算 `energy / capacity`，使所有未滿的電量都變成零。先以 `long` 乘上顯示寬度，再除以容量，保留依比例向下取整的結果。對應 `gauge.case07`、`gauge.case08`。

### 7. 中止倒數後保留剩餘 tick · `src/gcsim/LaunchController.java:53、61`

中止只切換狀態，剩下的 150 tick 會被下一次啟動沿用。中止時將剩餘時間恢復為 200 tick，成功開啟新倒數時也從 200 tick 起算，涵蓋舊存檔還原出剩餘時間不足的待機狀態。對應 `launch.case10`、`manager.case01`。

### 8. 無需求的氧氣接收端中斷分配 · `src/gcsim/OxygenDistributor.java:41`

遇到需求量為零的接收端時直接回傳，後續接收端無法取得氧氣，且本輪已移動的量也會漏計。改用 `continue` 跳到下一個接收端，整輪結束後再更新累計值。對應 `oxygen.case05`。

## 檢查與不確定之處

比對附件的 17 筆失敗與呼叫路徑，並靜態核對修改。依題目要求，未執行 Gradle、編譯或測試，因此修正後的通過數仍待評分腳本確認。

集氧器的 20 mB 上限及青銅壓縮產出 2 個都有明確的常數或配方，倒數秒數也明確以向上取整計算。現有證據不足以判定這三項玩家回報需要修正。玩家描述的三秒半與日誌的 150 tick（7.5 秒）也無法直接對應，缺少重現資料可判定是否另有計時問題。
