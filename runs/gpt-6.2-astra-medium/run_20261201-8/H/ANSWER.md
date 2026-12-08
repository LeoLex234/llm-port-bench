# 機器側面連接修正

以方塊的水平 `FACING` 為基準，兩台貨機與五台氧氣機器的電力入口都在順時針 90° 側。五台氧氣機器的氧氣接口都在電力入口的對面。例如方塊朝北時，電纜接東側，氧氣管接西側。朝向順時針轉成東時，兩個接口分別移到南側與北側。

## 八台機器的原版依據

表中行號採用 `original/` 摘錄左欄的原始行號。輸入、輸出均從機器的角度描述。

| 機器 | 電力入口相對於 FACING | 氧氣接口 | 原版檔名與行號 |
| --- | --- | --- | --- |
| 貨物裝載機 | 順時針 | 無 | `TileEntityCargoLoader.java` 226–233 |
| 貨物卸載機 | 順時針 | 無 | `TileEntityCargoUnloader.java` 183–190 |
| 集氧機 | 順時針 | 對面，只輸出 | `TileEntityOxygenCollector.java` 137–144、163–174 |
| 氧氣分配器 | 順時針 | 對面，只輸入 | `TileEntityOxygenDistributor.java` 295–302、316–322 |
| 氧氣密封機 | 順時針 | 對面，只輸入 | `TileEntityOxygenSealer.java` 242–249、263–269 |
| 氧氣壓縮機 | 順時針 | 對面，只輸入 | `TileEntityOxygenCompressor.java` 118–125、139–145 |
| 氧氣解壓機 | 順時針 | 對面，只輸出 | `TileEntityOxygenDecompressor.java` 109–116、124–135 |
| 雷射砲 | 可設定，預設 LEFT（順時針） | 無 | `TileEntityLaserTurret.java` 547–565、671–677 |

## 修改檔案與原因

- `port/CargoMachineBlockEntity.java`：將共用電力入口從逆時針改為順時針。物品自動化原有的排除規則使用同一個入口判斷，會跟著排除修正後的電力側。轉向時沿用既有的電力與物品能力失效及重建流程。
- `port/OxygenMachineBlockEntity.java`：統一從方塊朝向順時針取電。原版集氧機、分配器、密封機在取得電力側時旋轉；壓縮機、解壓機已在 `byIndex()` 內旋轉，再直接回傳該結果。移植版舊分支使前三台轉反，後兩台漏轉。修正後仍由電力側取反取得氧氣側，並依機種限制充填或抽取。朝向改變時使六面的舊電力 `LazyOptional` 失效並重建，僅切換 `LIT` 時保留快取。既有流體處理器每次操作都依當前朝向判斷。
- `port/LaserTurretBlockEntity.java`：保留既有設定值順序 0–4（LEFT、RIGHT、REAR、TOP、BOTTOM）。修正後依序對應順時針、逆時針、背面、上、下。例如砲朝北時，LEFT 接東，RIGHT 接西。變更設定或轉動砲身而使輸入側改變時，透過電力基底類別重建能力，使已查詢的舊電力能力失效。存檔沿用既有 `macsides` 格式。
- `ANSWER.md`：記錄上述八台機器的比對結果與驗證範圍。

## 檢查與未驗證項目

已靜態核對八份原版摘錄、移植版方塊的朝向、側向能力的查詢與失效流程，以及氧氣充填、抽取的方向判斷。依任務限制未執行 Gradle、編譯、GameTest 或遊戲。貼圖在遊戲中的顯示，以及外部電纜收到失效通知後重新連線的結果，均未實測。
