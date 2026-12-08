# 機器側面連接不符原版 — 分析與修正說明

## 一、原因與原版依據

依據 `original/` 內八台機器的 1.12.2 原版實作（其中 `func_176746_e` = `rotateY()` → `Direction.getClockWise()`、`func_176735_f` = `rotateYCCW()` → `Direction.getCounterClockWise()`、`func_176734_d` = `getOpposite()`；移植版方塊 `CargoMachineBlock`、`OxygenMachineBlock`、`LaserTurretBlock` 的 `FACING` 皆在放置時設為 `context.getHorizontalDirection().getOpposite()`，與原版 `FACING` 朝向一致）：

### 1. 貨物裝載機／卸載機（`CargoMachineBlockEntity.java`）
- **原版依據**：
  - `original/TileEntityCargoLoader.java` 第 `226-229` 行：`byIndex()` 讀取 `BlockCargoLoader.FACING`。
  - `original/TileEntityCargoLoader.java` 第 `232-234` 行：`getElectricInputDirection()` 回傳 `this.byIndex().func_176746_e()`（即 `FACING.getClockWise()`）。
  - `original/TileEntityCargoUnloader.java` 第 `183-186` 行：`byIndex()` 讀取 `BlockCargoLoader.FACING`。
  - `original/TileEntityCargoUnloader.java` 第 `189-191` 行：`getElectricInputDirection()` 回傳 `this.byIndex().func_176746_e()`（即 `FACING.getClockWise()`）。
- **移植版問題**：
  - `port/CargoMachineBlockEntity.java` 的 `electricSide()` 原實作為 `getBlockState().getValue(CargoMachineBlock.FACING).getCounterClockWise()`，左右相反，導致電纜接在正確的電力輸入貼圖側時無法充電，物品自動化側面（`side != electricSide()`）也一併錯位。
  - `CargoMachineBlockEntity.setBlockState()` 原本已有在 `FACING` 旋轉時失效並重建 `automation` 與 `power` `LazyOptional` 的邏輯，予以保留。

### 2. 氧氣機器（`OxygenMachineBlockEntity.java`）
- **原版依據**：
  - **集氧機**（`original/TileEntityOxygenCollector.java`）：
    - `137-140`：`byIndex()` 讀取 `BlockOxygenCollector.FACING`。
    - `143-145`：`getElectricInputDirection()` 回傳 `this.byIndex().func_176746_e()`（`FACING.getClockWise()`）。
    - `163-165`：`getOxygenInputDirections()` 為空；`168-170`：`getOxygenOutputDirections()` 為 `this.getElectricInputDirection().func_176734_d()`（電力輸入之對面，即 `FACING.getCounterClockWise()`）。
  - **氧氣分配器**（`original/TileEntityOxygenDistributor.java`）：
    - `295-298`：`byIndex()` 讀取 `BlockOxygenDistributor.FACING`。
    - `301-303`：`getElectricInputDirection()` 回傳 `this.byIndex().func_176746_e()`（`FACING.getClockWise()`）。
    - `316-318`：`getOxygenInputDirections()` 為 `this.getElectricInputDirection().func_176734_d()`；`321-323`：`getOxygenOutputDirections()` 為空。
  - **氧氣密封機**（`original/TileEntityOxygenSealer.java`）：
    - `242-245`：`byIndex()` 讀取 `BlockOxygenSealer.FACING`。
    - `248-250`：`getElectricInputDirection()` 回傳 `this.byIndex().func_176746_e()`（`FACING.getClockWise()`）。
    - `263-265`：`getOxygenInputDirections()` 為 `this.getElectricInputDirection().func_176734_d()`；`268-270`：`getOxygenOutputDirections()` 為空。
  - **氧氣壓縮機**（`original/TileEntityOxygenCompressor.java`）：
    - `118-121`：`byIndex()` 直接回傳 `((EnumFacing)state.func_177229_b(BlockOxygenCompressor.FACING)).func_176746_e()`（已順時針旋轉 90°）。
    - `124-126`：`getElectricInputDirection()` 回傳 `this.byIndex()`，因此一樣是 `FACING.getClockWise()`。
    - `139-141`：`getOxygenInputDirections()` 為 `this.getElectricInputDirection().func_176734_d()`；`144-146`：`getOxygenOutputDirections()` 為空。
  - **氧氣減壓機**（`original/TileEntityOxygenDecompressor.java`）：
    - `109-112`：`byIndex()` 直接回傳 `((EnumFacing)state.func_177229_b(BlockOxygenCompressor.FACING)).func_176746_e()`。
    - `115-117`：`getElectricInputDirection()` 回傳 `this.byIndex()`，同樣是 `FACING.getClockWise()`。
    - `124-126`、`134-136`：`getOxygenOutputDirection()` 與 `getOxygenOutputDirections()` 為 `this.getElectricInputDirection().func_176734_d()`；`129-131`：`getOxygenInputDirections()` 為空。
