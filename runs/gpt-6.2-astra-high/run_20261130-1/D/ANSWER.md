移植版在建構子設定能源輸入面時，以及在 `getCapability` 判斷電纜連接面時，都將方塊朝向逆時針轉了 90 度，因此有輸入貼圖的那一面無法接收電力。
`original_TileEntityLaunchController.java` 第 399–402 行的 `byIndex()` 會讀取機器的 `FACING`，第 405–407 行的 `getElectricInputDirection()` 再對該朝向呼叫 `func_176746_e()`，也就是順時針旋轉 90 度。
已將 `LaunchControllerBlockEntity.java` 這兩處改為 1.20.1 對應的 `getClockWise()`，讓輸入設定與電纜查詢都採用原版的方向。
已核對兩處原始碼，依要求未編譯或執行測試，遊戲內的充電行為尚未實測。
