# 合併重力機器邏輯與視覺分支

## 原因與依據

- 原版 `original/TileEntityGravitationModule.java:142-150` 以 `getGravityRadius()` 建立作用範圍，並在 `151-167` 對範圍內實體執行伺服器端校正；移植端的 `GSMachineFields.adjustFallDistances` 仍只在重力機器啟動時由伺服器 tick 呼叫，保留這項邏輯功能。
- 原版 `original/TileEntityGravitationModule.java:188-240` 以同一個半徑畫出客戶端效果。視覺分支用 `gravityRange()` 畫邊界，所以客戶端必須讀到伺服器同步來的範圍。
- `port/M3LogicBatch2GameTests.java:126-143` 契約要求擴展模組影響重力範圍，且更新標籤以 `Range` 欄位送出擴展後的值（測試預期為 10）。

## 修改內容

- 只修改 `port/GSMachineBlockEntity.java`，移除三處合併標記。
- `gravityRange()` 在伺服器端仍回傳 `gravityRadius + 2 * expanderCount`；客戶端改讀同步欄位 `clientRange`。作用實體範圍仍由 `GSMachineFields` 的原版半徑邏輯處理。
- 合併視覺分支的 client tick、重力場粒子、氣體收集器效果、氣泡/農場視覺更新標籤、每五 tick 的更新通知，以及農場 render bounding box。
- `getUpdateTag()` 將客戶端視覺資料與 `Range` 一起傳送；更新封包適用於所有機器，`handleUpdateTag()` 解析視覺資料，`onDataPacket()` 將封包交給同一解析器。
- 伺服器重力機器仍會設定亮燈狀態並在啟動時呼叫 `GSMachineFields.adjustFallDistances`；另外執行視覺更新通知，維持兩個分支的功能。

## 檢查與限制

- 靜態檢視衝突標記與相關方法，確認每個更新標籤/封包處理方法只有一份，並確認重力伺服器校正及視覺同步呼叫都存在。
- 依題目要求，未執行指令型建置、Gradle、編譯或測試。
- 未確認編譯或 GameTest 結果；原版沒有提供擴展器對實體作用半徑的直接依據，本答案按測試契約保留既有服務端擴展範圍計算，原版只用來確認機器作用時機與基礎半徑。