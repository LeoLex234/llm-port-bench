# 修正說明

## 原因與原版依據

- 貨物裝載機與卸載機都直接以方塊的 `FACING` 作為正面，再以 `rotateY`（移植版 `Direction.getClockWise()`）取得電力輸入側：`TileEntityCargoLoader.java` 226–233、`TileEntityCargoUnloader.java` 183–190。移植版原先用了 `getCounterClockWise()`，左右相反。
- 五種氧氣機器的電力輸入側皆為方塊 `FACING` 的順時針側：
  - 集氧機：`TileEntityOxygenCollector.java` 137–144。
  - 壓縮機：`TileEntityOxygenCompressor.java` 118–125。
  - 解壓縮機：`TileEntityOxygenDecompressor.java` 109–116。
  - 分配器：`TileEntityOxygenDistributor.java` 295–302。
  - 密封機：`TileEntityOxygenSealer.java` 242–249。
- 氧氣側是上述電力輸入側的相反面：集氧機輸出見 `TileEntityOxygenCollector.java` 163–169；壓縮機輸入見 `TileEntityOxygenCompressor.java` 139–145；解壓縮機輸出見 `TileEntityOxygenDecompressor.java` 124–135；分配器與密封機輸入分別見 `TileEntityOxygenDistributor.java` 316–322、`TileEntityOxygenSealer.java` 263–269。
- 雷射砲的預設 `LEFT` 是 `FACING.rotateY`，`RIGHT` 是 `FACING.rotateYCCW`；其餘依序為後、上、下：`TileEntityLaserTurret.java` 553–565。可設定側只有電力輸入且預設面為 `LEFT`：同檔 671–677。移植版原先交換了左右兩面的換算。

## 修改內容

- `port/CargoMachineBlockEntity.java`
  - 將貨物裝載／卸載機的電力輸入面改為 `FACING.getClockWise()`。
  - 保留既有的旋轉時能力失效與重建行為。
- `port/OxygenMachineBlockEntity.java`
  - 將所有氧氣機器的電力輸入面統一改為 `FACING.getClockWise()`；既有的 `oxygenSide()` 取相反面，因此得到原版的逆時針氧氣側。
  - 方塊朝向變更時，使已建立的電力、流體與物品能力失效並重建，避免先前查詢過的側面能力在旋轉後仍維持舊方向。
  - 保留各機器既有的氧氣角色：壓縮機／分配器／密封機只從氧氣側輸入，集氧機／解壓縮機只從氧氣側輸出。
- `port/LaserTurretBlockEntity.java`
  - 修正 `LEFT` 為順時針、`RIGHT` 為逆時針。
  - 方塊旋轉或設定的輸入面變更時，重建電力能力，使既有側面查詢失效並依新方向重新取得。

## 檢查

- 逐一靜態對照八個原版摘錄的電力、氧氣及可設定側面。
- 複核三個修改檔案的方向換算、能力失效／重建路徑及 Java 區塊結構。
- 依任務限制，未執行 Gradle、編譯、GameTest 或遊戲。

## 不確定之處

- 無已知未完成項目；執行期行為尚未經編譯或 GameTest 驗證，因本題明確禁止執行這些檢查。
