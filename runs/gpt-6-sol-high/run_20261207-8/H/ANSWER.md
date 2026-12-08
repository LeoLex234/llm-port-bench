# 機器側面連接修正

## 原因與依據

- 貨物裝載機、卸載機以方塊的 `FACING` 為基準，電力輸入是 `rotateY`（順時針）側；原版依據為 `TileEntityCargoLoader.java` 第 225–233 行、`TileEntityCargoUnloader.java` 第 182–190 行。移植版原先使用逆時針側。
- 集氧機、分配器、密封機的電力輸入也是 `FACING.rotateY()`；原版依據為 `TileEntityOxygenCollector.java` 第 136–144 行、`TileEntityOxygenDistributor.java` 第 295–302 行、`TileEntityOxygenSealer.java` 第 242–249 行。壓縮機、解壓機的 `byIndex()` 已先將方塊 `FACING` 順時針旋轉，電力輸入直接取 `byIndex()`；依據為 `TileEntityOxygenCompressor.java` 第 118–125 行、`TileEntityOxygenDecompressor.java` 第 109–116 行。因此五種氧氣機對方塊 `FACING` 的電力輸入側相同，都是順時針側。
- 氧氣側在電力側的反面：集氧機輸出依據為 `TileEntityOxygenCollector.java` 第 162–169 行；壓縮機輸入依據為 `TileEntityOxygenCompressor.java` 第 138–145 行；解壓機輸出依據為 `TileEntityOxygenDecompressor.java` 第 124–135 行；分配器與密封機輸入依據分別為 `TileEntityOxygenDistributor.java` 第 315–322 行、`TileEntityOxygenSealer.java` 第 262–269 行。
- 雷射砲的 `Face.LEFT` 是預設面，應對應 `FACING.rotateY()`；`Face.RIGHT` 應對應 `FACING.rotateYCCW()`。原版依據為 `TileEntityLaserTurret.java` 第 553–565 行及第 670–678 行。移植版原先將兩側對調。

## 修改內容

- `port/CargoMachineBlockEntity.java`：貨物裝載／卸載機的電力輸入改為 `FACING.getClockWise()`；保留轉向時失效化舊能力的既有處理。
- `port/OxygenMachineBlockEntity.java`：五種氧氣機的電力輸入統一使用 `FACING.getClockWise()`，由既有的反向計算得到正確氧氣側。側向電力能力改為每次操作時依目前朝向選擇輸入或不連接的能力，避免已查詢過的能力在轉向後仍接受錯誤側的電力；氧氣處理器原本即依目前朝向判斷。
- `port/LaserTurretBlockEntity.java`：修正 LEFT／RIGHT 對應方向；側向電力能力在操作時依目前朝向及側面設定判斷，避免已取得的能力在設定或轉向後仍從舊側收電。

## 檢查與不確定之處

已人工對照題目提供的原版行號與修改後的側面計算。依題目限制，未執行 Gradle、編譯或 GameTest；實際整合結果尚未驗證。未修改測試或測試斷言。
