# Launch Controller 充電方向修正

移植版將方塊朝向逆時針旋轉後的側面設為能源輸入，也只在該側提供 Forge 能源能力，因此電纜接在顯示機器輸入材質的一側時無法充電。
`original_TileEntityLaunchController.java` 第 399–402 行的 `byIndex()` 會讀取方塊的 `FACING`，第 405–407 行的 `getElectricInputDirection()` 則呼叫 `byIndex().func_176746_e()`，將朝向順時針旋轉 90 度。
因此將 `LaunchControllerBlockEntity.java` 的能源輸入設定與側面能力判斷都改為 1.20.1 對應的 `getClockWise()`，讓兩處都採用原版的輸入側。
已比對原版方法並靜態核對兩處修改，尚未透過編譯、測試或遊戲確認實際充電。
