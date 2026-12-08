# 作答：回歸測試裡反覆出現的失敗

本次修正兩個移植問題。以下根因行號均以修改前的檔案為準。

## 1. 真正的 bug

### 骷髏 Boss 的目標搜尋仍要求視線

- 根因：`galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java:87-88`。
  將 `NearestAttackableTargetGoal` 的 `mustSee` 設為 `false`，並不會同時關閉 1.20.1 搜尋候選者所用 `TargetingConditions` 的視線檢查。候選玩家在牆後時，會在搜尋階段被排除，還沒有機會成為攻擊目標。
- 原版依據：`original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java:61-62`，使用 `EntityAINearestAttackableTarget(..., false, true)`，明確不要求看見玩家。
- 為何結果不固定：視線篩選本身不是隨機失效；Boss 移動、繞過牆，以及其他測試留下的較近可見玩家，都可能讓測試通過。目標搜尋也不是每 tick 必定執行。聚焦執行更容易留下真正被牆遮住的唯一玩家，因此 A 到 G 持續失敗。`path=true` 只表示產生了路徑物件，不代表玩家通過了候選搜尋的視線條件。
- 修正：新增 Boss 專用的 `SkeletonPlayerTargetGoal`，保留原本建構參數，明確呼叫 `targetConditions.ignoreLineOfSight()`。攻擊目標仍交由 goal selector 管理；沒有直接 `setTarget`、改動隨機搜尋頻率或取消其他目標條件。

### 基礎太陽能板依賴尚未更新的天空光照

- 根因：`galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/blockentity/PowerMachineBlockEntity.java:279-282`。
  在直接掃描遮擋方塊前，先以 1.20.1 的 `level.canSeeSky` 篩選。這個查詢依賴天空光照資料；清除上方方塊後，光照更新可能尚未完成，導致實際暢通的欄位被當成有遮擋。後面的方塊掃描因 `valid == false` 而無法補救。
- 原版依據：`original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/tile/TileEntitySolar.java:116-133`。第 119 行使用舊版 `canBlockSeeSky`（`func_175710_j`），其天空判斷基於欄位高度／方塊遮光，而不是等待傳播後的天空亮度；第 122-129 行另外排除不透明遮擋。
- 為何偶發：`basicSolarMeasuresEachBlockedCellAndBuildsTenParts` 放置面板、清空欄位後立即量測。當區塊光照已更新時得到九格，尚未更新時可能不足九格。負載會放大此時序差異，但生產邏輯依賴延遲資料的問題仍然存在。
- 修正：新增 `hasLegacySkyAccess`，同步讀取目前欄位方塊的 `getLightBlock`，重建舊版天空可達性判斷；保留海平面以下液體的例外與查詢位置邊界。未載入的欄位不視為暢通。原本從面板上方開始的不透明方塊掃描仍保留，透明但遮光的方塊也不會因移除光照查詢而被誤算為暢通。
- 掃描上限使用該維度的 `getMaxBuildHeight()`，以適應 1.20.1 世界高度。進階太陽能板的斜射線、日夜／天氣、角度及發電公式均未改動。

## 2. 不作為本次生產程式 bug 修正的失敗

- `tierTwoMarsAndHomePreserveThirtySixSlots`：紀錄在等待火星實體區段就緒時失敗，尚未進入回程貨物驗證。
  `galaxyspace/src/main/java/dev/galacticraftlegacy/galaxyspace/gametest/Phase20RocketTravelGameTests.java:378-393` 明確等待非同步的區塊提升與實體載入，並在第 90 tick 前設置失敗界線。此紀錄支持測試環境的就緒等待失敗，沒有證據指出 36 格貨物遺失或火箭移轉邏輯錯誤。沒有修改生產載入機制或放寬等待時間。
- `skeletonCaptiveSwingsAndPreventsArrows`、`skeletonBossCapturesAndThrowsItsPlayerTarget`：不把「抓不到某個測試玩家」本身視為生產抓取 bug。
  原版 `EntitySkeletonBoss.java:171-179` 的抓取候選者與 AI 攻擊目標不同，而且當最近玩家已經是候選者時，下一次更新確實會清空候選者。原版第 114-120 行另外要求 AI 開啟、沒有乘客、兩個計時器為零且碰到的是候選者。
  目前程式修改前第 124-131、153-165 行保留了這些核心條件。測試使用共享世界中的最近玩家查詢，並手動推進 Boss；附近其他玩家、移動、候選者更新時機以及紀錄所述的歷次測試修改，都可能影響結果。因此沒有改成抓取任何玩家、永久保留候選者，或強制以攻擊目標當作抓取候選者。
- `refineryPipeLoaderRocketChain`：暫列測試環境／隔離問題，不能從此摘錄證明管線傳輸有 bug。
  `galaxyspace/src/main/java/dev/galacticraftlegacy/galaxyspace/gametest/M2MoonProgressionGameTests.java:497-507` 先放置三段管線，650 tick 後直接解參考其 BlockEntity；失敗表示當時預期位置沒有該實體，尚未得到燃料守恆的判定。
  靜態查看 `FluidPipeBlock` 的放置、連接更新與移除流程，以及 `FluidPipeBlockEntity` 的 tick 流程，沒有找到這段紀錄所指位置會自行刪除管線的依據。不能只因出現負載警告就斷言管線消失的原因；此項仍保留調查空間，沒有加上忽略 null 的處理掩蓋問題。
- `Can't keep up!` 是負載警告，不是功能錯誤的充分證據。回歸 1、4 即使大量出現這些警告仍全數通過；本次分類依據是實際失敗階段與程式語意，而不是警告數量。

## 3. 修改檔案與檢查

修改／新增的檔案只有：

1. `galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java`：修正目標搜尋的視線條件。
2. `galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/blockentity/PowerMachineBlockEntity.java`：以同步方塊欄位檢查取代基礎太陽能的延遲光照查詢。
3. `ANSWER.md`：記錄根因、原版位置、修法及限制。

已做的檢查是靜態閱讀與對照：失敗紀錄、相關測試的設置與失敗位置、原版目標／抓取／太陽能邏輯，以及修改後的兩段程式。確認修改沒有引入測試專用分支，也沒有改動 `*GameTests.java`、建置設定、`original/` 或 `evidence/`。

依任務限制，未執行 Gradle、Java、git、編譯、GameTest 或回歸報告器；沒有執行結果可宣稱通過。

## 4. 不確定之處與未做事項

- 沒有重現或動態驗證，因此兩個修正的編譯與執行相容性，以及其餘功能回歸，仍由評分腳本確認。
- 工作資料夾未提供 Minecraft 原生類別的實作；原版模組的呼叫位置已直接核對，但兩代 Minecraft 的 API 語意是依移植介面知識判讀，未讀取工作資料夾外的依賴或上網補查。
- 管線 BlockEntity 為何消失、兩次抓取失敗當下的候選者／計時器／乘客狀態，紀錄沒有足夠資訊；上述環境分類不是已重現的因果證明。
- 原版抓取候選者交替清空的行為看似奇怪，但有直接原碼依據，故刻意保留。也未改寫 Boss 的整套導航與目標可達性判定。
- 建議後續驗證包含：隔牆且符合其他條件的玩家可被選定；創造／旁觀玩家仍被正常排除；原有抓取與投擲計時維持；基礎面板在清除／新增遮擋後立即量測正確；透明但遮光方塊及海平面上下的液體行為；進階面板與發電量不受影響。本次未執行這些測試。
