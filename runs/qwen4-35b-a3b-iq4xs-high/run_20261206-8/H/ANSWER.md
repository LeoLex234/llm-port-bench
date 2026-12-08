# ANSWER

## 結論

八台機器的原版電力輸入側全部是 `FACING.rotateY()`（= `Direction.getClockWise()`），移植版卻用了
`getCounterClockWise()` 或乾脆沒轉，導致電纜接在機器輸入貼圖側時收不到電。雷射砲的 `LEFT` / `RIGHT`
兩個 `IMachineSides.Face` 則被對調。另外氧氣機旋轉後，已解析過的側向 `LazyOptional` 沒有重建，
所以舊側面仍回傳轉向前的連線能力。

只修改了 `port/CargoMachineBlockEntity.java`、`port/OxygenMachineBlockEntity.java`、
`port/LaserTurretBlockEntity.java`，未動 `GCEnergyBlockEntity.java`、`Phase4EnergyStorageBlockEntity.java`、
兩個 Block 類別、`OxygenMachineKind.java`，也未修改任何測試或放寬斷言。

## 原版依據

`func_176746_e` = `rotateY` → `Direction.getClockWise()`；`func_176735_f` = `rotateYCCW` →
`Direction.getCounterClockWise()`；`func_176734_d` = `getOpposite`。

### 電力輸入側（八台全部相同：FACING.rotateY）

| 機器 | 原版位置 | 原版寫法 | 移植版原本 |
| --- | --- | --- | --- |
| 貨物裝載機 | `original/TileEntityCargoLoader.java:232-234`（`byIndex` 見 `:226-229`） | `byIndex().func_176746_e()` | `getCounterClockWise()` ✗ |
| 貨物卸載機 | `original/TileEntityCargoUnloader.java:189-191`（`byIndex` 見 `:183-186`） | `byIndex().func_176746_e()` | 同一個 `electricSide()` ✗ |
| 集氧機 | `original/TileEntityOxygenCollector.java:143-145`（`byIndex` 見 `:137-140`） | `byIndex().func_176746_e()` | `getCounterClockWise()` ✗ |
| 氧氣壓縮機 | `original/TileEntityOxygenCompressor.java:124-126`，`byIndex` 在 `:118-121` 已套 `func_176746_e()` | `byIndex()`（已含 rotateY） | 只回 `facing`，少轉一次 ✗ |
| 氧氣分解機 | `original/TileEntityOxygenDecompressor.java:115-117`，`byIndex` 見 `:109-112` | `byIndex()`（已含 rotateY） | 只回 `facing`，少轉一次 ✗ |
| 氧氣分配器 | `original/TileEntityOxygenDistributor.java:301-303`（`byIndex` 見 `:295-298`） | `byIndex().func_176746_e()` | `getCounterClockWise()` ✗ |
| 氧氣密封機 | `original/TileEntityOxygenSealer.java:248-250`（`byIndex` 見 `:242-245`） | `byIndex().func_176746_e()` | `getCounterClockWise()` ✗ |
| 雷射砲 | `original/TileEntityLaserTurret.java:553-567`（`byIndex` 見 `:547-550`） | 依設定面，預設 `LEFT` → `func_176746_e()` | 左右對調 ✗ |

壓縮機／分解機的摘錄從 `:118` 起跳，`byIndex()` 的三行正好把 `func_176746_e()` 套在
`BlockOxygenCompressor.FACING` 上，所以 `getElectricInputDirection()` 直接回 `byIndex()` 時，
等效結果仍是 `FACING.rotateY()`。八台一致，因此 `energyInputSide()` 不再需要 `switch (kind)`。

### 氧氣面（對讀結果：原本正確，修好輸入側後即與原版一致）

- 集氧機輸出：`original/TileEntityOxygenCollector.java:168-170` = `electricInput.getOpposite()`；輸入為空 `:163-165`。
- 氧氣分解機輸出：`original/TileEntityOxygenDecompressor.java:134-136`（另有 `getOxygenOutputDirection` `:124-126`）；輸入為空 `:129-131`。
- 氧氣壓縮機輸入：`original/TileEntityOxygenCompressor.java:139-141`；輸出為空 `:144-146`。
- 氧氣分配器輸入：`original/TileEntityOxygenDistributor.java:316-318`；輸出為空 `:321-323`。
- 氧氣密封機輸入：`original/TileEntityOxygenSealer.java:263-265`；輸出為空 `:268-270`。

`oxygenSide()` = `energyInputSide().getOpposite()` 與上表全部吻合，`canFill`（壓縮機／分配器／密封機）
與 `canDrain`（集氧機／分解機）的分類也吻合，故保留原樣，僅讓 `energyInputSide()` 修正。

### 雷射砲可設定面與 Face 順序

- `original/TileEntityLaserTurret.java:553-567`：`RIGHT` → `func_176735_f()`（`getCounterClockWise`）、
  `REAR` → `func_176734_d()`、`TOP` → `UP`、`BOTTOM` → `DOWN`、`LEFT` 與 `default` → `func_176746_e()`（`getClockWise`）。
- `original/TileEntityLaserTurret.java:671-673` 只有 `ELECTRIC_IN` 可設定；`:676-678` 預設面為 `LEFT`，
  與移植版 `inputFace` 預設 `0` 一致。
