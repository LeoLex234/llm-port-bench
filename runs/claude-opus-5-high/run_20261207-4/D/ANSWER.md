# Launch Controller 不從「machine input」側充電

## 原因與依據

原版 `original_TileEntityLaunchController.java:404-407` 覆寫了 `getElectricInputDirection()`：

```
原始行號 404 |    @Override
原始行號 405 |    public EnumFacing getElectricInputDirection() {
原始行號 406 |       return this.byIndex().func_176746_e();
原始行號 407 |    }
```

依題目給的 API 對照，`func_176746_e()` 是 `EnumFacing.rotateY()`，而 1.12.2 的 `rotateY()` 等於 1.20.1 的
`Direction.getClockWise()`。`byIndex()`（`原始行號 398-402`）取的是方塊的 `BlockMachineMars.FACING`，
所以原版的能量輸入面 = **FACING 順時針轉 90°**，也就是貼有 machine input 貼圖的那一面。

1.20.1 移植版把旋轉方向寫反了：建構子的 `EnergySideConfig`（`LaunchControllerBlockEntity.java:64`）
與 `getCapability(...)`（同檔 `:244`）都用 `getCounterClockWise()`，等於原版的 `func_176735_f()` / `rotateYCCW()`。
因此能量 capability 只在正確輸入面的**對面**（相對 FACING 逆時針 90°）暴露出來，電纜接在 machine input 面時
`getCapability(ENERGY, side)` 回傳 `LazyOptional.empty()`，而且側面設定也不是 `INPUT`，所以永遠不會充電。

## 修改內容

`LaunchControllerBlockEntity.java` 只改兩處旋轉方向，其餘完全不動：

- 第 64 行：`state.getValue(LaunchControllerBlock.FACING).getCounterClockWise()` → `...getClockWise()`
- 第 244 行：`getBlockState().getValue(LaunchControllerBlock.FACING).getCounterClockWise()` → `...getClockWise()`

兩處必須一起改，否則側面設定（`EnergySideConfig`）與 capability 暴露面會互相矛盾。
改後能量輸入面與原版 `func_176746_e()` 的結果一致，電纜接在 machine input 面即可充電。

## 不確定之處

- 我沒有 `LaunchControllerBlock` 的方塊貼圖／`EnergySideConfig` 與 `GCEnergyBlockEntity` 的原始碼可對照，
  因此是以原版 `getElectricInputDirection()` 的語意為唯一依據；假設 1.20.1 的 `LaunchControllerBlock.FACING`
  與 1.12.2 的 `BlockMachineMars.FACING` 指向同一個朝向慣例（移植版其他地方也這樣用）。
- 建構子的側面設定是在建立 block entity 時由當下的 `state` 算出的快照。若方塊在放置後能被旋轉
  （例如扳手），這份快照就不會跟著更新；這是移植版既有的設計，不在本題最小修改範圍內，故未處理。
- 依題目要求未修改原版檔案，也未執行編譯或測試。
