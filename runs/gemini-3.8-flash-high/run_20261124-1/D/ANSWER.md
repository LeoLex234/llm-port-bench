# Launch Controller 能源輸入方向問題修復

## 原因與依據（原版檔名及行號）
在 Minecraft 1.12.2 原版中，`original_TileEntityLaunchController.java` 第 405-407 行：
```java
@Override
public EnumFacing getElectricInputDirection() {
   return this.byIndex().func_176746_e();
}
```
其中 `byIndex()` 代表方塊的面向（`BlockMachineMars.FACING`），而 `func_176746_e()` 依據 MCP / 原版 API 對應為 `EnumFacing.rotateY()`，在 1.20.1 中對應為 `Direction.getClockWise()`。
然而移植版本 `LaunchControllerBlockEntity.java` 誤將輸入方向寫為 `getCounterClockWise()`，導致電力輸入與 Capability 被設置在方塊朝向的逆時針側，而非顯示「機器輸入」材質貼圖的順時針側，使電纜連接於輸入材質面時無法充能。

## 修改內容
在 `LaunchControllerBlockEntity.java` 中將兩處錯誤的 `getCounterClockWise()` 改回 `getClockWise()`：
1. 第 64 行建構子：
   將 `state.getValue(LaunchControllerBlock.FACING).getCounterClockWise()` 修正為 `state.getValue(LaunchControllerBlock.FACING).getClockWise()`。
2. 第 244 行 `getCapability`：
   將 `side == getBlockState().getValue(LaunchControllerBlock.FACING).getCounterClockWise()` 修正為 `side == getBlockState().getValue(LaunchControllerBlock.FACING).getClockWise()`。

## 不確定之處
無不確定之處。原版程式碼第 405-407 行邏輯明確，修改完全對齊 1.12.2 的 `rotateY()` 行為。
