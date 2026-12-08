已完成指定三個 Java 檔案的修正。本次僅以題目提供的原版摘錄與移植版程式碼進行靜態對照，未執行 Gradle、編譯、GameTest、回歸測試或遊戲。

修改檔案：

- port/CargoMachineBlockEntity.java：修正裝載／卸載機電力輸入為 FACING 順時針側；加入按世界方向綁定的電力介面，每次操作重新判斷方向，並納入既有旋轉及能力失效／恢復流程。
- port/OxygenMachineBlockEntity.java：五種機器的電力輸入統一為 FACING 順時針側；氧氣側仍為電力側的反面。將首次解析時固定方向的電力包裝改為每次操作檢查目前方向。
- port/LaserTurretBlockEntity.java：修正 LEFT／RIGHT 的順、逆時針對應；側面電力介面每次操作檢查目前朝向與 inputFace，避免先前取得的介面繞過新設定；新增介面納入 invalidateCaps／reviveCaps。
- ANSWER.md：記錄依據、修改與驗證限制。

原版依據如下。所有原版行號均引用 original/ 摘錄的左欄；F 表示移植版方塊的 FACING，CW 表示順時針，CCW 表示逆時針。

| 機器 | 電力輸入 | 氧氣連接 | 原版檔名及行號 |
| --- | --- | --- | --- |
| 貨物裝載機 | CW(F) | 本題摘錄無氧氣介面 | TileEntityCargoLoader.java:226–234 |
| 貨物卸載機 | CW(F) | 本題摘錄無氧氣介面 | TileEntityCargoUnloader.java:183–191 |
| 集氧機 | CW(F) | CCW(F) 輸出；無輸入 | TileEntityOxygenCollector.java:137–145、163–170 |
| 氧氣壓縮機 | CW(F) | CCW(F) 輸入；無輸出 | TileEntityOxygenCompressor.java:118–126、139–146 |
| 氧氣解壓機 | CW(F) | CCW(F) 輸出；無輸入 | TileEntityOxygenDecompressor.java:109–117、124–136 |
| 氧氣分配器 | CW(F) | CCW(F) 輸入；無輸出 | TileEntityOxygenDistributor.java:295–303、316–323 |
| 氧氣密封機 | CW(F) | CCW(F) 輸入；無輸出 | TileEntityOxygenSealer.java:242–250、263–270 |
| 雷射砲 | LEFT = CW(F)、RIGHT = CCW(F)、REAR = opposite(F)、TOP = UP、BOTTOM = DOWN | 本題摘錄無氧氣介面 | TileEntityLaserTurret.java:547–567、671–678 |

問題原因：

1. 貨物機與集氧／分配／密封機把原版 rotateY 錯譯為逆時針。原版壓縮／解壓機雖然直接回傳 byIndex()，但其 byIndex() 內已對方塊 FACING 做 rotateY；移植版直接使用 FACING 同樣少了一次旋轉。
2. OxygenMachineBlock.java:54–60 的放置與旋轉沒有依機種補償這個差異；因此五種機器應一致使用 getClockWise()。氧氣側既然取電力側反面，也會隨之修正。
3. 氧氣機先前以 LazyOptional 包住 EnergyCapabilityHelper.forConnection，方向條件只在首次解析供應器時求值；解析後保留固定 INPUT／NONE，旋轉不會更新該介面。新 SidedEnergyStorage 在 canReceive／receiveEnergy 操作時讀取目前 BlockState，既有的 SidedOxygenHandler 原本就動態判斷方向，予以保留。
4. 貨物機先前直接交出原始儲能物件；雷射砲只在 getCapability 時篩選方向，基底對每側提供固定 INPUT 介面。呼叫端若保留已解析的物件，僅使 LazyOptional 失效或重新查詢不足以限制舊物件。新增世界方向包裝，使保留的舊電力物件也必須通過目前方向檢查。
5. 雷射砲原版明定 RIGHT 為 rotateYCCW、LEFT 及 default 為 rotateY，移植版左右相反。保留既有 inputFace 編碼 0=LEFT、1=RIGHT、2=REAR、3=TOP、4=BOTTOM，以及預設 0、macsides 的 ts/cf 儲存方式與其他值走 default 的行為。原版只列 ELECTRIC_IN 可設定，預設 LEFT（TileEntityLaserTurret.java:671–678）。

保留的行為：

- 集氧機、解壓機只輸出氧氣；壓縮機、分配器、密封機只輸入氧氣。原有氧氣種類檢查、兩種 drain 多載及 simulate 參數傳遞不變。
- 電力側介面只允許輸入，extractEnergy 回傳 0、canExtract 回傳 false；容量、傳輸上限及內部耗能仍由既有儲能實作處理。
- side=null 的電力與氧氣能力維持原有處理，未將內部未指定側面存取誤套用為外部側面限制。
- 貨物機的電力側不提供物品自動化，其槽位與裝卸規則不變；雷射砲 REAR／TOP／BOTTOM 及其他戰鬥、所有權邏輯不變。
- GCEnergyBlockEntity.java 與 Phase4EnergyStorageBlockEntity.java 僅用於對照側向能力，不作修改。原版檔案與方塊類別均未修改。

完成的檢查僅為人工靜態檢閱：

- 對照八台機器摘錄、移植版 FACING 與方向轉換。
- 手動核對方向表：F=NORTH 時電力 EAST、氧氣 WEST；F=EAST 時電力 SOUTH、氧氣 NORTH；F=SOUTH 時電力 WEST、氧氣 EAST；F=WEST 時電力 NORTH、氧氣 SOUTH。雷射砲 LEFT／RIGHT 對應此表的電力／氧氣方向，REAR 為 F 反面，TOP／BOTTOM 固定上下。
- 回讀修改後的來源片段，檢閱匯入、介面方法、方向判斷、simulate 委派及能力失效／恢復路徑；確認氧氣流向的機種分組未改動。
- 靜態追蹤旋轉後保留介面的路徑：電力包裝重新讀取方向，氧氣 fill／drain 重新呼叫 canFill／canDrain；雷射砲包裝同時重新讀取 inputFace。

尚未做或不確定之處：

- 依本次要求，沒有任何編譯或執行期測試結果，不能聲稱通過 Forge／GameTest 或實際電纜連接驗證。四種朝向、旋轉前已解析的介面、雷射砲切換側面、NBT 載入與能力恢復仍需在完整專案中驗證。
- 題目未附 IMachineSides.java 的 Face 宣告，因此完整 enum ordinal 順序無法獨立核驗。本次依移植版既有 0–4 對應、其序列化註解及原版具名 switch 修正左右方向，不另改 NBT 編碼或設定值範圍。
- 題目未附完整儲能輔助類別及實際材質資源；本次依原版方向實作與現有介面用法修正，未進行材質呈現、第三方電纜重新發現連接或遊戲內驗證。
