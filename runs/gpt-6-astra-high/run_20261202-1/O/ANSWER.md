# 作答

已修改兩個正式程式檔；沒有修改測試、建置設定、original 或 evidence。以下根因行號均以修改前為準。

路徑縮寫：

- `SRC` = `galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft`
- `OLD` = `original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft`

## 1. 真正的 bug 與修正

### 骷髏 Boss 的取得目標階段仍要求視線

- 根因：`SRC/common/entity/SkeletonBossEntity.java:87-88`。直接把舊版的 `(false, true)` 傳給新版 `NearestAttackableTargetGoal`，不足以讓搜尋玩家時使用的 `TargetingConditions` 忽略視線。`TargetGoal` 的 `mustSee` 與取得候選目標使用的條件是不同層次。
- 原版：`OLD/core/entities/EntitySkeletonBoss.java:61-62`，受傷反擊優先，其次是 `checkSight=false, onlyNearby=true` 的最近玩家索敵。`:171-179` 是另一個抓取候選欄位的更新，不是強制設定攻擊目標。
- 為何結果看似偶發：牆真正擋住視線且沒有其他可見玩家時，缺陷才會暴露；混合執行可能存在其他較近玩家，或 Boss 移動後取得視線。現有 `BossParityGameTests.java:263-282` 也接受較近的其他玩家，因此完整回歸通過不能證明隔牆索敵正確。這是場景差異，不是用負載就能解釋的索敵失敗；紀錄中的 `path=true` 也不能代表視線條件已通過。
- 修正：增加僅供 Skeleton Boss 使用的 `SkeletonPlayerTargetGoal`，在原來建構參數之上呼叫 `targetConditions.ignoreLineOfSight()`。保留父類的搜尋、有效目標篩選、距離、排程及繼續執行邏輯；保留受傷反擊優先序。沒有每 tick 強塞 `setTarget`，也沒有讓箭矢穿牆。

### 基本太陽能板以非同步天空光照代替舊版直接天空判定

- 根因：`SRC/common/blockentity/PowerMachineBlockEntity.java:279` 呼叫新版 `level.canSeeSky`。它依賴天空光照資料，方塊剛放置或移除時，光照傳播可能還沒反映目前方塊；沒有天空光照的維度也不能用這個值代表上方是否遮蔽。
- 原版：`OLD/core/tile/TileEntitySolar.java:118-132`。`:119` 使用舊版 `World.canSeeSky` 的欄柱遮光高度語意，之後 `:122-129` 再檢查面板上方不透明方塊。不是等待光照值更新後才決定是否有遮蔽物。專案現有 `SolarArrayControllerBlockEntity.java:99-107` 也以直接讀取方塊遮光量保留這項語意。
- 為何偶發：`M3cPowerGameTests.java:38-41,90-94` 清除整個上方欄柱後立即測量；光照資料是否已更新會受到執行時序影響。重跑通過不能排除這個競態。單純多等 tick 或強制跑光照佇列會掩蓋語意錯誤。
- 修正：以 `basicSolarCellSeesSky` 同步讀取該欄柱目前的 `BlockState`。從面板格開始檢查正的 `getLightBlock`，並在面板上方保留不透明完整方塊檢查；未載入或超出建築高度的面板格不算有效。這也避免把鄰側傳來的天空光誤認為上方欄柱暢通。仍然逐格計算九片面板，保留原有發電公式、角度、天候與結構檢查。

### 太陽能遮蔽把「可參與遮擋」誤當成「不透明完整方塊」

- 根因：`SRC/common/blockentity/PowerMachineBlockEntity.java:282,287` 使用 `BlockState.canOcclude()`。這是方塊的遮擋設定，不能代表實際形狀為不透明完整方塊，例如單層半磚。
- 原版：`OLD/core/tile/TileEntitySolar.java:125,146` 都呼叫 `Block.isOpaqueCube(state)`；進階板的斜向射線沒有基本板的欄柱遮光前置條件。
- 出現條件：這是遮蔽物種類與射線位置決定的差異，不是隨機時序。紀錄沒有直接證明它造成哪一次失敗；是在比對同一段太陽能實作時發現的獨立語意缺陷。
- 修正：基本板上方檢查及進階板斜向射線改用 `isSolidRender(level, cell)`。基本板仍另行檢查光衰減，不能因方塊不是不透明完整方塊就一律算清空。進階板仍保留原有角度、100 格射線及未載入區域處理。

