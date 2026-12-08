# 機器側面連接修正

原版以方塊目前的水平 `FACING` 為基準。七台固定輸入機器的電力側都是從上往下看順時針 90°；例如正面朝北時由東面供電，轉向東後改由南面供電。五台氧氣機器的管線都在電力側的對面，但管線的流向依機種而異。

| 機器 | 原版依據（左欄行號） | 側面行為 |
|---|---|---|
| 貨物裝載機 | TileEntityCargoLoader.java 226–234 | 讀取 FACING，再順時針轉一次取得電力輸入。 |
| 貨物卸載機 | TileEntityCargoUnloader.java 183–191 | 與裝載機相同。 |
| 集氧機 | TileEntityOxygenCollector.java 137–145、163–170 | 電力側順時針，對面只輸出氧氣。 |
| 氧氣壓縮機 | TileEntityOxygenCompressor.java 118–125、140–145 | 取得朝向時已順時針旋轉，電力直接使用該結果；對面只輸入氧氣。 |
| 氧氣解壓機 | TileEntityOxygenDecompressor.java 109–116、124–135 | 與壓縮機使用同一電力側，對面只輸出氧氣。 |
| 氧氣分配器 | TileEntityOxygenDistributor.java 295–302、317–322 | 電力側順時針，對面只輸入氧氣。 |
| 氧氣密封機 | TileEntityOxygenSealer.java 242–249、264–269 | 電力側順時針，對面只輸入氧氣。 |
| 雷射砲 | TileEntityLaserTurret.java 547–549、553–567、671–677 | 只有電力輸入可設定，預設 LEFT。LEFT 順時針、RIGHT 逆時針、REAR 取反向、TOP 朝上、BOTTOM 朝下。 |

## 修改內容

- `port/CargoMachineBlockEntity.java` 將共用電力側從逆時針改為順時針。物品自動化仍排除電力側，旋轉沿用既有的能力失效與重建流程。
- `port/OxygenMachineBlockEntity.java` 直接從 FACING 順時針計算電力側。先前壓縮機與解壓機漏轉一次，其餘三台轉反。氧氣側仍取電力側的對面，沿用各機種的填充與排出條件。方塊轉向時使能力失效並重建，避免已解析的電力包裝器沿用舊方向；只改變亮燈狀態不會觸發重建。
- `port/LaserTurretBlockEntity.java` 修正左右對應，保留既有 Face 編碼順序 0 LEFT、1 RIGHT、2 REAR、3 TOP、4 BOTTOM，以及既有 NBT 格式。朝北時這五個設定依序接受東、西、南、上、下方的電力。變更設定或轉向時使舊能力失效，重新查詢會依目前設定判斷輸入側。

## 檢查與限制

已靜態比對八份原版摘錄、移植版方塊的 FACING、側向能力查詢與快取生命週期。雷射砲 Face 的數值沿用移植版設定與存檔程式；隨題原版摘錄可確認各具名 Face 的方向與預設值，未包含 Face 列舉本身的宣告。依要求未執行 Gradle、編譯、測試或啟動遊戲，實際電纜與管線在旋轉後重新連接的結果尚未實測。
