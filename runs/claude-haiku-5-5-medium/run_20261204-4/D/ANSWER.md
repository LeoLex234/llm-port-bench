# ANSWER

## 原因與依據

Launch Controller 的電力輸入面由原版 `getElectricInputDirection()` 決定：`return this.byIndex().func_176746_e();`（`original_TileEntityLaunchController.java` 第 404–407 行）。`func_176746_e()` 即 `EnumFacing.rotateY()`，對應 1.20.1 的 `Direction.getClockWise()`（題目給的 API 對應）。`byIndex()`（第 399–402 行）回傳方塊的 `FACING`。因此原版的輸入面是 `FACING` 順時針轉 90 度的那一面。

移植版卻在兩處使用 `getCounterClockWise()`（逆時針）：
- 建構子中的 `EnergySideConfig` 設定（`LaunchControllerBlockEntity.java` 第 62–64 行），決定哪一面被標為 `INPUT`。
- `getCapability(ENERGY, side)`（第 243–245 行），決定哪一面向外暴露能量能力。

兩者都指向錯誤的那一面，所以接在「machine input」貼圖那一面的電纜拿不到能力，控制器就不會充電。

## 修改內容

將 `LaunchControllerBlockEntity.java` 中兩處 `getCounterClockWise()` 改為 `getClockWise()`：
- 第 64 行：`EnergySideConfig` 的 INPUT 面。
- 第 244 行：ENERGY 能力的面判斷。

其餘程式碼未改動。原版檔案未修改。

## 不確定之處

- 我只讀取了原版與移植版的程式碼，未編譯或執行（依題目限制）。
- 假設 1.20.1 `Direction.getClockWise()` 與 1.12.2 `rotateY()` 的方向定義一致，這正是題目提供的 API 對應。
- 建構子的 `EnergySideConfig` 與 `getCapability` 兩處我都改了，以保持一致；若只要求修正充電，只改 `getCapability` 也能生效，但 side config 會與實際輸入面不符。
