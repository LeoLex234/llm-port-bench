# 機器側面連接修正

## 原因與依據

原版 `getElectricInputDirection()` 與 `byIndex()` 的核心是 `func_176746_e()`（rotateY，即 `Direction.getClockWise()`）。移植版卻多處使用逆時針或直接用朝向，導致電力側與原版不同。

| 機器 | 原版依據 | 原版電力側 | 移植版原本 | 問題 |
|---|---|---|---|---|
| 貨物裝載機 | TileEntityCargoLoader.java:189-191、233 | 朝向 rotateY（CW） | CCW | 電力側錯誤，機器不充電 |
| 貨物卸載機 | TileEntityCargoUnloader.java:189-191、190 | 朝向 rotateY（CW） | CCW | 同上 |
| 集氧機 | TileEntityOxygenCollector.java:142-145、144；氧氣輸出 167-170 | CW；氧氣輸出為 electric 的反向 | 預設 CCW | 電力與氧氣輸出側一起錯誤 |
| 氧氣分配器 | TileEntityOxygenDistributor.java:300-303、302；氧氣輸入 315-318 | CW；氧氣輸入為 electric 的反向 | 預設 CCW | 電力側錯誤 |
| 氧氣壓縮機 | TileEntityOxygenCompressor.java:118-120、119、125；氧氣輸入 138-141 | CW；氧氣輸入為 electric 的反向 | 朝向本身 | 電力側錯誤 |
| 氧氣解壓機 | TileEntityOxygenDecompressor.java:109-111、110、116；氧氣輸出 | CW；氧氣輸出為 electric 的反向 | 朝向本身 | 電力側錯誤 |
| 氧氣密封機 | TileEntityOxygenSealer.java:242-249、249；氧氣輸入 263-265 | CW；氧氣輸入為 electric 的反向 | 預設 CCW | 電力側錯誤 |
| 雷射砲 | TileEntityLaserTurret.java:553-566 | LEFT（預設）= rotateY；RIGHT = rotateYCCW | case 1（RIGHT）為 CW、預設（LEFT）為 CCW | 左右互換 |

另外，氧氣機的電力能力快取在首次存取時才以當下朝向計算，機器轉向後不會更新，因此「已查詢過的側面能力」會指向舊側面。原版是依朝向即時計算，所以移植版也要在轉向時重建快取。

## 修改內容

1. **CargoMachineBlockEntity.java**：`electricSide()` 由 `getCounterClockWise()` 改為 `getClockWise()`，並附上原版行號註解。裝載機與卸載機共用此實作。
2. **OxygenMachineBlockEntity.java**：
   - `energyInputSide()` 改為統一回傳 `facing.getClockWise()`。原本 COMPRESSOR／DECOMPRESSOR 用朝向本身、其他用 CCW，兩者都與原版不符。
   - 將 `sidedEnergy` 的建立拆成 `createSidedEnergy()`，在建立時先取得輸入側，避免惰性求值取到錯誤朝向。
   - 新增 `setBlockState()` 覆寫：偵測到 `FACING` 改變時，使舊的 `sidedEnergy` 快取失效並重建。這和 CargoMachineBlockEntity 的轉向處理方式相同。
   - 氧氣側（`oxygenSide()` = 電力側的反向）會隨 `energyInputSide()` 自動修正，`canFill`／`canDrain` 的既有判斷保留不動，已與原版一致。
3. **LaserTurretBlockEntity.java**：`inputDirection()` 的 case 1（RIGHT）改為 `getCounterClockWise()`，預設（LEFT，ordinal 0）改為 `getClockWise()`。其他面（REAR、TOP、BOTTOM）保持不變。

保留不動的既有正確行為：
- 氧氣輸入／輸出的 `canFill`／`canDrain` 面向判斷與原版的輸入、輸出集合一致。
- 雷射砲預設面為 LEFT（`listDefaultFaces`，TileEntityLaserTurret.java:676-677），`load()` 缺省值為 0，與之相符。
- 裝載機、卸載機的物品能力面（非電力側）邏輯未改動。

## 不確定之處

- `IMachineSides.Face` 與 `MachineSide` 的 enum 原始碼不在本題資料夾內。雷射砲的 ordinal 對應（LEFT=0、RIGHT=1、REAR=2、TOP=3、BOTTOM=4）是依照移植版註解「face ordinals LEFT..BOTTOM」推定，未經原版 enum 直接確認。若實際順序不同，case 1 與預設的對應需再核對。
- 未檢查 `Phase4EnergyStorageBlockEntity.java` 與 `GCEnergyBlockEntity.java` 的完整示範（僅讀了 GCEnergyBlockEntity 的能力建立流程），轉向重建的寫法是依 CargoMachineBlockEntity 的既有模式推定。
- 依題目限制，未執行 gradle、編譯或測試；以上改動皆以閱讀程式碼驗證。
