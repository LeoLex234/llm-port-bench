# ANSWER

未執行任何指令、編譯或測試，只讀檔與編輯檔案。

## 原因與依據

原版八台機器的電力輸入側（`getElectricInputDirection`）：

| 機器 | 原版 | 規則 |
|---|---|---|
| 貨物裝載機 | `TileEntityCargoLoader.java:232-234` | `byIndex().rotateY()`，`byIndex()` 取 `FACING` (:226-229) |
| 貨物卸載機 | `TileEntityCargoUnloader.java:189-191` | 同上 |
| 集氧機 | `TileEntityOxygenCollector.java:143-145` | `FACING.rotateY()` |
| 氧氣分配器 | `TileEntityOxygenDistributor.java:301-303` | `FACING.rotateY()` |
| 氧氣密封機 | `TileEntityOxygenSealer.java:248-250` | `FACING.rotateY()` |
| 氧氣壓縮機 | `TileEntityOxygenCompressor.java:118-126` | `byIndex()` 本身就是 `FACING.rotateY()`，輸入 = `byIndex()` |
| 氧氣解壓機 | `TileEntityOxygenDecompressor.java:109-117` | 同上 |

`rotateY` 對應 `Direction.getClockWise()`。移植版的錯誤：

1. **貨物機器**：`CargoMachineBlockEntity.electricSide()` 用 `getCounterClockWise()`，應為 `getClockWise()`。
   電纜接在貼圖側時沒有充電。物品側的判斷 `side != electricSide()` 沒有改動。
2. **氧氣機器**：`OxygenMachineBlockEntity.energyInputSide()` 的問題有兩個。
   - 集氧機、分配器、密封機用 `getCounterClockWise()`，應為 `getClockWise()`。
   - 壓縮機、解壓機直接用 `facing`，應為 `facing.getClockWise()`。
   - 氧氣側 `oxygenSide()` 是電力側的對面，這符合原版：
     - 集氧機輸出：`TileEntityOxygenCollector.java:168-170`。
     - 分配器輸入：`TileEntityOxygenDistributor.java:316-318`。
     - 密封機輸入：`TileEntityOxygenSealer.java:263-265`。
     - 壓縮機輸入：`TileEntityOxygenCompressor.java:139-141`。
     - 解壓機輸出：`TileEntityOxygenDecompressor.java:129-136`。
   - `canFill` 與 `canDrain` 的機器分類也符合原版，所以電力側修正後，氧氣的輸入與輸出會跟著對。
3. **轉向後的快取問題**：
   - `createCapabilities()` 把 `direction == energyInputSide()` 放在 `LazyOptional.of(supplier)` 裡。
   - `LazyOptional` 會快取第一次解析的結果，所以第一次查詢後再轉向，該側的電力能力就是舊的。
   - 氧氣的 `SidedOxygenHandler` 每次呼叫都重新判斷，不受影響。
4. **雷射砲**：`TileEntityLaserTurret.java:554-566`，`RIGHT` = `rotateYCCW`（`getCounterClockWise`），`LEFT` 與預設 = `rotateY`（`getClockWise`），`REAR` = `getOpposite`，`TOP` = `UP`，`BOTTOM` = `DOWN`。預設面是 `LEFT`（:676-678）。
   移植版的 `inputDirection()` 左右相反：預設（0，LEFT）用 CCW，case 1（RIGHT）用 CW。

## 修改內容

- `CargoMachineBlockEntity.java`：`electricSide()` 改成 `getClockWise()`。
- `OxygenMachineBlockEntity.java`：
  - `energyInputSide()` 對所有種類統一回傳 `FACING.getClockWise()`。
  - 新增內部類別 `SidedEnergyHandler`，每次呼叫才用 `energyInputSide()` 決定 `INPUT` 或 `NONE`，再交給 `EnergyCapabilityHelper.forConnection`。
  - `createCapabilities()` 的 sided 電力改用這個類別，轉向後已查詢過的側面能力仍正確。
- `LaserTurretBlockEntity.java`：`inputDirection()` 中 case 1（RIGHT）改為 `getCounterClockWise()`，預設（LEFT）改為 `getClockWise()`。`REAR`、`TOP`、`BOTTOM` 的對應不變。
- 沒有改動任何測試，也沒有放寬斷言。

## 不確定之處

- **Face 序號**：沒有 `IMachineSides.Face` 的原始碼。
  - 序號採移植版既有註解的 `LEFT=0, RIGHT=1, REAR=2, TOP=3, BOTTOM=4`（`LaserTurretBlockEntity` 的存檔註解），也跟原版 switch 的語意一致，所以只對調左右的方向。
  - 若真實列舉含 `FRONT` 或順序不同，`setInputFace` 與存檔的編號對應需要再核對。
- **面板範圍不一致**：`setInputFace` 只接受 0 到 4，`load` 卻接受 0 到 6。5 或 6 會落到預設 LEFT。這是既有行為，我沒有改。
- **集氧機輸出量**：`exportOxygen()` 對集氧機用 `kind.oxygenPerTick()`（100），而原版 `getOxygenProvide` 是 `min(500, stored)`（`TileEntityOxygenCollector.java:173-175`）。
  題目只要求核對方向，所以我沒有動。
- **雷射砲換面後的鄰居快取**：換面後，鄰居若已快取舊面的空能力，需要鄰居更新才會重新查詢。這屬於既有行為。
- **未驗證**：沒有編譯也沒有執行測試。`IEnergyStorage` 的方法簽名是依 Forge 1.20.1 寫的。
