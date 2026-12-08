# ANSWER

## 結論

八台機器的原版側面規則比對後，發現三處移植錯誤，全部修正：

1. **貨物裝載／卸載機**：電力輸入側方向算反。
2. **氧氣系機器（集氧機、壓縮機、膨脹機、分配器、密封機）**：電力輸入側方向全部算錯（compressor/decompressor 少轉一次、其他機器轉錯方向）；且機器轉向後 `sidedEnergy` 內已快取的能量能力沒有重建。
3. **雷射砲**：`inputFace` 的 LEFT 與 RIGHT 方向對調。

氧氣面的相對規則（輸出／輸入 = 電力輸入面的對面）移植版本來就正確，修正輸入面後自動恢復正確。

## 原版依據（引用摘錄左欄行號）

### 電力輸入側 `getElectricInputDirection`

| 機器 | 原版行為 | 行號 |
|---|---|---|
| CargoLoader | `byIndex().func_176746_e()` = FACING.rotateY() = `getClockWise()` | TileEntityCargoLoader.java:232-234 |
| CargoUnloader | 同上 | TileEntityCargoUnloader.java:189-191 |
| OxygenCollector | `byIndex().func_176746_e()` = `getClockWise()` | TileEntityOxygenCollector.java:142-145 |
| OxygenCompressor | `getElectricInputDirection()` 回傳 `byIndex()`，而 `byIndex()` = `FACING.func_176746_e()` = `getClockWise()` | TileEntityOxygenCompressor.java:117-126（byIndex 於 118-120 行做 `FACING.func_176746_e()`，getElectricInputDirection 於 124-126 行直接回傳 `byIndex()`） |
| OxygenDecompressor | 與壓縮機相同 | TileEntityOxygenDecompressor.java:109-116 |
| OxygenDistributor | `byIndex().func_176746_e()` = `getClockWise()` | TileEntityOxygenDistributor.java:300-303 |
| OxygenSealer | `byIndex().func_176746_e()` = `getClockWise()` | TileEntityOxygenSealer.java:247-250 |
| LaserTurret | RIGHT → `func_176735_f()` = rotateYCCW = `getCounterClockWise()`；REAR → `func_176734_d()` = `getOpposite()`；TOP → UP；BOTTOM → DOWN；LEFT/default → `func_176746_e()` = rotateY = `getClockWise()` | TileEntityLaserTurret.java:552-567 |

依題目提供的對照：`func_176746_e` = rotateY → `Direction.getClockWise()`；`func_176735_f` = rotateYCCW → `Direction.getCounterClockWise()`；`func_176734_d` = `getOpposite`。`byIndex` 讀取的 `FACING` 即移植版方塊的 `CargoMachineBlock.FACING`／`OxygenMachineBlock.FACING`（水平面向，皆以 `Rotation.rotate` 旋轉，見 CargoMachineBlock.java、OxygenMachineBlock.java）。

### 氧氣側

| 機器 | 原版規則 | 行號 |
|---|---|---|
| Collector | 輸出 = `getElectricInputDirection().func_176734_d()`（對面），無輸入 | TileEntityOxygenCollector.java:162-170 |
| Compressor | 輸入 = 電 input 對面，無輸出 | TileEntityOxygenCompressor.java:138-146 |
| Decompressor | 輸出 = 電 input 對面，無輸入 | TileEntityOxygenDecompressor.java:128-136 |
| Distributor | 輸入 = 電 input 對面，無輸出 | TileEntityOxygenDistributor.java:315-323 |
| Sealer | 輸入 = 電 input 對面，無輸出 | TileEntityOxygenSealer.java:262-270 |

移植版 `oxygenSide() = energyInputSide().getOpposite()` 以及 `canFill`（COMPRESSOR/DISTRIBUTOR/SEALER）／`canDrain`（COLLECTOR/DECOMPRESSOR）的機器分組與原版一致，未改動。

### 雷射砲 Face 順序

- 原版 `listConfigurableSides()` 只有 `ELECTRIC_IN`（TileEntityLaserTurret.java:670-673）、`listDefaultFaces()` 為 `Face.LEFT`（:675-678）。移植版預設 `inputFace = 0`（LEFT）與原版預設面一致，Face 序號對應（0=LEFT、1=RIGHT、2=REAR、3=TOP、4=BOTTOM）维持原樣，僅方向計算錯誤。

## 修改內容

### `port/CargoMachineBlockEntity.java`
- `electricSide()`：`getCounterClockWise()` → `getClockWise()`（Loader:232-234、Unloader:189-191）。此方法同時控制能量能力與物品能力的側面閘，修正後電纜接在輸入貼圖側即可充電，物品側面行為随之跟原版一致。

### `port/OxygenMachineBlockEntity.java`
- `energyInputSide()`：刪除錯誤的 `switch`（compressor/decompressor 用 `facing`、其他用 `getCounterClockWise()`），一律改為 `FACING.getClockWise()`（五台機器原版皆等價於 rotateY，見上表）。氧氣面 `oxygenSide()` 因此自動變為 `getCounterClockWise()`，與原版「對面」規則一致。
- 新增 `setBlockState` 覆寫：偵測到 `FACING` 改變時呼叫新抽出的 `rebuildSidedEnergy()`，作廢並重建 `sidedEnergy` 六個方向的 `LazyOptional`。原本 INPUT 連線在建構時烘進各方向的快取能力，機器轉向後已查詢過的側面能力會指向舊方向；此修法與 `CargoMachineBlockEntity.setBlockState` 的既有模式一致。`createCapabilities()`（構造函數與 `reviveCaps` 使用）改為呼叫 `rebuildSidedEnergy()`，行為不變。

### `port/LaserTurretBlockEntity.java`
- `inputDirection()`：`case 1`（RIGHT）由 `getClockWise()` 改為 `getCounterClockWise()`（:555-556：RIGHT → `func_176735_f()`）；`default`（LEFT）由 `getCounterClockWise()` 改為 `getClockWise()`（:563-565：LEFT/default → `func_176746_e()`）。REAR/TOP/BOTTOM 分支本就正確，未動。

## 保留的既有（正確）行為

- 氧氣機 `canFill`/`canDrain` 的機器分組、`SidedOxygenHandler`（本來就即時計算側面）、`exportOxygen` 的查詢方向。
- 貨物機 `setBlockState` 失效重組、`Automation` 側面閘邏輯（僅方向來源修正）。
- 雷射砲 `getCapability` 只在 `inputDirection()` 側暴露能量、NBT 的 `macsides`（ts=5）存取、Face 序號對應。
- 氧氣機電池槽選擇、能量計算等與側面無關的邏輯。

## 不確定之處

- 題目未提供原版 `IMachineSides.Face` 列舉原始碼，Face 序號順序（0=LEFT、1=RIGHT、2=REAR、3=TOP、4=BOTTOM）是依移植版現有 `inputDirection()` 分支與存檔註解（IMachineSides.java:226-243,336-354「face ordinals LEFT..BOTTOM」）推定的；由於題目僅指出左右不符，此序號對應視為正確並保留。
- 原版 capability 的暴露方式（例如是否在所有面都查詢得到能量）在摘錄中未出現，故保留移植版 `GCEnergyBlockEntity`／現有 `getCapability` 的暴露模式，僅修正側面方向與轉向後的重建。
- 未執行編譯或測試（依題目限制）；`setBlockState` 重建模式沿用同專案 `CargoMachineBlockEntity` 的既有寫法。