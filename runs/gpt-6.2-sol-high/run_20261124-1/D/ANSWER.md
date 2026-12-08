# Launch Controller 電力輸入修正

1.20.1 移植版將方塊朝向逆時針旋轉 90° 來選擇電力輸入面，導致接在機器輸入面貼圖那一側的電纜拿不到 Forge 能源能力。
原版 `original_TileEntityLaunchController.java` 第 399–402 行的 `byIndex()` 讀取方塊的 `FACING`，第 405–407 行的 `getElectricInputDirection()` 則對該朝向呼叫 `func_176746_e()`，也就是順時針旋轉 90° 的 `EnumFacing.rotateY()`。
將 `LaunchControllerBlockEntity.java` 建構子的 `EnergySideConfig` 與 `getCapability()` 的有側向能源判斷都改用等價的 `Direction.getClockWise()`，使輸入設定與電纜查詢在原版指定的同一側生效。
已靜態核對兩處方向與原版一致，遊戲內充電仍未驗證。
