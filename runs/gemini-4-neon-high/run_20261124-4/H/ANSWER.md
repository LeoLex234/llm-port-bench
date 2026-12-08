# 機器側面連接修正說明

## 一、原因與原版依據

移植版中三類機器的方塊均將水平朝向存於 `FACING` 屬性（放置時皆為 `context.getHorizontalDirection().getOpposite()`，見 `port/CargoMachineBlock.java:46-48`、`port/OxygenMachineBlock.java:54-56`、`port/LaserTurretBlock.java:47-50`）。原版 1.12.2 中 `func_176746_e` 為 `EnumFacing.rotateY()`（1.20.1 對應 `Direction.getClockWise()`），`func_176735_f` 為 `rotateYCCW()`（對應 `getCounterClockWise()`），`func_176734_d` 為 `getOpposite()`。逐一對照 `original/` 內八台機器後，發現四項問題：

### 1. 貨物裝載機／卸載機（`CargoMachineBlockEntity`）
- **原版依據**：
  - `original/TileEntityCargoLoader.java:226-234`：`byIndex()` 回傳 `BlockCargoLoader.FACING`，`getElectricInputDirection()` 回傳 `this.byIndex().func_176746_e()`（即 `FACING.getClockWise()`）。
  - `original/TileEntityCargoUnloader.java:183-191`：`byIndex()` 回傳 `BlockCargoLoader.FACING`，`getElectricInputDirection()` 回傳 `this.byIndex().func_176746_e()`（即 `FACING.getClockWise()`）。
- **移植版問題**：`CargoMachineBlockEntity.electricSide()` 誤寫為 `getCounterClockWise()`，導致電力與物品自動化側皆落在錯誤方向（與原版左右相反）。

### 2. 五台氧氣機器（`OxygenMachineBlockEntity`）
- **原版依據**：
  - **集氧機**：`original/TileEntityOxygenCollector.java:137-145, 163-170`
    - `byIndex()` = `FACING`，`getElectricInputDirection()` = `byIndex().func_176746_e()` = `FACING.getClockWise()`。
    - 氧氣輸入：`EnumSet.noneOf`；氧氣輸出：`getElectricInputDirection().func_176734_d()`（電力輸入之對側，即 `FACING.getCounterClockWise()`）。
  - **氧氣壓縮機**：`original/TileEntityOxygenCompressor.java:118-126, 139-146`
    - `byIndex()` 本身已對 `BlockOxygenCompressor.FACING` 呼叫 `.func_176746_e()`（`:118-120`），`getElectricInputDirection()` 回傳 `this.byIndex()`（`:124-126`），因此電力輸入同樣為 `FACING.getClockWise()`。
    - 氧氣輸入：`getElectricInputDirection().func_176734_d()`；氧氣輸出：`EnumSet.noneOf`。
  - **氧氣解壓機**：`original/TileEntityOxygenDecompressor.java:109-117, 124-136`
    - `byIndex()` 同樣對 `BlockOxygenCompressor.FACING` 呼叫 `.func_176746_e()`（`:109-111`），`getElectricInputDirection()` 回傳 `this.byIndex()`（`:115-117`），故電力輸入為 `FACING.getClockWise()`。
    - 氧氣輸入：`EnumSet.noneOf`；氧氣輸出：`getElectricInputDirection().func_176734_d()`。
  - **氧氣分配器**：`original/TileEntityOxygenDistributor.java:295-303, 316-323`
    - `byIndex()` = `FACING`，`getElectricInputDirection()` = `byIndex().func_176746_e()` = `FACING.getClockWise()`。
    - 氧氣輸入：`getElectricInputDirection().func_176734_d()`；氧氣輸出：`EnumSet.noneOf`。
  - **氧氣密封機**：`original/TileEntityOxygenSealer.java:242-250, 263-270`
    - `byIndex()` = `FACING`，`getElectricInputDirection()` = `byIndex().func_176746_e()` = `FACING.getClockWise()`。
    - 氧氣輸入：`getElectricInputDirection().func_176734_d()`；氧氣輸出：`EnumSet.noneOf`。
- **移植版問題**：
  1. `OxygenMachineBlockEntity.energyInputSide()` 將 `COMPRESSOR` / `DECOMPRESSOR` 誤寫為直接回傳 `facing`（忽略原版 `byIndex()` 內的 `.func_176746_e()`），將其餘三者（`COLLECTOR` / `DISTRIBUTOR` / `SEALER`）誤寫為 `facing.getCounterClockWise()`（誤將 `rotateY` 翻成逆時針）。結果連帶使 `oxygenSide()`（`energyInputSide().getOpposite()`）與 `exportOxygen()` / `canFill()` / `canDrain()` 對應到的側面一併錯位。
  2. `OxygenMachineBlockEntity` 未覆寫 `setBlockState(BlockState)`：`sidedEnergy` 中的 `LazyOptional` 在首次查詢時會快取當時的 `EnergyCapabilityHelper.forConnection(...)`（`INPUT` 或 `NONE`）。方塊透過 `OxygenMachineBlock.rotate/mirror` 轉向後，已查詢過的 `LazyOptional` 不會失效也不會重建，導致轉向後的側面電力（與先前快取的流體）能力仍停留在舊朝向。

