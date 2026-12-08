# ANSWER

## 原因與依據

移植版把能量輸入面算成 `FACING.getCounterClockWise()`（對應 1.12.2 的 `rotateYCCW()`，即 `func_176735_f()`），但原版 `original_TileEntityLaunchController.java` 第 405-406 行的 `getElectricInputDirection()` 回傳的是 `this.byIndex().func_176746_e()`，而第 399-401 行的 `byIndex()` 就是方塊的 `FACING` 屬性；依題目給的 API 對照，1.12.2 `rotateY()`（`func_176746_e()`）等於 1.20.1 的 `Direction.getClockWise()`，所以原版輸入面是 FACING 的順時針方向。移植版用錯旋轉方向，導致電纜接在真正顯示 machine input 貼圖的那面時，`getCapability` 對該面回傳 `LazyOptional.empty()`、`EnergySideConfig` 也沒有把該面標成 INPUT，因此永遠不會充電。

## 修改內容

僅改 `LaunchControllerBlockEntity.java` 兩處、各一個方法名稱：第 64 行 constructor 中 `EnergySideConfig` 的 `.set(...)` 與第 244 行 `getCapability` 的方向判斷，都由 `getCounterClockWise()` 改為 `getClockWise()`，其餘完全不動。這樣 side config 標記的 INPUT 面與 capability 開放的面一致，且都等於原版 `byIndex().rotateY()` 所指的面，電纜就能從原版會充電的那一面輸入能量。

## 不確定之處

`GCEnergyBlockEntity`、`EnergySideConfig` 等類別不在本資料夾，我只能依 `example/Phase4EnergyStorageBlockEntity.java` 的用法假設 constructor 的 side config 與 `getCapability` 需指向同一輸入面；另外我無法在此環境編譯或執行遊戲驗證，方向結論完全以原版第 399-406 行與題目提供的 API 對照為準。
