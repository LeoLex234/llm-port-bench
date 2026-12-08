# 機器側面連接不符原版 — 答案

## 原因與依據

依 TASK 的名稱對照：`func_176746_e` = rotateY = `getClockWise()`，`func_176735_f` = rotateYCCW = `getCounterClockWise()`，`func_176734_d` = `getOpposite()`。以下行號皆為摘錄左欄的「原始行號」。

### 電力輸入側

八台原版機器中，七台非雷射機器的電力側都是 `FACING.rotateY()`（即 `getClockWise()`）：

| 原版檔案 | byIndex（FACING 來源） | getElectricInputDirection |
|---|---|---|
| TileEntityCargoLoader.java | 226-228，直接取 FACING | 232-233，`byIndex().rotateY()` |
| TileEntityCargoUnloader.java | 183-185，直接取 FACING | 189-190，`byIndex().rotateY()` |
| TileEntityOxygenCollector.java | 137-139，直接取 FACING | 143-144，`byIndex().rotateY()` |
| TileEntityOxygenDistributor.java | 295-297，直接取 FACING | 301-302，`byIndex().rotateY()` |
| TileEntityOxygenCompressor.java | 118-120，`FACING.rotateY()` | 124-125，`return byIndex()` |
| TileEntityOxygenSealer.java | 242-244，直接取 FACING | 248-249，`byIndex().rotateY()` |
| TileEntityOxygenDecompressor.java | 109-111，`FACING.rotateY()` | 115-116，`return byIndex()` |
| TileEntityLaserTurret.java | 546-549，直接取 FACING | 552-566，依 ELECTRIC_IN 面切換（見下） |

移植版的問題：
- `CargoMachineBlockEntity.electricSide()` 用 `getCounterClockWise()`，與原版 CW 相反，裝載／卸載機電纜接入時不充電。
- `OxygenMachineBlockEntity.energyInputSide()` 對集氧、分配、密封用 CCW，對壓縮、減壓用 FACING 本身，兩組都與原版 CW 不符。

### 氧氣側

原版氧氣側都以電力側的反向為基準：
- 集氧輸出：`getOxygenOutputDirections` 169 → `electric.opposite`
- 分配輸入：`getOxygenInputDirections` 317 → `electric.opposite`
- 壓縮輸入：`getOxygenInputDirections` 140 → `electric.opposite`
- 密封輸入：`getOxygenInputDirections` 264 → `electric.opposite`
- 減壓輸出：`getOxygenOutputDirections` 135 → `electric.opposite`

移植版的 `oxygenSide() = energyInputSide().getOpposite()` 與 `canFill`／`canDrain` 的各機器種類對應，在電力側修正後與上列完全一致（集氧僅可抽出、分配／壓縮／密封僅可注入、減壓僅可抽出）。因此氧氣邏輯本身保留，只需修正電力側。

### 雷射砲左右

原版 `getElectricInputDirection`（552-566）：
- `RIGHT` → `byIndex().rotateYCCW()`（555-556）
- `LEFT` 與 `default` → `byIndex().rotateY()`（563-565）
- `listDefaultFaces` 為 `LEFT`（676-677）

移植版原本 `case 1`（RIGHT）為 CW、`default`（含預設的 0）為 CCW，左右互換，與預設面 LEFT 也不符。

### 轉向後的側面能力快取

`OxygenMachineBlockEntity.createCapabilities()` 中，每個方向的 `LazyOptional` 在第一次被查詢時才求值 `energyInputSide()`，之後結果即被快取。機器轉向後，已查詢過的電力側能力會停留在舊方向。`CargoMachineBlockEntity` 已有 `setBlockState` 重建的處理，氧氣機器卻沒有。

## 修改內容

1. **`port/CargoMachineBlockEntity.java`** — `electricSide()`：`getCounterClockWise()` 改為 `getClockWise()`，並加註原版行號 232-233 與 189-190。

2. **`port/OxygenMachineBlockEntity.java`**
   - `energyInputSide()`：移除依 `kind` 的 switch，統一回傳 `FACING.getClockWise()`，並加註七台機器的原版行號。
   - 新增 `setBlockState(BlockState)`：比較 FACING 是否改變，若改變則呼叫 `invalidateHandles()` 後 `createCapabilities()`。寫法與 `CargoMachineBlockEntity` 一致。
   - 把 `invalidateCaps()` 內的失效邏輯抽成 `private void invalidateHandles()`，供 `invalidateCaps()` 與 `setBlockState` 共用，沒有改變原本的行為。

3. **`port/LaserTurretBlockEntity.java`** — `inputDirection()`：`case 1`（RIGHT）改為 `getCounterClockWise()`，`default`（LEFT，含預設 0）改為 `getClockWise()`，並加註原版行號 555-556 與 563-565、677。`case 2/3/4`（REAR／TOP／BOTTOM）未改。

保留未動的正確既有行為：
- `CargoMachineBlockEntity` 的 `Automation` 物品側（非電力側才開放），以及其 `setBlockState` 重建。
- `OxygenMachineBlockEntity` 的 `canFill`／`canDrain` 機器種類對應。
- `LaserTurretBlockEntity.getCapability` 的電力面過濾（只有 `inputDirection()` 面接受電力）。

## 不確定之處

- **Face 列舉順序**：`IMachineSides.java`（port 註解引用的 226-243、336-354）不在本資料夾，無法核對。雷射面的映射 `0=LEFT, 1=RIGHT, 2=REAR, 3=TOP, 4=BOTTOM` 是依移植版既有 switch 的 case 順序與預設面 LEFT 推定的。TASK 提到要核對 Face 的設定順序，這一點我只能確認 LEFT（0）與 RIGHT（1）的互換，無法確認 2–4 是否也正確。
- **雷射 faceIndex 5、6**：`load()` 接受 `< 7`，但 `setInputFace()` 只接受 `< 5`。5、6 目前會落入 `default`（LEFT，即 CW）。若原版 Face 有 7 個值，這裡的行為仍可能不符，需要 `IMachineSides.java` 確認。
- **電量與容量數值**：TASK 的摘錄未包含各機器的 `EnergyStorage` 容量與耗電數值，本次未核對，只修正了電力側方向。
- **未編譯、未執行**：依 TASK 規定，沒有執行 gradle、編譯或測試。上述修改皆以閱讀原版摘錄與移植版程式碼確認，`setBlockState` 的覆寫依賴 `BlockEntity.setBlockState` 在 1.20.1 為可覆寫，這點與既有的 `CargoMachineBlockEntity` 寫法相同，但未經編譯驗證。
