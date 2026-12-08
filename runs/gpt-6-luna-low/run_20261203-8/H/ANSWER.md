# 修正說明

## 原因與依據

- 貨物裝載機與卸載機的原版電力輸入側是方塊朝向順時針旋轉 90 度的方向（`original/TileEntityCargoLoader.java`: 226–233；`original/TileEntityCargoUnloader.java`: 183–190）。移植版 `CargoMachineBlockEntity.electricSide()` 已採用相同的 `getClockWise()` 對應 `func_176746_e`，因此保留既有行為。
- 集氧機、分配器、密封機的電力輸入側均為方塊朝向順時針旋轉 90 度（`original/TileEntityOxygenCollector.java`: 137–144；`original/TileEntityOxygenDistributor.java`: 295–302；`original/TileEntityOxygenSealer.java`: 242–249）。壓縮機與解壓機的原版先將方塊朝向順時針旋轉，再作為 `byIndex()`，所以電力輸入側等於旋轉後方塊朝向（`original/TileEntityOxygenCompressor.java`: 118–125；`original/TileEntityOxygenDecompressor.java`: 109–116）。
- 氧氣側以原版每台機器的氧氣方向為準：壓縮機、分配器、密封機從電力輸入面的反面吸入（壓縮機 139–140、分配器 316–317、密封機 263–264）；集氧機及解壓機向電力輸入面的反面輸出（集氧機 168–169、解壓機 124–135）。
- 雷射砲預設側序為 `LEFT`（`original/TileEntityLaserTurret.java`: 676–677）。原版 `LEFT` 對應朝向順時針旋轉，`RIGHT` 對應逆時針旋轉；雷射砲原版對應方法位於 553–565。

## 修改內容

- `port/OxygenMachineBlockEntity.java`：讓壓縮機與解壓機的電力輸入側使用方塊朝向；依機種限制流體輸入或輸出方向，並改為每次依目前方塊朝向計算，使旋轉後已取得的方向能力仍遵循新朝向。
- `port/LaserTurretBlockEntity.java`：調整設定側 1（`RIGHT`）為朝向逆時針側，與原版 `RIGHT` 對應一致；預設 `LEFT` 及其餘側向映射不變。
- `port/CargoMachineBlockEntity.java`：未修改。其電力方向與原版貨物機器相符，且旋轉時已失效並重建快取能力。

## 檢查與限制

- 以限定範圍讀取 `original/` 中八台機器的側面方法與 `port/` 中方塊朝向／能力程式碼，逐項對照原始摘錄行號。
- 未執行指令型檢查、Gradle、編譯或測試，依題目要求僅作靜態閱讀與修改。
- 不確定之處：本次沒有執行測試確認 Forge FluidHandler 在旋轉前取得的 handler 物件於旋轉後的行為；handler 內保存的是方向，權限檢查則讀取目前方塊狀態。
