# 機器側面連接修正

移植版的貨物機、集氧機、氧氣分配器和氧氣密封機原先從 `FACING` 逆時針取電，氧氣壓縮機和解壓機原先直接從 `FACING` 取電。原版八台機器中，前七台的電力輸入都是 `FACING` 順時針一格。雷射砲則依設定選面，移植版原先把左右的旋轉方向對調。

## 原版依據

下表的方向以方塊 `FACING` 為基準，行號取自原版摘錄的左欄。氧氣欄的「對側」指電力輸入面的對側。

| 機器 | 電力輸入 | 氧氣 | 原版檔名及行號 |
| --- | --- | --- | --- |
| 貨物裝載機 | 順時針 | — | `TileEntityCargoLoader.java` 226–233 |
| 貨物卸載機 | 順時針 | — | `TileEntityCargoUnloader.java` 183–190 |
| 集氧機 | 順時針 | 對側輸出 | `TileEntityOxygenCollector.java` 137–144、163–169 |
| 氧氣壓縮機 | 順時針 | 對側輸入 | `TileEntityOxygenCompressor.java` 116–125、139–145 |
| 氧氣解壓機 | 順時針 | 對側輸出 | `TileEntityOxygenDecompressor.java` 107–116、124–135 |
| 氧氣分配器 | 順時針 | 對側輸入 | `TileEntityOxygenDistributor.java` 295–302、316–322 |
| 氧氣密封機 | 順時針 | 對側輸入 | `TileEntityOxygenSealer.java` 242–249、263–269 |
| 雷射砲 | 依設定，預設 LEFT | — | `TileEntityLaserTurret.java` 547–565、671–677 |

壓縮機和解壓機的 `getElectricInputDirection()` 都直接回傳 `byIndex()`，而這兩個 `byIndex()` 已把方塊朝向順時針轉一格。面朝北時，七台機器都從東側取電，五種氧氣機都在西側依機種輸入或輸出氧氣。

雷射砲沿用現有 `Face` 儲存順序。索引 0（LEFT）是順時針，1（RIGHT）是逆時針，2（REAR）是對側，3（TOP）是上方，4（BOTTOM）是下方。原版在 LEFT 與 switch 的預設分支採用同一方向。

## 修改的檔案

- `port/CargoMachineBlockEntity.java` 修正受電面。轉向後先發布新的電力和物品能力，再讓舊能力失效，讓失效監聽器可以立即依新朝向查詢。
- `port/OxygenMachineBlockEntity.java` 統一從 `FACING` 順時針取電，氧氣仍依原版機種分工走電力面的對側，主動輸出也使用同一方向。轉向時重建側向電力與流體能力，並讓舊的 `LazyOptional` 失效。僅更新 `LIT` 時沿用同一組能力。
- `port/LaserTurretBlockEntity.java` 修正左右面的映射。側向電力能力沿用共用能源儲存及側向連接設定，在轉向、變更輸入面或載入資料時更新，並納入能力失效與復原流程。
- `ANSWER.md` 記錄原版依據、修改及檢查範圍。

## 檢查與待驗證

已靜態比對八台原版機器的電力方向、五種氧氣機的輸入與輸出、雷射砲的設定索引，以及移植版的方塊朝向與能力更新流程。依任務限制，未執行 Gradle、編譯、測試或啟動遊戲。實際電纜充電、管線傳輸，以及外部模組收到能力失效通知後的重新連接，仍未經執行驗證。題目附件沒有 `IMachineSides.java` 本體，索引順序依移植版既有存檔註解與映射核對。
