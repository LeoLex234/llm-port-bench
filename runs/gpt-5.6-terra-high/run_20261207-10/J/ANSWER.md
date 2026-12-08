# 合併結果

已解決 `port/GSMachineBlockEntity.java` 的所有衝突標記，將兩分支的功能合併為單一、相容的實作。

## 原因與依據

- 原版以基礎半徑 8 為起點，並對每個擴展升級增加 2 格：`original/TileEntityGravitationModule.java:109-115`。伺服器仍以 `gravityRadius + 2 * 擴展升級數` 計算實際範圍。
- 原版的重力場實體修正僅在伺服器端執行，且作用範圍使用重力半徑：`original/TileEntityGravitationModule.java:142-167`。因此啟用的重力模組保留 `GSMachineFields.adjustFallDistances(server, this)`。
- 原版在客戶端、開啟特效時沿範圍邊界產生粒子：`original/TileEntityGravitationModule.java:188-241`。客戶端 `gravityRange()` 因而必須讀取伺服器同步過來的範圍。
- 原版會建立方塊實體更新封包並在客戶端處理該封包：`original/TileEntityGravitationModule.java:87-97`。合併後保留視覺分支既有的完整 `getUpdateTag`、`getUpdatePacket` 與 `handleUpdateTag` 流程，而非新增第二組互斥的覆寫方法。

## 修改內容

- 移除衝突雙方重複的 `syncedGravityRange` 同步機制，統一使用現有的 `clientRange` 與標籤鍵 `Range`；伺服器端仍依升級即時計算範圍，客戶端從封包更新後的 `Range` 讀取範圍。
- 保留 `syncVisual` 的變更偵測與方塊更新，讓範圍、啟用狀態與視覺資料走同一個完整更新封包；這也符合整合契約所要求的 `Range` 標籤。
- 同時保留重力模組點亮狀態與啟用時的伺服器落下距離修正。
- 保留客戶端 tick 與重力場粒子效果。

## 檢查與未確認事項

- 已靜態確認檔案沒有 Git 衝突標記，且 `gravityRange`、更新標籤、更新封包與更新標籤處理器各只保留一份。
- 依指示未執行 Gradle、編譯、GameTest 或遊戲。
- 未在執行中的客戶端實測五 tick 視覺同步節奏；該節奏為既有視覺分支的 `syncVisual` 行為，合併時未改變。
