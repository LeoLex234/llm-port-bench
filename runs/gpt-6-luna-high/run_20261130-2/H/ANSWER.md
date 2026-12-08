# 修正說明

## 原因與依據

- 貨物裝載機與卸載機的原版都以 `FACING` 順時針側作為電力輸入：`TileEntityCargoLoader.java` 原始行號 226–233，`TileEntityCargoUnloader.java` 原始行號 183–190。移植版原本取逆時針側，因此改為 `getClockWise()`。
- 六種氧氣機器的原版電力輸入有效方向都是 `FACING` 順時針側。集氧機、分配器、密封機分別在 `TileEntityOxygenCollector.java` 原始行號 137–144、`TileEntityOxygenDistributor.java` 原始行號 295–302、`TileEntityOxygenSealer.java` 原始行號 242–249 明確旋轉一次；壓縮機與減壓機則由 `byIndex()` 先旋轉，再由輸入方向回傳該值（`TileEntityOxygenCompressor.java` 原始行號 118–125；`TileEntityOxygenDecompressor.java` 原始行號 109–116）。統一改成順時針側符合這兩種原版寫法。
- 氧氣方向仍依原版保持在電力輸入側的對側：集氧機輸出（`TileEntityOxygenCollector.java` 原始行號 163–174）；壓縮機輸入且不輸出（`TileEntityOxygenCompressor.java` 原始行號 139–145）；減壓機輸出且不輸入（`TileEntityOxygenDecompressor.java` 原始行號 124–150）；分配器輸入且不輸出（`TileEntityOxygenDistributor.java` 原始行號 316–322）；密封機輸入且不輸出（`TileEntityOxygenSealer.java` 原始行號 263–269）。移植版原有的依機器種類限制填充與排出邏輯已保留。
- 雷射砲原版只把 `ELECTRIC_IN` 列為可設定側面，預設面為 `LEFT`（`TileEntityLaserTurret.java` 原始行號 671–677）；設定為 `RIGHT` 時取逆時針側，`LEFT` 時取順時針側（原始行號 553–565）。移植版左右映射相反，已調整。

## 修改內容

- `port/CargoMachineBlockEntity.java`：電力能力改為提供於朝向順時針側。
- `port/OxygenMachineBlockEntity.java`：六種機器的電力能力改為提供於朝向順時針側；朝向變更後失效並重建各側電力及流體能力，讓已查詢過的側面能力不再沿用舊朝向。
- `port/LaserTurretBlockEntity.java`：修正左右設定對應的輸入側。

## 檢查與不確定之處

- 已檢視上述原版方向方法、氧氣輸入／輸出設定、雷射砲可設定面，以及移植版能力快取的建立與失效位置。
- 未執行 Gradle、編譯或測試，依任務要求；因此尚未確認編譯結果及執行時能力查詢行為。
- 沒有其他已知不確定處。
