# 合併重力機器邏輯與視覺分支

## 原因與依據

- 原版 `TileEntityGravitationModule.java:110-121` 以半徑 8 為基礎，升級槽每個擴展模組增加 2；移植版的伺服器 `gravityRange()` 維持半徑加擴展模組的計算，客戶端則使用已同步的範圍。
- 原版 `TileEntityGravitationModule.java:142-167` 依重力範圍建立作用盒並在伺服器端調整實體墜落距離。保留邏輯分支的伺服器呼叫，讓啟用的重力機器繼續套用該效果。
- 原版 `TileEntityGravitationModule.java:188-245` 以相同作用盒邊界逐 tick 顯示粒子；保留視覺分支的客戶端粒子更新。
- 原版 `TileEntityGravitationModule.java:87-97` 提供更新封包並在客戶端套用資料。整合測試 `M3LogicBatch2GameTests.java:125-143` 也要求擴展後作用範圍為 10，且更新標籤的 `Range` 欄位可讀取。

## 修改內容

- `port/GSMachineBlockEntity.java`：移除重力範圍、更新封包及伺服器 tick 的衝突標記，保留伺服器重力效果、客戶端粒子、視覺同步與水耕渲染資料。
- 合併更新標籤時同時寫入 `Range` 和重力機器專用的 `GravityRange`；接收端可讀取兩種欄位，並持續更新客戶端範圍與視覺鏡像。
- `syncVisual(server)` 和重力機器的伺服器效果都在計算 `active` 後執行；範圍變化仍會觸發區塊更新。

## 檢查與未確認事項

- 檢查了 `GSMachineBlockEntity.java`，確認沒有剩餘衝突標記。
- 未執行編譯、Gradle 或 GameTest，依照任務限制；因此尚未驗證編譯與執行時行為。
