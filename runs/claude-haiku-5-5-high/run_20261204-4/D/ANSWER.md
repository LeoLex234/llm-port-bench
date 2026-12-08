# ANSWER：發射控制器能量輸入面錯誤

## 原因與依據

移植版把「電力輸入面」設在 `FACING.getCounterClockWise()`（逆時針），但原版的輸入方向是 `FACING` 的 `rotateY()`（順時針）。原版 `original_TileEntityLaunchController.java` 第 405-407 行的 `getElectricInputDirection()` 回傳 `byIndex().func_176746_e()`，而第 401 行的 `byIndex()` 取得方塊的 `FACING`（找不到時回退 `NORTH`）。`func_176746_e()` 依題目對照表即 `rotateY()`，也就是 1.20.1 的 `Direction.getClockWise()`。移植版有兩處用錯方向：建構子第 64 行的 `EnergySideConfig` 把 INPUT 設在逆時針面，`getCapability` 第 244 行也只對逆時針面開放 `ENERGY` capability。因此接在原版輸入面（順時針面）的電纜拿不到能量能力，controller 永遠無法充電。

## 修改內容

在 `LaunchControllerBlockEntity.java` 中兩處都把 `.getCounterClockWise()` 改為 `.getClockWise()`：
- 第 64 行：建構子中 `EnergySideConfig` 的 INPUT 面。
- 第 244 行：`getCapability` 中允許 `ENERGY` 的面。

其餘程式碼未變動。原版檔案未修改。

## 為何正確

改為 `getClockWise()` 後，建構子的 INPUT 面與 `getCapability` 的開放面都與原版 `getElectricInputDirection()`（第 405-407 行）一致，因此電纜接在貼有 machine input 材質的那一面時能正常注入能量。兩處必須一起修：只改其中一處，能量設定與 capability 閘門會彼此不一致。

## 不確定之處

- 我無法從程式碼確認「machine input」材質實際貼在哪一面；此判斷是依原版的 `getElectricInputDirection()` 推得，未實際檢視材質或模型檔。
- `GCEnergyBlockEntity` 基底類別不在本次提供的檔案中，我未檢查它如何使用建構子傳入的 `EnergySideConfig`；若基底類別另有以 `getCounterClockWise()` 推導方向的邏輯，需另行確認。
- 依題目限制，未編譯或執行測試，修改僅以閱讀程式碼驗證。
