# 合併結果

## 原因與依據

- 原版 `TileEntityGravitationModule.java:100-115` 在機器 tick 中依擴展模組增加重力半徑；`:142-167` 在範圍內修正實體落下距離，並在伺服器端執行；`:188-190` 以同一半徑繪製客戶端邊界效果。
- 原版 `TileEntityGravitationModule.java:88-96` 以更新封包傳遞機器資料。合併後的視覺封包使用 `Range`，現有 `M3LogicBatch2GameTests.java:137-140` 也以此鍵檢查擴展後的範圍，因此客戶端範圍讀取和封包格式維持 `Range`。

## 修改內容

- `port/GSMachineBlockEntity.java`：清除三處衝突標記。伺服器的 `gravityRange()` 保留半徑加擴展模組的計算；客戶端改讀視覺分支的 `clientRange`。
- 保留視覺分支的客戶端 tick、粒子、氣體收集器效果、農場顯示、泡泡與統一更新封包；加入 `onDataPacket()`，讓更新封包交給 `handleUpdateTag()` 處理。
- 伺服器 tick 保留 `syncVisual()`，並在重力範圍變更時立即送出方塊更新；重力機器啟動時呼叫 `GSMachineFields.adjustFallDistances()`。

## 檢查與未確認事項

- 已檢視合併後的關鍵區段，確認工作檔中沒有衝突標記，且 `Range` 的寫入、讀取及重力作用路徑一致。
- 依任務限制，未執行 Gradle、編譯、GameTest 或啟動遊戲；執行階段行為尚未驗證。
