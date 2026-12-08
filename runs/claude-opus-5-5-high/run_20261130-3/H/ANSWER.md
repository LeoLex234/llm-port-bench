# 機器側面連接修正

## 原因與依據

移植版方塊（`CargoMachineBlock`、`OxygenMachineBlock`、`LaserTurretBlock`）的 `FACING` 都是 `getHorizontalDirection().getOpposite()`，對應原版方塊的 `FACING`。
原版 tile 的 `byIndex()`（`func_82600_a` 的命名殘留）大多直接回傳 `FACING`，只有壓縮機／解壓機回傳 `FACING.rotateY()`。
`func_176746_e` = `rotateY` = `getClockWise()`，`func_176735_f` = `rotateYCCW` = `getCounterClockWise()`，`func_176734_d` = `getOpposite()`。

| 機器 | 原版依據（檔名:行號） | 原版電力側 | 原版氧氣側 | 移植版修正前 |
|---|---|---|---|---|
| 貨物裝載機 | `TileEntityCargoLoader.java` 226-228, 232-234 | `FACING.rotateY()` → CW | — | CCW ✗ |
| 貨物卸載機 | `TileEntityCargoUnloader.java` 183-185, 189-191 | `FACING.rotateY()` → CW | — | CCW ✗ |
| 集氧機 | `TileEntityOxygenCollector.java` 137-139, 143-145, 168-170 | CW | 輸出 = 電力側反向 → CCW | 電 CCW／氧 CW ✗ |
| 氧氣分配器 | `TileEntityOxygenDistributor.java` 295-297, 301-303, 316-318 | CW | 輸入 = 電力側反向 → CCW | 電 CCW／氧 CW ✗ |
| 氧氣密封機 | `TileEntityOxygenSealer.java` 242-244, 248-250, 263-265 | CW | 輸入 = 電力側反向 → CCW | 電 CCW／氧 CW ✗ |
| 氧氣壓縮機 | `TileEntityOxygenCompressor.java` 118-120, 124-125, 139-141 | `byIndex()` = `FACING.rotateY()` → CW | 輸入 = 反向 → CCW | 電 `FACING`／氧 `FACING.opposite` ✗ |
| 氧氣解壓機 | `TileEntityOxygenDecompressor.java` 109-111, 115-116, 134-136 | `byIndex()` = `FACING.rotateY()` → CW | 輸出 = 反向 → CCW | 電 `FACING`／氧 `FACING.opposite` ✗ |
| 雷射砲 | `TileEntityLaserTurret.java` 547-549, 553-566, 671-678 | 依 `ELECTRIC_IN` 設定：RIGHT → `rotateYCCW`，REAR → 反向，TOP → UP，BOTTOM → DOWN，LEFT／default → `rotateY`；預設 Face 為 LEFT | — | LEFT 與 RIGHT 對調 ✗ |

八台機器在原版的電力輸入都是 `FACING` 順時針那一側（雷射砲預設 LEFT 時也一樣），氧氣側則是電力側的反向。
壓縮機和解壓機的寫法看起來不同（電力側是 `byIndex()`），但它們的 `byIndex()` 已經是 `FACING.rotateY()`，所以結果一樣。

雷射砲 Face 編號沿用移植版存檔（`macsides` 裡的 `cf`）：0 LEFT、1 RIGHT、2 REAR、3 TOP、4 BOTTOM。超出範圍的值（例如舊存檔讀到的 5／6）走 default，也就是 LEFT，與原版 `default` 分支相同。

## 修改內容

### `CargoMachineBlockEntity.java`
- `electricSide()` 改為 `FACING.getClockWise()`。
- 物品自動化仍然排除電力側。轉向時重建並 invalidate 能力（`setBlockState`）的既有寫法保留。

### `OxygenMachineBlockEntity.java`
- `energyInputSide()` 所有機種統一為 `FACING.getClockWise()`。`oxygenSide()` 仍是它的反向，所以集氧機／解壓機的輸出、壓縮機／分配器／密封機的輸入（以及 `exportOxygen` 的目標方塊）會一起修正。`canFill`／`canDrain` 對機種的分類本來就和原版一致，保留不動。
- 轉向後已查詢過的側面能力：
  - 修正前，sided energy 在 `LazyOptional` 第一次 resolve 時就把 INPUT／NONE 固定下來，機器轉向後仍沿用舊的判定。
  - 新增 `SidedEnergyHandler`（和既有的 `SidedOxygenHandler` 一樣），每次呼叫時依當下朝向在 INPUT／NONE 兩個 `EnergyCapabilityHelper.forConnection` 視圖之間切換。
  - 新增 `setBlockState` 覆寫：只有 `FACING` 改變時才 invalidate 並重建 sided energy／fluid 能力，讓纜線和管線重新查詢；`LIT` 改變不受影響。
  - 原本的 `createCapabilities()` 拆出 `createSidedCapabilities()` 供轉向時使用。

### `LaserTurretBlockEntity.java`
- `inputDirection()`：`case 1`（RIGHT）改為 `getCounterClockWise()`，default（LEFT）改為 `getClockWise()`。REAR／TOP／BOTTOM 本來就正確，保留不動。
- 已查詢過的能力：
  - 修正前，輸入側的能力直接用父類別快取的 `LazyOptional`，輸入側改變後不會 invalidate。
  - 現在輸入側改用自己的 `input` LazyOptional（同樣是 `forConnection(energy, INPUT)`）。在 `setInputFace`、`load`（包括 client 收到的同步封包）或 `setBlockState`（朝向改變）造成實際輸入方向改變時，invalidate 並重建它。
  - `invalidateCaps`／`reviveCaps` 也會一併處理 `input`。
- `side == null` 仍交給父類別的 unsided 能力。

## 不確定之處
- 我無法執行或編譯，也沒有測試檔可以對照。`EnergyCapabilityHelper.forConnection` 的回傳型別是依 `GCEnergyBlockEntity` 的用法推斷為 `IEnergyStorage`（或其子型別）。
- 我假設原版七台機器方塊放置時 `FACING` 的語意（玩家朝向的反向）和移植版的 `getStateForPlacement` 相同。題目沒有提供原版方塊類別，所以只能依題目提示，把 `FACING` 直接和移植版對讀。
- 原版的 `TileEntityCargoLoader`／`Unloader` 片段沒有包含物品側面邏輯，所以「除電力側外都可自動化存取」照移植版保留，沒有更動。
