# 合併重力機器邏輯與視覺分支

## 原因與依據

- `original/TileEntityGravitationModule.java:142-167` 建立以機器重力半徑為界的範圍，並在伺服器端修正範圍內實體的掉落距離；因此保留 `GSMachineFields.adjustFallDistances(server, this)`，且只在伺服器 tick 的重力機器啟用時呼叫。
- `original/TileEntityGravitationModule.java:168-185` 將客戶端與伺服器分支分開；客戶端需要自己的同步範圍，伺服器則使用實際升級後的範圍。合併後 `gravityRange()` 在客戶端讀 `clientRange`，伺服器仍計算 `gravityRadius + 2 * MODULE_EXPANDER`。
- `original/TileEntityGravitationModule.java:187-241` 顯示重力場邊界粒子只屬於客戶端效果，因此保留視覺分支的 `clientTick()` 與 `gravityField()`。
- 現有契約 `port/M3LogicBatch2GameTests.java:137-140` 要求更新標籤以 `Range` 傳送擴大後的範圍；合併後保留 `Range`，並額外寫入 `GravityRange` 以兼容另一分支的既有封包名稱。

## 修改內容

- 修改 `port/GSMachineBlockEntity.java`：
  - 解決 `gravityRange()` 衝突，區分伺服器實際範圍與客戶端同步範圍。
  - 合併客戶端粒子、氣體收集器效果、農場作物視覺資料與渲染包圍盒。
  - 合併 `getUpdateTag()`、`getUpdatePacket()`、`handleUpdateTag()` 與 `onDataPacket()`；視覺資料使用 `Range`，並接受 `GravityRange` 作為相容備援。
  - 保留伺服器端範圍變更通知、重力掉落距離修正，以及視覺資料的週期同步。
  - 未修改衝突標記以外的工作檔內容。

## 已做的檢查

- 搜尋 `port/GSMachineBlockEntity.java`，確認已沒有 `<<<<<<<`、`=======` 或 `>>>>>>>` 衝突標記。
- 檢查合併後的 `gravityRange()`、更新封包方法、`syncVisual()` 與伺服器重力 tick 區段。
- 沒有執行 Gradle、編譯、GameTest、回歸測試或任何會開視窗/發出聲音的程式，符合本題限制。

## 尚未確認與不確定之處

- 因題目明確禁止編譯與測試，尚未由 Java 編譯器確認 Forge 版本中的 `super.getUpdateTag()`、封包 callback 簽名及 `blockChanged()` 的實際 API 相容性。
- 尚未執行 GameTest，因此只能依現有測試契約與原版行號確認合併方向，不能宣稱執行結果通過。