- **移植版問題**：
  1. **電力／氧氣側面錯誤**：`energyInputSide()` 對 `COMPRESSOR`、`DECOMPRESSOR` 回傳 `facing`（漏掉原版 `byIndex()` 內的 `func_176746_e()`），對 `COLLECTOR`、`DISTRIBUTOR`、`SEALER` 回傳 `facing.getCounterClockWise()`（左右相反）。因 `oxygenSide()` 取 `energyInputSide().getOpposite()`，氧氣輸入／輸出與 `exportOxygen()` 也隨之接錯面。五種機型的電力輸入面皆應為 `facing.getClockWise()`，氧氣輸出／輸入面皆為其對面（`facing.getCounterClockWise()`）。`canFill` 與 `canDrain` 依機型區分輸入／輸出的邏輯與原版一致，應予保留。
  2. **旋轉後側面能力未失效重建**：`OxygenMachineBlockEntity` 在建構與 `reviveCaps()` 時於 `sidedEnergy` 快取了與當時 `energyInputSide()` 綁定的 `LazyOptional<IEnergyStorage>`（`INPUT` 或 `NONE`），且未覆寫 `setBlockState(BlockState)`。方塊旋轉改變 `FACING` 後，`sidedEnergy` 仍回傳舊朝向的 `LazyOptional`，先前已查詢並快取的 `sidedEnergy` / `sidedFluid` 也未被失效通知重新查詢。

### 3. 雷射砲（`LaserTurretBlockEntity.java`）
- **原版依據**：
  - `original/TileEntityLaserTurret.java` 第 `547-550` 行：`byIndex()` 讀取 `BlockLaserTurret.FACING`。
  - `original/TileEntityLaserTurret.java` 第 `553-567` 行：`getElectricInputDirection()` 依 `IMachineSides.MachineSide.ELECTRIC_IN` 決定電力輸入方向：
    - `RIGHT`：`this.byIndex().func_176735_f()`（`getCounterClockWise()`）
    - `REAR`：`this.byIndex().func_176734_d()`（`getOpposite()`）
    - `TOP`：`EnumFacing.UP`（`Direction.UP`）
    - `BOTTOM`：`EnumFacing.DOWN`（`Direction.DOWN`）
    - `LEFT` / `default`：`this.byIndex().func_176746_e()`（`getClockWise()`）
  - `original/TileEntityLaserTurret.java` 第 `671-678` 行：`listConfigurableSides()` 為 `{ELECTRIC_IN}`，`listDefaultFaces()` 為 `{Face.LEFT}`。
  - `port/LaserTurretBlockEntity.java` 第 `231` 行註解亦說明 `macsides` 中 `cf` 對應 `IMachineSides.Face` 順序 `LEFT..BOTTOM`（即 `0=LEFT`, `1=RIGHT`, `2=REAR`, `3=TOP`, `4=BOTTOM`）。
