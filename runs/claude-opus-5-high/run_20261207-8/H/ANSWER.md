# 機器側面連接不符原版 — 修正報告

## 1. 原版八台機器的側面規則

先把 `original/` 八個 TileEntity 的 `byIndex()`（原 `getFront()`）與
`getElectricInputDirection()` 列出來。對照表：`func_176746_e` = `rotateY` =
`Direction.getClockWise()`、`func_176735_f` = `rotateYCCW` = `getCounterClockWise()`、
`func_176734_d` = `getOpposite`。

| 原版檔案（行號） | `byIndex()` | 電力輸入 | 氧氣輸入 | 氧氣輸出 |
| --- | --- | --- | --- | --- |
| `TileEntityCargoLoader.java:226-234` | `FACING` | `byIndex().rotateY()` | — | — |
| `TileEntityCargoUnloader.java:183-191` | `FACING` | `byIndex().rotateY()` | — | — |
| `TileEntityOxygenCollector.java:137-145,163-169` | `FACING` | `byIndex().rotateY()` | 無 | `{電力輸入.getOpposite()}` |
| `TileEntityOxygenDistributor.java:295-303,316-323` | `FACING` | `byIndex().rotateY()` | `{電力輸入.getOpposite()}` | 無 |
| `TileEntityOxygenSealer.java:242-250,262-270` | `FACING` | `byIndex().rotateY()` | `{電力輸入.getOpposite()}` | 無 |
| `TileEntityOxygenCompressor.java:118-126,139-146` | `FACING.rotateY()` | `byIndex()` | `{電力輸入.getOpposite()}` | 無 |
| `TileEntityOxygenDecompressor.java:109-117,129-136` | `FACING.rotateY()` | `byIndex()` | 無 | `{電力輸入.getOpposite()}` |
| `TileEntityLaserTurret.java:547-566,671-678` | `FACING` | 可設定（見下） | — | — |

關鍵觀察：**集氧機／分配器／密封機／貨物機的 `byIndex()` 就是方塊的 `FACING`，電力輸入是
`FACING` 順時針轉 90°**；而**（解）壓縮機的 `byIndex()` 本身已經含一次 `rotateY()`，
而它的電力輸入直接等於 `byIndex()`**，也就是等於「機器正面」那一側。

移植版 `OxygenMachineBlock.FACING`／`CargoMachineBlock.FACING`／`LaserTurretBlock.FACING`
都用 `context.getHorizontalDirection().getOpposite()` 放置（`OxygenMachineBlock.java:54-56`、
`CargoMachineBlock.java:46-48`、`LaserTurretBlock.java:47-50`），即「正面＝機器前方」，
對應原版的 `byIndex()`。因此移植版的正確對照是：

* 貨物裝載／卸載機、集氧機、分配器、密封機：電力輸入 = `FACING.getClockWise()`
* 氧氣壓縮機、解壓縮機：電力輸入 = `FACING`（原版 `getElectricInputDirection() == byIndex()`）
* 氧氣側 = 電力輸入側的反面（八台機器一律如此）

這也解釋了題目只回報四台機器沒充電：移植版壓縮機／解壓縮機用的 `facing` 本來就是對的，
屬於「要保留的既有行為」，其餘四台用了反向（逆時針）。

## 2. 修改內容

### `port/CargoMachineBlockEntity.java:174-178`

`electricSide()` 由 `getCounterClockWise()` 改為 `getClockWise()`（依
`TileEntityCargoLoader.java:232-234`、`TileEntityCargoUnloader.java:188-191`）。
`getCapability`（:180-184）維持原樣：電力只在 `side == null` 或電力側；物品在其餘側，
因此物品可用側也隨電力側一起回到原版位置。旋轉時既有的
`setBlockState`（:186-195）仍會作廢並重建能力。

### `port/OxygenMachineBlockEntity.java:412-422`

`energyInputSide()`：

* `COMPRESSOR, DECOMPRESSOR -> facing` 保留不動（`TileEntityOxygenCompressor.java:118-126`、
  `TileEntityOxygenDecompressor.java:109-117`）。
* `default`（集氧機／分配器／密封機）由 `facing.getCounterClockWise()` 改為
  `facing.getClockWise()`（`TileEntityOxygenCollector.java:142-145`、
  `TileEntityOxygenDistributor.java:300-303`、`TileEntityOxygenSealer.java:247-250`）。

`oxygenSide()`（:424-426）本來就是 `energyInputSide().getOpposite()`，與原版
`getOxygenInputDirections()/getOxygenOutputDirections()` 的 `func_176734_d()` 一致，
所以集氧機的氧氣輸出（`TileEntityOxygenCollector.java:167-170`）、分配器
（`:315-318`）與密封機（`:262-265`）的氧氣輸入在電力側修好後自動跟著回到原版位置；
`canFill`/`canDrain` 的機種分配（填充：壓縮機／分配器／密封機；抽取：集氧機／解壓縮機）
已與原版的 `EnumSet.noneOf` / `EnumSet.of(...)` 相符，未改動。

