# 完成說明

## 原因與依據

- `original/TileEntityGravitationModule.java:88-96`：更新封包須包含 tile entity 資料，客戶端收到後要載入該資料。
- `original/TileEntityGravitationModule.java:100-105`、`:152-164`：重力機器的 tick 在伺服器端修正作用範圍內的墜落距離，並將負值歸零；視覺粒子則只在客戶端產生（`:188-192`）。
- `port/M3LogicBatch2GameTests.java:139`：整合契約要求擴充模組使伺服器作用範圍達 10，且在更新標籤中以 `Range` 同步。
- `port/GSMachineFields.java:99-100,125-127,150`：客戶端作用範圍查詢及重力作用框都使用 `gravityRange()`。
- `port/GSMachineBlockEntity.java` 原衝突區塊：邏輯分支使用 `GravityRange`，視覺分支使用 `Range` 並同步泡泡、啟用狀態、田作物階段及視覺狀態。合併時保留兩個範圍鍵，以同一伺服器計算值寫入。

## 修改內容

- 解決 `port/GSMachineBlockEntity.java` 的三處衝突：客戶端 `gravityRange()` 改讀同步值；更新標籤保留父類別資料與視覺欄位，並同時寫入 `Range`、`GravityRange`；客戶端讀取兩種範圍鍵；伺服器 tick 同時保留重力墜落修正、亮燈及視覺更新。
- 新增本檔 `ANSWER.md`。

## 檢查與未確定事項

- 只以文字檢視確認 `GSMachineBlockEntity.java` 不再含衝突標記，並核對現有 GameTest 契約及原版行為摘錄。
- 未執行編譯或測試，依題目限制辦理；因此尚未確認編譯結果與執行期封包相容性。
- 原版依據集中於 `TileEntityGravitationModule.java`；分支行為的判斷另依工作檔衝突區塊及測試契約，未修改測試。
