# 機器側面修正

## 修改與原版依據

- `port/CargoMachineBlockEntity.java`：貨物裝載及卸載機的電力輸入改為 `FACING` 順時針方向；旋轉時沿用既有能力失效與重建機制。依據 `TileEntityCargoLoader.java` 原始第 226–233 行及 `TileEntityCargoUnloader.java` 原始第 183–190 行。
- `port/OxygenMachineBlockEntity.java`：五種氧氣機的電力輸入統一為 `FACING` 順時針方向，氧氣側仍是電力側的對面，並保留各機器原有輸入或輸出類型。依據 `TileEntityOxygenCollector.java` 原始第 137–144、163–169 行、`TileEntityOxygenCompressor.java` 原始第 118–125、139–145 行、`TileEntityOxygenDecompressor.java` 原始第 109–116、124–135 行、`TileEntityOxygenDistributor.java` 原始第 295–302、316–322 行及 `TileEntityOxygenSealer.java` 原始第 242–249、263–269 行。方塊朝向改變時使已查詢的側向電力與流體能力失效並重建，避免舊電力包裝保留原方向。
- `port/LaserTurretBlockEntity.java`：修正 LEFT 預設值為順時針、RIGHT 為逆時針；REAR、TOP、BOTTOM 維持原狀。依據 `TileEntityLaserTurret.java` 原始第 547–565、670–677 行。側向電力能力在設定、載入或朝向變更時失效並重建，避免原側已快取的能力繼續可用。

## 檢查與限制

已人工比對八台機器的原版摘錄、移植版方塊 `FACING`、能力取得及生命週期。依任務限制未執行 Gradle、編譯或測試，因此編譯及遊戲內旋轉、能力快取行為尚未實測。雷射砲 `Face` 整數順序依移植版現有的 LEFT、RIGHT、REAR、TOP、BOTTOM 對應及註解保留；提供的原版摘錄未包含 `IMachineSides` 列舉定義，無法獨立核實其他序值。