### `port/OxygenMachineBlockEntity.java:476-492`（新增）

新增 `setBlockState` 覆寫：只有在 `FACING` 真的改變時，作廢並重建所有能力
（抽出 `dropCapabilities()` 供 `invalidateCaps()` 共用）。

原因：`createCapabilities()`（:149-160）建立 `sidedEnergy` 時，把
`direction == energyInputSide() ? INPUT : NONE` 寫進 lambda，`LazyOptional` 一旦被解析就會
把該 `EnergyConnection` 快取住；機器轉向後，先前被查詢過（已解析）的那一側仍會沿用舊的
連線設定，於是舊的電力側還能充電、新的電力側不能。改為轉向時重建，與移植版既有的
`CargoMachineBlockEntity.setBlockState`（:186-195）同一套作法，鄰接電纜也會收到作廢通知
而重新查詢。只比較 `FACING` 是必要的：`updateLit()`（:445-451）每次亮暗切換都會呼叫
`level.setBlock` → `setBlockState`，若連 `LIT` 變化也重建，電纜連線會被反覆打斷。
`sidedFluid` 的 `SidedOxygenHandler` 是在呼叫時才算 `canFill`/`canDrain`，本來就不會過期，
但為了前後一致也一起重建。

### `port/LaserTurretBlockEntity.java:93-105`

`inputDirection()` 的左右對調修正，依 `TileEntityLaserTurret.java:552-566`：

| `Face` | 原版（:552-566） | 移植版（修正後） |
| --- | --- | --- |
| `LEFT`（預設，:676-678） | `byIndex().func_176746_e()` | `front.getClockWise()` |
| `RIGHT` | `byIndex().func_176735_f()` | `front.getCounterClockWise()` |
| `REAR` | `byIndex().func_176734_d()` | `front.getOpposite()` |
| `TOP` | `EnumFacing.UP` | `Direction.UP` |
| `BOTTOM` | `EnumFacing.DOWN` | `Direction.DOWN` |

原本 `case 1`（RIGHT）用 `getClockWise()`、`default`（LEFT）用 `getCounterClockWise()`，
兩者剛好互換，所以 GUI 選「左」時電力其實要接在右側。`REAR/TOP/BOTTOM` 與 `default`
的分支順序、`macsides` 的存讀（`:234-236`、`:255-260`，`ts=5` 即 `ELECTRIC_IN`）沿用
移植版註解（`:234`，`IMachineSides.java:226-243,336-354`）所載的 `Face` 排序
`LEFT(0), RIGHT(1), REAR(2), TOP(3), BOTTOM(4)`，未改動。

## 3. 不確定之處

* **壓縮機／解壓縮機的 `FACING` 語意**：`original/` 只提供 TileEntity 摘錄，沒有
  1.12.2 的 `BlockOxygenCompressor`/blockstate JSON，所以無法直接證明移植版的
  `FACING` 等於原版的 `byIndex()`（含 `rotateY`）還是等於原版的 `BlockOxygenCompressor.FACING`。
  我採前者：移植版五種氧氣機共用一個方塊類別與同一套放置規則，`FACING` 顯然被正規化成
  「正面」；而且題目回報沒充電的只有貨物機、集氧機、分配器、密封機，並要求保留正確的既有行為。
  若實際上移植版 `FACING` 等於原版 `BlockOxygenCompressor.FACING`，那兩台機器應改成
  `facing.getClockWise()`（八台就全部一致），這點需要方塊模型／blockstate 才能定案。
* **雷射砲的 `Face` 排序**：`IMachineSides.java` 不在本題檔案內，我沿用移植版註解
  （`LaserTurretBlockEntity.java:231`）宣稱的 `LEFT..BOTTOM` 排序；排序若不同，則
  `case 1..4` 的對應要跟著調。此外 `setInputFace` 限 0–4、`load` 允許 0–6 的不一致並非
  本題回報的症狀，未改。
* **雷射砲轉向／改設定後的舊能力**：`getCapability`（:270-274）是每次查詢即時判斷
  `inputDirection()`，所以新查詢一定正確；但透過 GUI 改 `inputFace` 時，先前已交出的
  `LazyOptional` 不會被作廢（基底 `GCEnergyBlockEntity.rebuildCapabilities()` 是 private，
  且本題只允許改這三個 BlockEntity）。`LaserTurretBlock` 也沒有 `rotate`/`mirror` 覆寫，
  方塊實際上無法轉向，故未為它加入作廢邏輯；若需要，應在基底開一個 protected 的重建入口。
* 貨物機的 `ITEM_HANDLER` 側面規則（電力側以外皆可）無原版 `ISidedInventory` 摘錄可比對，
  僅隨電力側修正而移動，未改變規則本身。