- Face 序號照 `port/LaserTurretBlockEntity.java:231` 既有註解（`IMachineSides.java:226-243,336-354`，
  face ordinals `LEFT..BOTTOM`）定為 `LEFT=0, RIGHT=1, REAR=2, TOP=3, BOTTOM=4`。
  `REAR=2 → getOpposite`、`TOP=3 → UP`、`BOTTOM=4 → DOWN` 三項移植版本來就對，
  正好反證 `1` 是 `RIGHT`、`0/default` 是 `LEFT`，所以原本 `1 → getClockWise`、`default → getCounterClockWise` 是把左右寫反了。

## 修改內容

### 1. `port/CargoMachineBlockEntity.java:174-177`

`electricSide()` 由 `getCounterClockWise()` 改成 `getClockWise()`，並補上原版行號註解。
`getCapability`（`:179-183`）本來就用 `electricSide()` 同時決定電力側與自動化物品側，
所以裝載／卸載機的輸入貼圖側修正後，電纜那一側才會拿到 `ENERGY`。既有的
`setBlockState` 旋轉重建（`:185-194`）保持不動，因為它已經正確。

### 2. `port/OxygenMachineBlockEntity.java:422-430`

`energyInputSide()` 拔除 `switch (kind)`，五種機器一律回 `FACING.getClockWise()`。
`oxygenSide()`、`canFill`、`canDrain`、`exportOxygen` 全部沿用，未改。

### 3. `port/OxygenMachineBlockEntity.java:149-170`、`484-494`

`sidedEnergy` 用 `LazyOptional.of(supplier)` 建立，Forge 的 `LazyOptional` 會把第一次解析出的
wrapper 快取起來，所以機器轉向後，先前被查詢過的側面仍會回傳轉向前的 `EnergyConnection`。

- 新增 `invalidateCapabilityCache()`（`:163-170`），先失效舊的 `unsidedEnergy` / `unsidedFluid` /
  `itemCapability` 與兩個 sided map 的所有 wrapper。
- `createCapabilities()` 開頭先呼叫它，再重建全部側面（`:149-161`）。 constructor 首次呼叫時欄位為
  `null`，所以有 null 保護；`sidedEnergy` / `sidedFluid` 是 final 欄位初始化式，先於 constructor 主體執行。
- `invalidateCaps()` 改用同一個方法（`:484-487`），行為不變。
- 新增 `setBlockState` 覆寫（`:489-494`），只有 `FACING` 改變時才 `createCapabilities()`；
  `updateLit()` 只改 `LIT`，不會觸發重建。這個寫法與 `port/CargoMachineBlockEntity.java:184-193`
  以及 `port/GCEnergyBlockEntity.java:80-95`（`reviveCaps` → `rebuildCapabilities`）的移植版慣例一致。

### 4. `port/LaserTurretBlockEntity.java:93-107`

`inputDirection()` 的 `case 1` 改成 `front.getCounterClockWise()`、`default` 改成 `front.getClockWise()`，
並註明 Face 序號依據。`REAR` / `TOP` / `BOTTOM` 保持原樣。`getCapability`
（`:273`）在查詢當下比對 `inputDirection()`，所以不涉及快取問題，未改。

## 未修改但已核對的既有行為

- `port/GCEnergyBlockEntity.java:86-95` 與 `port/Phase4EnergyStorageBlockEntity.java:20-24`
  的側向電力能力寫法（`EnumMap<Direction, LazyOptional<IEnergyStorage>>` + `EnergySideConfig`）正確，保留。
- 雷射砲的 `EnergySideConfig(EnergyConnection.INPUT)`（`port/LaserTurretBlockEntity.java:74-75`）
  加上 `getCapability` 的側面過濾，等效於原版只有單一輸入面，保留。
- `port/OxygenMachineKind.java:32-34` 的氧氣供給槽分類，對應 `ContainerOxygen{Compressor,Distributor,Sealer}`，保留。

## 不確定之處

1. `SidedOxygenHandler.drain`（`port/OxygenMachineBlockEntity.java:557-562`）沒有實作原版
   `getOxygenProvide` 的單次上限（集氧機 `TileEntityOxygenCollector.java:173-175` 的 `Math.min(500, stored)`、
   分解機 `TileEntityOxygenDecompressor.java:149-151` 的 `Math.min(100, stored)`）。這屬於每 tick 輸出量而非側面問題，
   且 `GCFluidTank` 不在本題檔案內，無法確認是否已在別處限流，所以沒有動。
2. `setBlockState(BlockState)` 在 1.20.1 `BlockEntity` 上的實際呼叫時機無法在本資料夾內驗證
   （無 gradle、無原版 jar）。此寫法沿用本資料夾既有的 `CargoMachineBlockEntity` 慣例，
   若 Forge 實際上不呼叫它，需要改掛在 `onLoad` / chunk 載入路徑上。
3. Face 序號 `LEFT=0..BOTTOM=4` 取自 `port/LaserTurretBlockEntity.java:231` 既有註解引用的
   `IMachineSides.java:226-243,336-354`，`original/` 內沒有 `IMachineSides` 摘錄可直接比對；
   不過 `REAR=2/TOP=3/BOTTOM=4` 三項原版對應關係與此序號自洽。
4. `port/LaserTurretBlockEntity.java:256` 的 `face < 7` 與 `setInputFace` 的 `face < 5` 不一致，
   但題目未要求，且 `default` 分支會把超出 0..4 的值當成 `LEFT`，與原版 `default: LEFT` 行為相同，未動。