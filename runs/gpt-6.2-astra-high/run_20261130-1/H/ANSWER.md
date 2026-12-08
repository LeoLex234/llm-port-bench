# 機器側面連接修正

以方塊當前的水平 `FACING` 為基準，從上方俯視，兩台貨物機器與五台氧氣機器都從順時針 90° 的一側受電。五台氧氣機器的氧氣口都在電力輸入的對面。例如機器朝北時，電纜接東側、氧氣管接西側；機器轉向東後，電纜改接南側、氧氣管改接北側。

## 八台機器的原版依據

下表行號取自 `original/` 摘錄左欄。「輸入」及「輸出」以機器為準。前七台的連接側由朝向決定，雷射砲另有電力輸入面設定。

| 機器 | 電力輸入 | 氧氣管線 | 原版檔案與行號 |
|---|---|---|---|
| 貨物裝載機 | 順時針 | 無 | `TileEntityCargoLoader.java` 226–233 |
| 貨物卸載機 | 順時針 | 無 | `TileEntityCargoUnloader.java` 183–190 |
| 集氧機 | 順時針 | 對面只輸出 | `TileEntityOxygenCollector.java` 137–144、163–174 |
| 氧氣壓縮機 | 順時針 | 對面只輸入 | `TileEntityOxygenCompressor.java` 118–125、139–145 |
| 氧氣解壓機 | 順時針 | 對面只輸出 | `TileEntityOxygenDecompressor.java` 109–116、124–135、149–150 |
| 氧氣分配器 | 順時針 | 對面只輸入 | `TileEntityOxygenDistributor.java` 295–302、316–322 |
| 氧氣密封機 | 順時針 | 對面只輸入 | `TileEntityOxygenSealer.java` 242–249、263–269 |
| 雷射砲 | 可設定，預設 LEFT | 無 | `TileEntityLaserTurret.java` 547–565、671–677 |

壓縮機與解壓機容易漏算一個轉向。原版兩者的 `getElectricInputDirection()` 直接傳回 `byIndex()`，但讀取方塊 `FACING` 時已呼叫 `func_176746_e()`。其餘五台固定輸入側的機器則在取得 `byIndex()` 後才呼叫同一個旋轉方法。兩條路徑都只順時針轉一次。

## 修改檔案與原因

- `port/CargoMachineBlockEntity.java` 將裝載機及卸載機共用的電力側從逆時針改為順時針。物品自動化沿用「排除電力側」的判斷。旋轉時既有程式會使舊電力與物品能力失效，重新查詢即可取得新側面。
- `port/OxygenMachineBlockEntity.java` 修正原先三台逆時針、兩台直接使用正面的電力判斷。氧氣側繼續取電力側的對面，保留表中的填充與排出規則。原先每一側的電力能力在首次解析時就固定為可輸入或關閉；修改後，每次查詢收電權限、模擬或實際收電時都讀取當前朝向。因此即使電纜已快取該側的處理器，旋轉後也會遵守新方向。流體處理器原本就會在每次操作時核對側面。
- `port/LaserTurretBlockEntity.java` 修正左右對調。沿用存檔的 `Face` 順序，0 LEFT 為順時針、1 RIGHT 為逆時針、2 REAR 為背面、3 TOP 為上、4 BOTTOM 為下。原版只開放設定 `ELECTRIC_IN`，預設與方向判斷的 fallback 都是 LEFT。換面或旋轉使輸入方向改變時，舊的側向電力 `LazyOptional` 會失效。載入存檔與恢復能力時會重新取得基底類別的輸入處理器。
- `ANSWER.md` 記錄逐機比對、修正與驗證範圍。

## 檢查與未驗證項目

已靜態對照八份原版摘錄、移植版方塊的 `FACING` 與能力查詢路徑，並核對氧氣主動輸出使用的鄰格方向、雷射砲側面存檔及旋轉後的快取處理。依題意未執行 Gradle、編譯、GameTest 或啟動遊戲。實際電纜充電、管線傳輸與貼圖對位尚未在遊戲中驗證。
