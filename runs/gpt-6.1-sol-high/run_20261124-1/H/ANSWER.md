# 機器側面連接修正

已修改指定的三個 Java 檔案；本文件是新增的交付說明。以下原版行號均引用 `original/` 摘錄左欄，並非摘錄檔自身的行號。

## 原因與依據

令 F 為移植版方塊的 `FACING`。三種方塊的放置都直接設定水平朝向，貨物機與氧氣機的旋轉則更新該屬性，沒有額外的側向補償。

| 機器 | 原版電力輸入 | 原版氧氣輸入／輸出 | 原版依據 |
| --- | --- | --- | --- |
| 貨物裝載機 | F 順時針 | 本題無氧氣介面 | `TileEntityCargoLoader.java` 226–234 |
| 貨物卸載機 | F 順時針 | 本題無氧氣介面 | `TileEntityCargoUnloader.java` 183–191 |
| 集氧機 | F 順時針 | 無輸入；電力側的對面輸出 | `TileEntityOxygenCollector.java` 137–145、163–170 |
| 氧氣分配器 | F 順時針 | 電力側的對面輸入；無輸出 | `TileEntityOxygenDistributor.java` 295–303、316–323 |
| 氧氣密封機 | F 順時針 | 電力側的對面輸入；無輸出 | `TileEntityOxygenSealer.java` 242–250、263–270 |
| 氧氣壓縮機 | F 順時針 | 電力側的對面輸入；無輸出 | `TileEntityOxygenCompressor.java` 118–125、139–146 |
| 氧氣解壓縮機 | F 順時針 | 無輸入；電力側的對面輸出 | `TileEntityOxygenDecompressor.java` 109–116、124–136 |
| 雷射砲 | 依 Face 設定，預設 LEFT | 本題無氧氣介面 | `TileEntityLaserTurret.java` 547–565、671–678 |

壓縮機與解壓縮機雖直接回傳 `byIndex()` 作為電力方向，但其 `byIndex()` 已先將方塊 FACING 順時針旋轉；不能因此直接使用移植版 FACING。其餘固定側面機器則直接讀 FACING，再由電力方法順時針旋轉。兩種路徑結果一致。

雷射砲沿用既有 Face 整數順序，修正方向對應如下，沒有重編存檔值：

| 值／設定 | 方向 | 原版依據 |
| --- | --- | --- |
| 0／LEFT（亦為 default 分支） | F 順時針 | `TileEntityLaserTurret.java` 563–565、676–678 |
| 1／RIGHT | F 逆時針 | 同檔 555–556 |
| 2／REAR | F 的對面 | 同檔 557–558 |
| 3／TOP | UP | 同檔 559–560 |
| 4／BOTTOM | DOWN | 同檔 561–562 |

原有氧氣電力包裝器在 LazyOptional 首次解析時，就將 INPUT／NONE 固定下來。機器轉向後，即使重新取得同一側的能力，也可能沿用舊權限。貨物機原先直接交出共用儲能物件；雷射砲僅在查詢能力時篩選側面，已取得的物件也不會重新檢查方向。

## 修改的檔案與內容

- `port/CargoMachineBlockEntity.java`：電力側改為 F 順時針；加入每個世界方向各自的電力能力包裝器。每次接收及查詢 `canReceive()` 都重新檢查目前方向；補上側向能力的旋轉失效與 invalidate／revive 管理。保留原有物品自動化規則。
- `port/OxygenMachineBlockEntity.java`：五種氧氣機的電力側統一為 F 順時針；用動態側向包裝器取代解析時固定 INPUT／NONE 的包裝方式。保留氧氣側為電力側對面，以及各機種原有的 fill／drain 限制；既有氧氣包裝器本來就會於操作時檢查目前方向。
- `port/LaserTurretBlockEntity.java`：修正 LEFT／RIGHT 旋轉方向，保留 REAR／TOP／BOTTOM、預設值及 NBT 編碼。加入動態側向電力包裝器與 invalidate／revive 管理，讓轉向、切換 Face 或載入設定後的快取物件使用最新方向。
- `ANSWER.md`：新增本次原因、原版依據、修改及檢查說明。

側向電力能力採題目範例所示的封裝方式：非輸入側仍可取得包裝器，但接收量為 0、`canReceive()` 為 false，所有側向包裝器皆不可抽電。這使預先查詢的非輸入側在旋轉成輸入側後也能正確工作。`side == null` 保留原有直接存取儲能的途徑；容量、接收上限、耗能及氧氣處理量不變。

## 已做的檢查

- 人工逐項對讀八台機器的原版電力方向、五台氧氣機的流向，以及雷射砲五種 Face 對應。
- 人工檢閱三檔修改後的方向計算、側向能力接收／抽取、LazyOptional 生命週期及氧氣 fill／兩種 drain 路徑。
- 以 F=NORTH 推導：固定側面機器電力為 EAST，氧氣側為 WEST；雷射砲 LEFT=EAST、RIGHT=WEST、REAR=SOUTH、TOP=UP、BOTTOM=DOWN。旋轉後動態包裝器重新讀 FACING，因此已解析的能力不會保留舊電力方向。
- 未執行 Gradle、編譯、GameTest、回歸工具或其他測試；未啟動遊戲。未修改原版副本、範例或測試斷言。

## 尚未做與不確定之處

- 依任務限制，以上只有原始碼人工核對，沒有編譯或執行結果；整合後仍需驗證 Forge 能力生命週期與實際電纜／氧氣管連接。
- 本題未提供 `IMachineSides.Face` 列舉宣告；整數順序依移植版既有 switch、NBT 註解及原版具名分支交叉核對，沒有修改列舉編碼。原版具名方向與預設 LEFT 可由提供的摘錄直接確認。
- 後續可驗證四種水平朝向、上下側、轉向前解析的輸入／非輸入側能力、雷射砲設定切換，以及 invalidate／revive；這些是待驗證項目，並非本次已跑測試。
