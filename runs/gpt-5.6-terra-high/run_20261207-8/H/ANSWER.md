# 修正結果

## 原因與依據

- 貨物裝載／卸載機的原版 `byIndex()` 直接取方塊 `FACING`，而電力輸入是
  `byIndex().func_176746_e()`（`rotateY`，即順時針）：
  `TileEntityCargoLoader.java:225-233`、`TileEntityCargoUnloader.java:182-190`。
- 集氧機、氧氣分配器與氧氣密封機的電力輸入同樣是
  `byIndex().func_176746_e()`：`TileEntityOxygenCollector.java:136-145`、
  `TileEntityOxygenDistributor.java:295-303`、`TileEntityOxygenSealer.java:242-250`。
  壓縮機與減壓機的 `byIndex()` 已先對方塊 `FACING` 呼叫
  `func_176746_e()`，其電力輸入為該值：
  `TileEntityOxygenCompressor.java:118-126`、
  `TileEntityOxygenDecompressor.java:109-117`。因此五種氧氣機的實際電力輸入
  都是現代 `FACING.getClockWise()`。
- 原版氧氣面均為電力輸入的相反面：集氧／減壓輸出見
  `TileEntityOxygenCollector.java:163-169`、
  `TileEntityOxygenDecompressor.java:124-135`；壓縮／分配／密封輸入見
  `TileEntityOxygenCompressor.java:139-145`、
  `TileEntityOxygenDistributor.java:316-322`、
  `TileEntityOxygenSealer.java:263-269`。
- 雷射砲原版 `LEFT`（預設）是 `rotateY`（順時針），`RIGHT` 是
  `rotateYCCW`（逆時針），其預設面為 `LEFT`：
  `TileEntityLaserTurret.java:553-565`、`671-677`。

## 修改內容

- `port/CargoMachineBlockEntity.java`：將電力輸入面改為 `FACING.getClockWise()`。
- `port/OxygenMachineBlockEntity.java`：統一五種機器的電力輸入面為
  `FACING.getClockWise()`；既有的氧氣面仍以電力面相反面導出。重建側向能力前會使
  舊能力失效，且方塊朝向改變時重建能力，讓已查詢的舊側向能力不再保有舊方向。
- `port/LaserTurretBlockEntity.java`：修正 `LEFT`／`RIGHT` 的順、逆時針對應；朝向改變時
  使既有能力失效並重建，避免舊輸入側能力持續有效。

## 檢查與不確定事項

- 依題目限制，未執行 Gradle、編譯、GameTest 或任何其他測試。
- 僅做原版摘錄與修改後程式的靜態對照；尚未以實際遊戲能力查詢驗證。
