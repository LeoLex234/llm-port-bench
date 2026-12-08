# 作答紀錄

## 修改檔案

- `galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java`：修正骷髏首領的玩家候選目標篩選。
- `ANSWER.md`：記錄判定、原版依據、修改方式與驗證限制。

以下產品原始碼行號均以修改前為準；未修改測試、建置檔、original 或 evidence。

## 確認的 bug：骷髏首領的目標條件未完整移植

根因在 `galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java:87-88`。
原本直接建立 `NearestAttackableTargetGoal<>(this, Player.class, false, true)`，將 1.12.2 的兩個布林參數原樣帶入，卻沒有處理 1.20.1 候選搜尋使用的獨立 `TargetingConditions`：

1. `mustSee=false` 不會自動取消候選條件本身的視線檢查。尚未取得目標時，隔牆玩家先被篩掉，無法進入後續目標保持與遠程攻擊流程。
2. 玩家候選搜尋也需要套用 `TargetGoal.canAttack` 才會執行 `mustReach` 的可達性檢查；只停用視線會漏掉原版 `onlyNearby=true` 的限制。這是同一處目標條件移植的另一面，並非日誌另行證明的失敗。

原版依據：`original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java:61-62`，受傷反擊優先，玩家目標使用 `checkSight=false, onlyNearby=true`。

為何看似偶發：聚焦 A 至 G 都出現隔牆鎖定失敗，不能用伺服器負載概括解釋。完整回歸與聚焦執行的玩家、地形及先前目標狀態不同；可見的其他玩家、移動後繞出遮蔽物或受傷反擊，都可能掩蓋「首次搜尋隔牆玩家」的問題。現有測試也明確接受較近的其他測試玩家（`BossParityGameTests.java:263-281`）。因此完整回歸通過不代表這條路徑正確。日誌亦註明各次程式略有變動，不能將各次結果當作嚴格控制的重現實驗。

修法：新增僅供骷髏首領使用的私有 `SkeletonPlayerTargetGoal`：

- 保持原本優先序、搜尋機率、目標類型及 `false, true` 設定。
- 對候選條件呼叫 `ignoreLineOfSight()`。
- 候選 selector 經由 `canAttack` 保留可達性與活動範圍檢查；傳入安裝 selector 前複製的條件，避免 selector 遞迴呼叫自身。
- 保留 combat 條件對玩家資格、距離及可攻擊性的過濾。

沒有強制 `setTarget`、修改箭矢視線規則、改動其他首領、加快 AI 或加入測試情境特例。

## 不判定為目前產品 bug 的失敗

### 太陽能板：Nine clear cells

`galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/gametest/M3cPowerGameTests.java:90-94` 在清除遮蔽後立即測量；`clearColumn`（38-41）只寫入空氣，沒有等天空光照更新。產品的 `PowerMachineBlockEntity.java:272-291` 先查 `level.canSeeSky`，再逐格查遮蔽。原版 `original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/tile/TileEntitySolar.java:118-133` 同樣先查天空再掃描不透明方塊。

判定為光照更新時序的環境嫌疑，不刪除天空檢查來讓即時斷言通過。單次失敗與負載警告不足以證明確切因果；未取得當時的光照值。

### 火星往返：Mars pad entity sections never became ready

`galaxyspace/src/main/java/dev/galacticraftlegacy/galaxyspace/gametest/Phase20RocketTravelGameTests.java:378-389` 等待 entity-ticking 與 entity-loaded，並在第 90 tick 前提早失敗。該處是 FakePlayer 與非同步區塊準備的測試前置條件，尚未執行回程；訊息不是 36 格物品遺失的斷言。判定為環境準備逾時，不修改貨物或傳送邏輯。

### 管線鏈：取得 FluidPipeBlockEntity 為 null

`galaxyspace/src/main/java/dev/galacticraftlegacy/galaxyspace/gametest/M2MoonProgressionGameTests.java:497-507` 放置管線後，延遲 650 tick 再直接解參照方塊實體。失敗發生在測試讀取，尚未到燃料守恆斷言。`FluidPipeBlock.java:26,55-57,74` 正常建立方塊實體，僅方塊替換時移除，鄰居更新保留管線方塊；檢索 `FluidPipeBlockEntity.java` 未發現自行破壞或替換方塊的路徑。

目前較像場地被其他活動改變或區塊狀態干擾，沒有足夠證據判為流體輸送 bug。未以 null 時視為零、重建管線或縮短延遲掩蓋問題。確切消失原因仍未證實。

### 抓取與拋出：Capture failed／did not capture its active target

原版 `original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java:114-130,171-179` 使用獨立的最近玩家抓取候選，且同一玩家仍為最近者時會清空候選。因此候選交替有值／為空是原版行為，並不等於攻擊目標；不能為了抓取測試而改成每 tick 固定鎖定。

目前 `SkeletonBossEntity.java:124-132,153-166` 保留候選、AI、死亡及計時器門檻；現有 `BossParityGameTests.java:175-179` 與 `Phase15GameTests.java:139-142` 已等待候選。歷史紀錄沒提供失敗時的候選、生命、乘客、計時器與其他玩家狀態，不能證明目前這些條件有錯。共享玩家／傷害干擾或舊版測試時序均是可能原因，但不是已確認事實。這兩項暫不列為需修改的產品 bug，也不宣稱目標條件修正必然解決它們。

## 檢查與未執行項目

- 做了指定範圍的原始碼閱讀、原版行為對照，以及修改後區段回讀。
- 比對本次編輯前後內容，確認產品修改僅為目標 goal 註冊及新增私有 goal；抓取、拋出、射箭與其他程式內容保留。
- 依要求未執行 Gradle、Java、編譯、GameTest、回歸報表或 git；未產生新的測試結果。此處的檢查均為靜態檢閱，不能稱作測試通過。

## 不確定之處

- 本次未編譯；工作範圍內未提供 Minecraft／Forge 的依賴原始碼，因此沒有以本機依賴來源再次核對目標 AI API。實際編譯與行為仍須由評分測試驗證。
- 隔牆但可繞行、完全不可達、創造／旁觀玩家、受傷反擊，以及多玩家選擇，皆尚未實際執行驗證。
- 太陽能、管線及抓取失敗缺少當時狀態快照；以上環境解釋有推論成分，不表示已排除所有其他 bug。
- 未還原每次歷史版本，也未改動與這次失敗無直接證據關聯的其他移植差異。