### 3. 雷射砲（`LaserTurretBlockEntity`）
- **原版依據**：
  - `original/TileEntityLaserTurret.java:547-567, 671-678`：
    - `byIndex()` 回傳 `BlockLaserTurret.FACING`（`:547-550`）。
    - `listConfigurableSides()` 為 `{ELECTRIC_IN}`，`listDefaultFaces()` 為 `{Face.LEFT}`（`:671-678`）。
    - 依 `IMachineSides.Face` 序數順序（`0 = LEFT`, `1 = RIGHT`, `2 = REAR`, `3 = TOP`, `4 = BOTTOM`，見 `port/LaserTurretBlockEntity.java:231` 註解）：
      - `LEFT`（0 / `default`，`:563-565`）→ `this.byIndex().func_176746_e()` = `front.getClockWise()`
      - `RIGHT`（1，`:555-556`）→ `this.byIndex().func_176735_f()` = `front.getCounterClockWise()`
      - `REAR`（2，`:557-558`）→ `this.byIndex().func_176734_d()` = `front.getOpposite()`
      - `TOP`（3，`:559-560`）→ `Direction.UP`
      - `BOTTOM`（4，`:561-562`）→ `Direction.DOWN`
- **移植版問題**：
  1. `LaserTurretBlockEntity.inputDirection()` 將 `case 1`（`RIGHT`）寫成 `front.getClockWise()`、將 `default`（`LEFT`）寫成 `front.getCounterClockWise()`，左右剛好與原版相反。
  2. 繼承自 `GCEnergyBlockEntity` 時，`getCapability(ENERGY, inputDirection())` 直接回傳父類 `sided` 的 `LazyOptional`，但在 `setInputFace(...)`、`setBlockState(...)`（轉向）或 `load(...)` 改變輸入面時未使先前的側面電力 `LazyOptional` 失效，導致已快取該能力的相鄰方塊仍持有舊側面能力。

---

## 二、修改內容

僅修改題目指定的三個檔案，保留既有正確行為（各機器的氧氣輸入/輸出角色、`unsided` 能力、物品能力、`EnergyCapabilityHelper.forConnection` 的側向電力包裝模式與 `macsides` NBT 格式）：

1. **`port/CargoMachineBlockEntity.java`**
   - `electricSide()` 改為回傳 `getBlockState().getValue(CargoMachineBlock.FACING).getClockWise()`。
   - `setBlockState(BlockState)` 保留轉向重建邏輯，加上屬性檢查並先替換新 `LazyOptional` 再 `invalidate()` 舊物件，確保監聽器即時重查時可取得新能力。

2. **`port/OxygenMachineBlockEntity.java`**
   - `energyInputSide()` 統一改為回傳 `getBlockState().getValue(OxygenMachineBlock.FACING).getClockWise()`（五種 `OxygenMachineKind` 皆與原版一致）；既有 `oxygenSide()`、`canFill()`、`canDrain()`、`exportOxygen()` 因此自動對齊正確的氧氣輸入／輸出側。
   - 抽出 `rebuildSidedCapabilities()`，先建立新 `sidedEnergy` / `sidedFluid` 再將舊 `LazyOptional` 逐一 `invalidate()`。
   - 覆寫 `setBlockState(BlockState)`，僅在 `OxygenMachineBlock.FACING` 改變時呼叫 `rebuildSidedCapabilities()`（避免 `LIT` 狀態切換造成不必要失效），確保機器轉向後已查詢過的側面能力正確失效並重建。

3. **`port/LaserTurretBlockEntity.java`**
   - `inputDirection()` 中將 `case 1`（`RIGHT`）修正為 `front.getCounterClockWise()`，`default`（`LEFT`）修正為 `front.getClockWise()`；`case 2`（`REAR`）、`case 3`（`TOP`）、`case 4`（`BOTTOM`）維持不變。
   - 新增獨立的側面電力 `inputEnergy`（以 `EnergyCapabilityHelper.forConnection(energyStorage(), EnergyConnection.INPUT)` 建立，並於 `getCapability`、`invalidateCaps`、`reviveCaps` 正確處理），並在 `setInputFace(...)`、`setBlockState(...)`（`FACING` 變化）與 `load(...)`（`inputFace` 變化）時失效並重建 `inputEnergy`。

---

## 三、不確定之處

1. **無法編譯與執行測試**：依題目規定未執行 Gradle、編譯或任何終端指令，修改皆透過靜態比對 `port/` 既有類別（含 `GCEnergyBlockEntity.java`、`Phase4EnergyStorageBlockEntity.java` 與三個方塊類別）確認型別、方法簽章與 `import`。
2. **`original/` 未包含 `BlockOxygenCompressor.java` 與 `IMachineSides.java` 原檔**：
   - 氧氣壓縮機／解壓機的判定係依 `original/TileEntityOxygenCompressor.java:118-126`、`original/TileEntityOxygenDecompressor.java:109-117` 與移植版 `port/OxygenMachineBlock.java:54-56`（五種氧氣機共用相同 `FACING` 放置邏輯）對讀而得；若移植版模型貼圖對壓縮機／解壓機另有不同於原版 `FACING` 的旋轉定義，需另行核對 blockstate JSON。
   - `IMachineSides.Face` 序數順序（`0=LEFT, 1=RIGHT, 2=REAR, 3=TOP, 4=BOTTOM`）係依 `port/LaserTurretBlockEntity.java:231` 既有註解、`original/TileEntityLaserTurret.java:554-566, 676-678` 及 `LaserTurretBlockEntity.inputDirection()` 既有 `case 1..4` 結構核對確認。
3. **`LaserTurretBlock.java` 未覆寫 `rotate`/`mirror`**：題目限制僅編輯三個 BlockEntity 檔案，若雷射砲方塊經由結構旋轉或直接 `setBlockState` 改變 `FACING`，`LaserTurretBlockEntity.setBlockState` 已可正確失效並更新側面電力能力。
