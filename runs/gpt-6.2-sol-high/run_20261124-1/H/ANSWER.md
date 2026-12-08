# 機器側面連接修正

以移植版方塊狀態的 `FACING` 為基準，原版的 `rotateY` 對應 `getClockWise()`，`rotateYCCW` 對應 `getCounterClockWise()`。下表的行號採原版摘錄左欄。

| 機器 | 電力輸入 | 氧氣側面 | 原版依據 |
| --- | --- | --- | --- |
| 貨物裝載機 | `FACING` 順時針一格 | — | `TileEntityCargoLoader.java` 226–234 |
| 貨物卸載機 | `FACING` 順時針一格 | — | `TileEntityCargoUnloader.java` 183–191 |
| 集氧機 | `FACING` 順時針一格 | 電力輸入對面只可輸出 | `TileEntityOxygenCollector.java` 137–145、163–169 |
| 氧氣壓縮機 | `FACING` 順時針一格 | 電力輸入對面只可輸入 | `TileEntityOxygenCompressor.java` 118–126、139–145 |
| 氧氣解壓機 | `FACING` 順時針一格 | 電力輸入對面只可輸出 | `TileEntityOxygenDecompressor.java` 109–116、124–135 |
| 氧氣分配器 | `FACING` 順時針一格 | 電力輸入對面只可輸入 | `TileEntityOxygenDistributor.java` 295–303、316–322 |
| 氧氣密封機 | `FACING` 順時針一格 | 電力輸入對面只可輸入 | `TileEntityOxygenSealer.java` 242–250、263–269 |
| 雷射砲 | `LEFT` 順時針、`RIGHT` 逆時針、`REAR` 背面、`TOP` 上方、`BOTTOM` 下方。預設 `LEFT` | — | `TileEntityLaserTurret.java` 547–565、671–677 |

壓縮機與解壓機的電力方法直接回傳 `byIndex()`，但兩者已在 `byIndex()` 內把原始方塊的 `FACING` 順時針旋轉一格。移植版五種氧氣機共用同一個 `FACING` 定義，五種都需要這一步。雷射砲則沿用移植版既有的 `macsides` 編碼，依序為 `0=LEFT`、`1=RIGHT`、`2=REAR`、`3=TOP`、`4=BOTTOM`，載入時接受的 `5`、`6` 仍走原版方向分支中的預設方向。

## 修改內容

- `port/CargoMachineBlockEntity.java` 修正向外查詢的電力輸入面，物品自動化依原有規則避開該面。轉向時先換上新的電力與物品能力，再讓舊的 `LazyOptional` 失效，供收到通知的呼叫端重新查詢。
- `port/OxygenMachineBlockEntity.java` 統一按 `FACING` 計算電力輸入，保留依機型限制氧氣填入和抽出。主動輸氧也使用同一個氧氣側面。`FACING` 改變時重建側向電力與流體能力，再使舊快取失效。僅變更 `LIT` 時繼續使用現有快取。
- `port/LaserTurretBlockEntity.java` 修正左右方向，沿用現有面編碼與側向電力包裝方式。在有效電力輸入方向改變或重載設定時更新側向 `LazyOptional`，使已快取舊輸入面的呼叫端能重新查詢。
- `ANSWER.md` 記錄原版依據、修改與驗證範圍。

## 靜態檢查與未驗證項目

- 對照三種移植版方塊的 `FACING` 定義、八份原版摘錄、兩份側向電力範例，以及修改後的能力查詢、失效與恢復路徑。以 `FACING=NORTH` 手動核對固定機器的東側電力輸入、氧氣機的西側氧氣口，以及雷射砲 `LEFT` 朝東、`RIGHT` 朝西。固定機器轉為 `FACING=EAST` 時，電力輸入改到南側，氧氣口改到北側。
- 題目未附 `IMachineSides.java` 原文，因此 Face 序號依移植版既有的 `macsides` 讀寫和註解沿用。方向與預設面則已對照雷射砲原版摘錄。
- 依要求未執行 Gradle、編譯、測試或啟動遊戲。實際電纜與氧氣管在轉向後的重新連接仍待遊戲環境驗證。
