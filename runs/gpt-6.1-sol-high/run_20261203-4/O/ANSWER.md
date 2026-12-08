# O 題作答

## 修改檔案

- `galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java`
- `ANSWER.md`

只修改正式程式與本說明，未修改 GameTest、建置設定、original 或 evidence。以下正式程式的根因行號均為修改前行號。

## 確認的程式問題與修正

### 1. 隔牆無法取得攻擊目標

- 根因：`galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java:87-88`。直接把 `false, true` 傳給新版 `NearestAttackableTargetGoal`，不足以重現原版「不檢查視線」的目標取得行為；新版搜尋候選目標還使用獨立的 `targetConditions`，預設會檢查視線。`mustSee=false` 與搜尋條件是不同層次。
- 原版對應：`original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java:62`，明確使用 `checkSight=false` 的玩家目標 AI。
- 為何結果不一致：有無遮蔽物、巡走位置、搜尋時機及同世界其他可見玩家都會影響是否取得目標。測試能在混合執行中接受較近的其他玩家，因此完整回歸通過不能證明隔牆搜尋正確。聚焦 D、E、G 中即使站在地面且能建立路徑，仍沒有鎖定目標，也說明不能只靠調整地面或路徑解釋失敗。
- 修正：僅在骷髏王的玩家目標 goal 上呼叫 `targetConditions.ignoreLineOfSight()`。保留原有目標選擇器與受傷反擊優先權，不以每 tick 強制 `setTarget` 取代 AI。射箭本身仍檢查視線，不會穿牆射箭。

### 2. 遠攻 AI 換成原生版本後，會在射程內停止追近

- 根因：`galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java:80-81`。原版引用的是 Galacticraft 自己的 `EntityAIArrowAttack`；移植卻使用 Minecraft 的 `RangedAttackGoal`。原生 goal 會在射程內持續看見目標時停下，原版則持續靠近。這會改變接觸玩家、進而抓取玩家的正常遊戲行為。
- 原版對應：`original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java:57`；同目錄 `EntityAIArrowAttack.java:40-84`，其中第 63 行每次更新都要求移動至攻擊目標。
- 為何不一定看見：玩家主動靠近或直接呼叫抓取方法時，無法驗證 boss 是否會自行接近；目標是否可見、起始距離與移動也會掩蓋差異。這是原碼比對確認的問題，不能宣稱它已解釋紀錄中每一筆直接抓取斷言失敗。
- 修正：加入骷髏王專用的 `LegacyArrowAttackGoal`，依原版持續追近並轉頭看目標，保留速度 1.0、射程 10、25 tick 射擊計時、視線限制及原版無法射擊時的計時分支。每 tick 更新，不依新版 goal 的預設更新間隔縮放計時。繼續使用既有 `performRangedAttack`，保留持有乘客時不射箭的限制。

### 3. 更新抓取候選人時漏掉清除路徑

- 根因：`galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java:157-158`。只指派 `captureTarget`，漏掉原版同分支的導航清除，讓先前路徑繼續存在。
- 原版對應：`original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java:171-179`，第 174 行 `func_75494_a()` 是清除路徑。
- 為何不一定看見：若沒有既有路徑、路徑本來已結束，或只檢查候選人欄位，就看不出差異；有既有導航狀態時才會影響後續移動。紀錄沒有單獨驗證這個分支，這項修正的依據是直接的原碼差異。
- 修正：在同一條件分支、指派候選人之前呼叫 `getNavigation().stop()`。保留原版候選人相同時清空的 else 分支。

## 不判定為正式程式 bug 的失敗／現象

- `Can't keep up!`：是伺服器落後牆鐘時間的警告，不是功能失敗判定。回歸 1、4 在大量相同警告下仍全部通過；也不能因此把其他失敗一律歸因於負載。
- `tierTwoMarsAndHomePreserveThirtySixSlots` 的 `Mars pad entity sections never became ready`：失敗點在測試等待目的地區塊的 entity ticking／entity sections 就緒，尚未執行後續返航驗證。`galaxyspace/.../gametest/Phase20RocketTravelGameTests.java:378-389` 已明示這是非同步載入，FakePlayer 本身不載入 entity sections。此摘錄沒有顯示 36 格貨物遺失或正式旅行邏輯錯誤，因此不修改旅行程式。
- `basicSolarMeasuresEachBlockedCellAndBuildsTenParts` 的 `Nine clear cells`：測試清空整列方塊後立即量測（`galacticraft/.../gametest/M3cPowerGameTests.java:90-94`），未等待天光更新。現有 `PowerMachineBlockEntity.java:279-282` 同時檢查天空可見性及上方遮擋，與原版 `original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/tile/TileEntitySolar.java:119-132` 的兩層檢查對應。就本題資料，判為較可能是測試的天光更新時序，沒有足夠依據刪除天空判斷或放寬遮擋條件；確切當時狀態仍未證實。
- `refineryPipeLoaderRocketChain` 的空 `FluidPipeBlockEntity`：錯誤發生在測試第 650 tick 後讀取先前放置的管線（`galaxyspace/.../gametest/M2MoonProgressionGameTests.java:497-507`），並非流體守恆斷言失敗。`FluidPipeBlock.newBlockEntity` 有正常建立 BE；摘錄缺乏當時方塊／區塊狀態，無法據此認定流體網路會吞掉管線，暫列測試世界干擾或環境狀態問題，不改動管線程式。
- 抓取候選人隔 tick 清空：是原版 `EntitySkeletonBoss.java:171-179` 的明確行為，不是應修掉的偶發 bug。抓取必須符合原版候選人、AI、乘客及計時條件；不能改為任何玩家都能被抓，或把攻擊目標硬塞成候選人。
- 舊摘錄中的兩個抓取失敗：各次執行間測試與程式有變動，僅憑 `Capture failed`／`did not capture` 不能確定當時是哪項前置條件不成立。目前測試仍會受最近玩家及人工 tick 時序影響；不將這些訊息單獨當成取消抓取限制的理由。上面的追近 AI 問題已依原碼修正，但沒有宣稱舊抓取測試的失敗原因已全數證實。

## 檢查與未執行項目

- 已做限定範圍的靜態閱讀，比對正式程式、相關測試及 original 原碼。
- 已逐段檢視修改後的目標搜尋、遠攻 goal、候選人更新邏輯；確認修正沒有強制設定攻擊目標，也沒有放寬射擊視線或抓取條件。
- 依題意未執行 Gradle、Java、編譯、GameTest、回歸報告工具或 git；沒有任何執行測試通過的宣稱。

## 不確定之處

- 未編譯與執行，仍需由評分腳本確認 Minecraft／Forge API 相容性及實際 GameTest 結果。
- 太陽能的失敗沒有留下當時天光與遮擋狀態；管線的空 BE 沒有留下當時方塊狀態，無法排除其他正式程式因素。以上環境判斷是依現有資料的分類，並非已重現的結論。
- 抓取失敗的各次歷史程式版本不在摘錄中，無法把每一次失敗都精確還原到同一個原因。
- 原版抓取／拋擲邏輯在 `onLivingUpdate` 呼叫父類更新之前執行，現有移植在 `tick` 的父類更新之後執行；此次未擴大調整整個生命週期次序，相關碰撞時序仍需實際行為測試確認。
