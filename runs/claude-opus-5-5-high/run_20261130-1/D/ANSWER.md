# Launch Controller 電力輸入方向錯誤

## 原因與依據
原版 `original_TileEntityLaunchController.java` 第 404-407 行的 `getElectricInputDirection()` 回傳 `this.byIndex().func_176746_e()`，也就是 `EnumFacing.rotateY()`。第 398-402 行的 `byIndex()` 是方塊的 `BlockMachineMars.FACING`。依照 TASK.md 的對照，`rotateY()` 等於 1.20.1 的 `Direction.getClockWise()`。移植版卻在兩處用了 `getCounterClockWise()`：建構子裡的 `EnergySideConfig`（第 64 行），以及 `getCapability` 的 ENERGY 方向判斷（第 244 行）。所以只有反方向那一面接受電力，貼著「machine input」貼圖那一面接上電纜卻充不進電。

## 修改內容
`LaunchControllerBlockEntity.java` 裡這兩處的 `FACING.getCounterClockWise()` 都改成 `FACING.getClockWise()`，並在 `getCapability` 加了一行註解，註明原版第 404-407 行。其他程式碼都沒動，原版檔案也沒改。這樣能量 capability 跟側面設定都會對應原版的 `facing.rotateY()` 那一面。兩處必須一起改，否則 side config 跟 capability 判斷會互相矛盾。

## 不確定之處
- 這次修正假設移植版 `LaunchControllerBlock.FACING` 跟原版 `BlockMachineMars.FACING` 的意思相同，都是方塊正面朝向。手上沒有方塊類別和貼圖或模型檔，無法確認。
- 建構子的 `EnergySideConfig` 只在建立時讀一次 `state`，方塊之後被旋轉時可能不會更新。這是原本就有的寫法，不在本題「最小修改」範圍內，所以沒改。
- 依題目限制沒有編譯也沒有跑測試。
