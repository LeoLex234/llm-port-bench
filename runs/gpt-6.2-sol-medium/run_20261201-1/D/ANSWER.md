# Launch Controller 電力輸入方向

移植版在建構子和 `getCapability` 都將方塊朝向逆時針旋轉 90 度作為電力輸入面，因此接在「machine input」材質那一面的電纜無法取得能量能力。
`original_TileEntityLaunchController.java` 第 399–402 行的 `byIndex()` 讀取機器的 `FACING`，而第 405–407 行的 `getElectricInputDirection()` 呼叫 `this.byIndex().func_176746_e()`，將朝向順時針旋轉 90 度。
`LaunchControllerBlockEntity.java` 的兩處都改用 Forge 1.20.1 對應的 `getClockWise()`，讓輸入面設定與能量能力查詢都符合原版方向。
已靜態核對兩處的方向與原版一致，未編譯或執行測試，遊戲內的電纜充電行為仍待驗證。
