# 機器側面連接修正

## 原因與依據

原版八台機器的電力輸入一律為 `byIndex()` 的 `rotateY`（順時針，移植版為 `getClockWise()`），氧氣的輸入／輸出則為電力側的反向（`getOpposite()`）。移植版有以下不符：

| 機器 | 原版（電力側） | 移植版（修正前） |
|---|---|---|
| 貨物裝載機 | `TileEntityCargoLoader.java:232-233`：`rotateY` | `CargoMachineBlockEntity.electricSide()` 使用 `getCounterClockWise()` |
| 貨物卸載機 | `TileEntityCargoUnloader.java:189-190`：`rotateY` | 同上，同一個方法 |
| 集氧機 | `TileEntityOxygenCollector.java:143-144`：`rotateY`；輸出為反向（`:168-169`） | `energyInputSide()` 的 `default` 使用 `getCounterClockWise()` |
| 氧氣分配器 | `TileEntityOxygenDistributor.java:301-302`：`rotateY`；輸入為反向（`:316-317`） | 同上（`default`） |
| 氧氣密封機 | `TileEntityOxygenSealer.java:248-249`：`rotateY`；輸入為反向（`:263-264`） | 同上（`default`） |
| 氧氣壓縮機 | `TileEntityOxygenCompressor.java:109-119,125`：`FACING.rotateY()`；輸入為反向（`:139-140`） | `energyInputSide()` 回傳 `facing`（未旋轉） |
| 氧氣減壓機 | `TileEntityOxygenDecompressor.java:109-111,116`：`FACING.rotateY()`；輸出為反向（`:134-135`） | 同上（回傳 `facing`） |
| 雷射砲 | `TileEntityLaserTurret.java:554-566`：預設面 LEFT（`:677`）→ `rotateY`；RIGHT → `rotateYCCW` | `inputDirection()` 中 `case 1`（RIGHT）用 `getClockWise()`，`default`（LEFT）用 `getCounterClockWise()`，左右對調 |

另外，`OxygenMachineBlockEntity` 的側面能力是以 `LazyOptional.of(...)` 建立，供應商第一次被解析後會快取結果。機器轉向後，舊的 `sidedEnergy`／`sidedFluid` 仍保留原本的側面，與原版「轉向後已查詢過的側面能力仍要正確」的要求不符。`CargoMachineBlockEntity` 已在 `setBlockState` 中處理此情形，氧氣機器沒有。

## 修改內容

1. **`port/CargoMachineBlockEntity.java`**：`electricSide()` 改為 `getClockWise()`，並加上原版行號註解。
2. **`port/OxygenMachineBlockEntity.java`**：
   - `energyInputSide()` 對所有機器統一回傳 `facing.getClockWise()`，移除依 `kind` 分支的 `switch`。`canFill`／`canDrain`、`oxygenSide()`（電力側的反向）維持原樣，已與原版的輸入／輸出方向一致。
   - 新增 `setBlockState` 覆寫：朝向改變時，作廢並重建 `unsidedEnergy`、`unsidedFluid`、`itemCapability`、`sidedEnergy`、`sidedFluid`，然後呼叫 `createCapabilities()`。寫法與 `CargoMachineBlockEntity` 相同。
3. **`port/LaserTurretBlockEntity.java`**：`inputDirection()` 修正為 `case 1`（RIGHT）→ `getCounterClockWise()`，`default`（LEFT，預設面）→ `getClockWise()`。

未修改 `GCEnergyBlockEntity.java` 與 `Phase4EnergyStorageBlockEntity.java`，也未修改任何其他檔案。

## 不確定之處

- **`Face` 的順序**：資料夾內沒有 `IMachineSides.java`，無法直接確認 `Face` 的列舉順序。我依照移植版註解「face ordinals LEFT..BOTTOM」推定為 LEFT=0、RIGHT=1、REAR=2、TOP=3、BOTTOM=4。若實際順序不同，雷射砲的 `case` 需要再對應。
- **`load` 與 `setInputFace` 的範圍檢查不一致**：`setInputFace` 檢查 `< 5`，`load` 檢查 `< 7`。我沒有改動這部分（屬於既有行為），因為原版 Face 的數量無法從資料夾確認。
- **未編譯、未執行測試**：依題目要求，沒有執行 gradle、編譯或測試。以上修改均為逐行閱讀後的推論。
- **原版摘錄的完整性**：`TileEntityOxygenDistributor.java`、`TileEntityOxygenSealer.java`、`TileEntityLaserTurret.java` 只提供部分行號，我依可見的行號引用；未見的部分未列入依據。
