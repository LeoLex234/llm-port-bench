# 完成摘要

## 修改的檔案

- `port/CargoMachineBlockEntity.java`
- `port/OxygenMachineBlockEntity.java`
- `port/LaserTurretBlockEntity.java`
- `ANSWER.md`

## 原因與依據

### 貨物裝載／卸載機

`TileEntityCargoLoader.java` 原始行號 `232-234` 與 `TileEntityCargoUnloader.java` 原始行號 `189-191` 都以 `byIndex().func_176746_e()`（`rotateY`）作為電力輸入側。移植版 `electricSide()` 原本使用逆時針旋轉，已改為 `getClockWise()`，因此電力能力與輸入貼圖側一致。

### 氧氣機器

依原版：

- `TileEntityOxygenCollector.java` 原始行號 `143-145`、`168-170`：電力輸入為朝向的順時針側，氧氣由其相反側輸出。
- `TileEntityOxygenCompressor.java` 原始行號 `124-126`、`139-145`：電力輸入為朝向側，氧氣由相反側輸入。
- `TileEntityOxygenDecompressor.java` 原始行號 `115-117`、`124-135`：電力輸入為朝向側，氧氣由相反側輸出。
- `TileEntityOxygenDistributor.java` 原始行號 `301-303`、`316-323`：電力輸入為朝向的順時針側，氧氣由相反側輸入。
- `TileEntityOxygenSealer.java` 原始行號 `248-250`、`263-269`：電力輸入為朝向的順時針側，氧氣由相反側輸入。

現有 `energyInputSide()` 與 `oxygenSide()` 的方向關係已符合上述原版行為；另在方塊朝向變更時使已建立的電力、流體與物品側向能力失效並重建，避免能力首次查詢後仍沿用旋轉前的側面設定。

### 雷射砲

`TileEntityLaserTurret.java` 原始行號 `553-565`：`RIGHT` 使用 `func_176735_f()`（`rotateYCCW`），`LEFT` 使用 `func_176746_e()`（`rotateY`）；原始行號 `676-678` 也確認預設面是 `LEFT`。移植版已交換左右映射：`inputFace == 1` 使用 `getCounterClockWise()`，預設面使用 `getClockWise()`。方塊旋轉時也會失效並重建已查詢的能力。

## 已做的檢查

- 以 UTF-8 局部讀取 `TASK.md`，確認本題限制與指定檔案。
- 局部檢視三個目標 Java 檔及 `original/` 對應原始行號摘錄。
- 檢查修改後的側面方向、旋轉失效／重建程式碼與行號。
- 執行 `git diff --check`；未發現空白格式錯誤。

## 尚未做或不確定之處

- 依題目要求，未執行 Gradle、編譯、GameTest、回歸測試或啟動遊戲，因此尚未取得執行期驗證結果。
- 未修改 `GCEnergyBlockEntity.java`、`Phase4EnergyStorageBlockEntity.java` 或方塊類別；它們僅作為側向能力與朝向的對照。
