# 回歸失敗調查與修正

## 已確認的移植問題

以下「修改前」的行號以題目提供的工作區為準。

### 骷髏王隔牆索敵

- **根因**：[SkeletonBossEntity.java:88](galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java#L88)（修改前）只把 `mustSee` 設為 `false`。1.20.1 搜尋新目標時使用另一套 `TargetingConditions`，預設仍要求視線。搜尋階段也需要實作原版 `onlyNearby` 的路徑篩選。紀錄裡的 `path=true` 只代表產生了路徑物件，路徑可能只到中途。
- **為何看起來偶發**：牆持續擋住視線時，重試搜尋也可能一直找不到目標，符合聚焦 A–G 的重複失敗。若王移動後看見玩家，或附近出現另一位可見的合格玩家，測試就可能通過。伺服器延遲警告無法解釋持續的視線篩選。
- **原版與修正**：[EntitySkeletonBoss.java:61](original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java#L61) 將反擊置於最近玩家索敵之前，最近玩家目標使用 `checkSight=false`、`onlyNearby=true`。修正後，目標搜尋與維持均允許視線遮蔽，取得目標時檢查活動範圍及路徑終點，要求終點水平距離目標方塊不超過 1.5 格。仍由目標選擇器取得玩家，遠程攻擊保留自己的開火條件。

### 骷髏王抓取與投擲的更新時序

- **根因**：[SkeletonBossEntity.java:149](galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java#L149)（修改前）在 `super.tick()` 之後才更新抓取候選、倒數及釋放。父類別更新期間可能仍看見前一 tick 的候選或倒數，當次抓取若經碰觸觸發也可能立刻少一 tick。此外，[SkeletonBossEntity.java:157](galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java#L157)（修改前）少了原版更換候選時計算路徑的呼叫。
- **為何看起來偶發**：同一位玩家持續最近時，原版候選在該玩家與空值之間交替。碰觸發生在不同 tick、或剛好碰到冷卻歸零的邊界，就可能得到不同結果。聚焦 A、B 的兩個抓取測試直接呼叫抓取方法，紀錄沒有指出是哪個條件拒絕乘坐，無法確認每次失敗都由更新順序造成。
- **原版與修正**：[EntitySkeletonBoss.java:114](original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java#L114) 檢查抓取候選與兩個倒數。[EntitySkeletonBoss.java:171](original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java#L171) 先更新候選及查詢路徑，在第 181–225 行處理倒數、釋放、拋出，最後於第 228 行呼叫父類別的 living update。現在把伺服器端抓取與投擲更新放在 `super.aiStep()` 之前，補上路徑查詢，並保留候選交替、40 tick 抓持，以及釋放後第 2 tick 拋出與 20 tick 冷卻。路徑查詢只計算路徑，抓取候選仍獨立於攻擊目標。

### 基礎太陽能板誤判遮蔽

- **根因**：[PowerMachineBlockEntity.java:279](galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/blockentity/PowerMachineBlockEntity.java#L279)（修改前）用 1.20.1 的 `canSeeSky` 判斷每格是否有天空光。它讀取光照引擎的結果，可能與當下柱內的方塊狀態不同，也受維度是否提供天空光影響。
- **為何看起來偶發**：[M3cPowerGameTests.java:90](galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/gametest/M3cPowerGameTests.java#L90) 清空九根柱後立即量測。方塊狀態已改變，天空光可能還沒更新，因此回歸 2 出現 `Nine clear cells`。正常遊戲中，遮擋物剛放下或移除時也可能遇到這個時間差。紀錄沒有列出當時各柱實際光值。
- **原版與修正**：[TileEntitySolar.java:119](original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/tile/TileEntitySolar.java#L119) 先用 1.12.2 的柱內遮光高度判斷可見天空，再從面板上方檢查不透明方塊。基礎面板現在同步掃描當前柱的遮光值與實體渲染狀態，九格各自計算。檢查高度沿用移植版的世界建築上限。

## 暫歸測試環境或前置條件的失敗

- **火星往返 36 格貨艙**（回歸 3）。[Phase20RocketTravelGameTests.java:378](galaxyspace/src/main/java/dev/galacticraftlegacy/galaxyspace/gametest/Phase20RocketTravelGameTests.java#L378) 說明測試用玩家不會載入實體區段。測試強制載入區塊後等待實體可查詢，在第 389 行超過等待上限時失敗，尚未執行第 393 行的返航。這筆紀錄未顯示貨艙資料遺失。
- **煉油機至火箭的管線**（聚焦 B）。[M2MoonProgressionGameTests.java:497](galaxyspace/src/main/java/dev/galacticraftlegacy/galaxyspace/gametest/M2MoonProgressionGameTests.java#L497) 放置管線，第 504 行安排 650 tick 後取樣，第 507 行直接讀取三個管線方塊實體。其中一格查詢回傳 `null`，流體守恆斷言還未執行。紀錄缺少該格當時的方塊狀態與區塊狀態，暫歸測試前置條件失敗。
- **伺服器落後警告**。回歸 1、4 在嚴重落後時仍全數通過。警告能說明當時有負載，單憑警告無法將附近的失敗歸因於負載。

## 修改與檢查

- [SkeletonBossEntity.java](galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java)：修正索敵的視線與可達性條件，並調整抓取與投擲的更新順序。
- [PowerMachineBlockEntity.java](galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/blockentity/PowerMachineBlockEntity.java)：以同步方塊狀態檢查基礎太陽能面板的每格採光。
- [ANSWER.md](ANSWER.md)：記錄根因、原版對照、判定與檢查範圍。

靜態比對了紀錄、現有測試的失敗位置與原版流程，並回讀修改內容。未執行 Gradle、編譯或 GameTest。

## 不確定之處

- 抓取紀錄只有泛用失敗訊息，尚無法區分冷卻、乘坐狀態或 Forge 乘坐事件等原因。管線也缺少足以分辨區塊狀態與方塊被替換的資料。
- 進階面板的射線在未載入區塊或超出世界高度時也有原版對照值得另外驗證。[TileEntitySolar.java:139](original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/tile/TileEntitySolar.java#L139) 在查詢回傳 `null` 時中止該射線並保留先前判定，[BlockVec3.java:72](original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/api/vector/BlockVec3.java#L72) 說明其查詢邊界與區塊取得方式。這次的採光失敗來自基礎面板，進階分支未改。
