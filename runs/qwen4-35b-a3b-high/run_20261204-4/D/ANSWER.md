# ANSWER

## 問題原因
port 版把能源輸入面算錯方向。1.12.2 原版 `TileEntityLaunchController.getElectricInputDirection()`（`original_TileEntityLaunchController.java` 行 405-407）回傳 `this.byIndex().func_176746_e()`，而 `byIndex()`（行 399-402）就是方塊的 `FACING`；依照題目提供的 API 對照，`func_176746_e()` 即 `EnumFacing.rotateY()`，1.12.2 的 `rotateY()` 等價於 1.20.1 的 `Direction.getClockWise()`。因此原版輸入面是 `FACING.rotateY()`（順時針方向），也就是「機器輸入」貼圖那一面。

但 port 版在 constructor（`LaunchControllerBlockEntity.java` 原行 64）和 `getCapability()`（原行 244）都用了 `FACING.getCounterClockWise()`，等於把輸入面放到逆時針那一面，所以接在正確輸入面上的電纜不會充電。

## 修改內容（最小變更）
只改兩處，把 `getCounterClockWise()` 換成 `getClockWise()`，其餘不動：
1. constructor 的 `EnergySideConfig`：`state.getValue(LaunchControllerBlock.FACING).getCounterClockWise()` → `...getClockWise()`。
2. `getCapability()` 中判斷 ENERGY 輸入面的條件：`FACING.getCounterClockWise()` → `FACING.getClockWise()`。

## 為什麼正確
`FACING.getClockWise()` 精確對應原版 `byIndex().func_176746_e()`（行 405-407 搭配題目給的 rotateY 對照），因此輸入面位置與 1.12.2 行為完全一致；constructor 的 side config 與 `getCapability()` 的查詢是同一條件，必須一起改才不會互相抵觸。對照 `example/Phase4EnergyStorageBlockEntity.java`，其它已移植方塊也是在 constructor 的 side config 定義輸入面，本修改未改變該機制，只修正方向計算。

## 不確定之處
- 未看到 `GCEnergyBlockEntity`／`EnergySideConfig` 的實作，假設 constructor 传入的 side config 與 `getCapability()` 中的手動判斷採一致語意（兩處原本就都用同一條件，故同步修改是安全的）。
- 未驗證 `LaunchControllerBlock.FACING` 的语义是否與原版 `BlockMachineMars.FACING`（行 401）一致，但 bug 回報與原版行號都指向輸入面方向，而非 facing 屬性本身。