- **移植版問題**：
  1. **左右設定相反**：`inputDirection()` 中 `case 1`（`RIGHT`）誤回傳 `front.getClockWise()`，而 `default`（`0=LEFT`）誤回傳 `front.getCounterClockWise()`，與原版恰好對調。
  2. **變更設定或旋轉後已查詢的側向能力未失效重建**：`LaserTurretBlockEntity` 繼承 `GCEnergyBlockEntity`，後者為六個方向建立 `sided` `LazyOptional<IEnergyStorage>`，且只在建構、`load()` 與 `reviveCaps()` 重建。當 `setInputFace()` 切換 `inputFace` 或 `setBlockState()` 變更 `FACING` 時，先前已查詢過的側向 `LazyOptional` 未被失效，舊側面仍可繼續接收電力。

---

## 二、修改內容

1. [CargoMachineBlockEntity.java](file:///<HOME>/llm/eval/bench/.bench-run-2e955db8c8f040a3af40d4a0d42f0137/H/port/CargoMachineBlockEntity.java)
   - 將 `electricSide()` 由 `getCounterClockWise()` 改為 `getClockWise()`（第 174-176 行），與原版 `TileEntityCargoLoader` / `TileEntityCargoUnloader` 一致，並保留 `setBlockState()` 旋轉時對 `power` 與 `automation` 的失效重建行為。

2. [OxygenMachineBlockEntity.java](file:///<HOME>/llm/eval/bench/.bench-run-2e955db8c8f040a3af40d4a0d42f0137/H/port/OxygenMachineBlockEntity.java)
   - 將 `energyInputSide()` 統一改為 `getBlockState().getValue(OxygenMachineBlock.FACING).getClockWise()`（第 418-420 行），對應修正所有五種氧氣機型的電力輸入側與對側 `oxygenSide()`（影響集氧機／減壓機氧氣輸出及分配器／密封機／壓縮機氧氣輸入）。
   - 新增 `rebuildSidedCapabilities()` 並由 `createCapabilities()` 與新增的 `setBlockState(BlockState)` 呼叫（第 149-166、474-482 行）：當 `OxygenMachineBlock.FACING` 改變（而非僅 `LIT` 狀態切換）時，將所有既有的 `sidedEnergy` 與 `sidedFluid` `LazyOptional` 失效並以新朝向重新建立。

3. [LaserTurretBlockEntity.java](file:///<HOME>/llm/eval/bench/.bench-run-2e955db8c8f040a3af40d4a0d42f0137/H/port/LaserTurretBlockEntity.java)
   - 將 `inputDirection()` 的 `case 1`（`RIGHT`）改為 `front.getCounterClockWise()`，`default`（`LEFT`）改為 `front.getClockWise()`（第 103-112 行）。
   - 在 `setInputFace(int)` 於 `inputFace` 變更時（第 92-102 行）與新增的 `setBlockState(BlockState)` 於 `LaserTurretBlock.FACING` 變更時（第 282-291 行），呼叫 `super.invalidateCaps()` 與 `super.reviveCaps()` 使父類別 `GCEnergyBlockEntity` 失效並重建側向電力 `LazyOptional`。

---

## 三、不確定之處

- 依題目限制未執行 Gradle 編譯或跑測試，所有行為正確性皆係透過靜態對讀 `original/` 與 `port/` 程式碼推斷，尚未經實際編譯與測試驗證。
- `original/` 目錄未提供 `IMachineSides.java` 原始檔案；`inputFace` 的 `0=LEFT, 1=RIGHT, 2=REAR, 3=TOP, 4=BOTTOM` 順序係綜合 `TileEntityLaserTurret.java:553-567,676-678` 與 `port/LaserTurretBlockEntity.java:93-102,231` 註解推導確認。
- `EnergyCapabilityHelper`、`EnergySideConfig`、`EnergyConnection` 實作及相關測試類別未包含於目前工作區中，假定 `GCEnergyBlockEntity` 的 `invalidateCaps()` / `reviveCaps()` 與 `EnergyCapabilityHelper.forConnection` 如 `GCEnergyBlockEntity.java` 所示運作。