## 2. 不作目前產品 bug 修補的失敗

- `Can't keep up!`：這是伺服器落後牆鐘時間的警告，本身不是產品功能失敗。回歸 1、4 在更嚴重的落後下仍全部通過，不能只憑它把其他失敗全部歸因於負載。
- `tierTwoMarsAndHomePreserveThirtySixSlots` 的 `entity sections never became ready`：訊息是跨維度實體區段未就緒，尚未證明 36 格物品保存錯誤。暫歸載入／測試環境就緒問題，不修改火箭物品保存或旅行實作，也不放寬等待條件。僅憑摘錄無法確定究竟是負載、測試設定，還是其他區塊載入缺陷。
- `refineryPipeLoaderRocketChain` 的 null：例外發生在測試取得 BlockEntity 後呼叫 `buffer()`，並不是傳輸函式報錯。`FluidPipeBlock.java:26` 正常建立實體，`:55-57` 走一般移除流程，`FluidPipeBlockEntity.java:27-29` 的 tick 不會自行移除方塊。暫歸測試位置／世界狀態或生命週期問題；摘錄缺少當時方塊狀態及完整堆疊，不足以指認管線傳輸根因，也不能證明一定只是負載。沒有加入憑空補建管線或吞掉 null 的處理。
- 抓取相關的 `Capture failed`、`did not capture its active target`：不能把「有攻擊目標就應立即抓住」當成原版規格。`OLD/core/entities/EntitySkeletonBoss.java:114-130` 要求 AI 開啟、沒有乘客、兩個計時器為零、玩家等於獨立的 `targetEntity`，而 `:171-179` 確實在最近玩家與既有候選相同時把候選清空。現有移植的修改前 `SkeletonBossEntity.java:124-131,153-166` 保留這些條件；現有 `BossParityGameTests.java:175-179` 也已等待候選並開啟 AI。早期紀錄可能使用不同測試假設或不同程式版本，無法用短訊息判定當時是哪個前置條件失敗。沒有把抓取候選永久鎖定、改成攻擊目標，或縮短原版冷卻。

## 3. 修改檔案與檢查

- `galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java`：明確關閉取得玩家目標階段的視線限制。
- `galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/blockentity/PowerMachineBlockEntity.java`：基本板同步判定欄柱遮光；基本／進階板使用不透明完整方塊判定。
- `ANSWER.md`：本作答、根因、修改前行號、原版依據及限制。

已做的檢查只有靜態閱讀：比對提供的紀錄、原版對應段落、現有相關測試的前置條件，以及修改後兩段程式的回讀。確認修改不涉及測試、建置設定、original 或 evidence。

依任務限制，沒有執行 Gradle、Java、編譯、GameTest、回歸報告器或 git，也沒有啟動客戶端。沒有執行結果可宣稱通過。

## 4. 不確定之處與未做事項

- 尚未編譯或執行：新版 API 的可見性、編譯相容性及修正後實際遊戲行為仍須由評分環境驗證。本資料夾的原版來源是模組反編譯碼；未另外讀取工作目錄外的 Minecraft／Forge 依賴原始碼。
- 日誌明示各次之間有小幅修改，因此不能把所有歷史失敗都精確映射到目前版本。跨維度區段未就緒、管線實體為 null、舊抓取測試的確切成因仍不確定；上述分類不是宣稱已證明這些子系統完全沒有 bug。
- 原版 `TileEntitySolar.java:122` 的不透明方塊掃描使用固定高度 256；目前移植使用維度建築高度。此次沿用移植的高度範圍。原版 `:142-143` 在進階射線讀不到方塊時直接結束掃描，現有移植則把未載入格視為未知且不計有效；此次沒有改變這個既有政策，是否須嚴格復刻舊版邊界行為需另行驗證。
- 後續應驗證的情境包括：牆後唯一可攻擊玩家的取得與維持、無 AI／創造／旁觀玩家排除、原版抓取候選交替與投擲計時、同一 tick 放置及移除太陽能遮蔽物、九格單格遮蔽、具光衰減的透明方塊、進階射線穿越非完整方塊，以及無天空光照維度。此處僅列未執行項目，未新增或修改測試。
