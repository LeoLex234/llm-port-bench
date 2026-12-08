# O 題作答

## 1. 判定為真正 bug 的問題

### Bug A：Skeleton Boss 看不到牆後的玩家就不會鎖定（`skeletonbosstargetsplayerbehindwall` 反覆失敗）

- **根本原因**：`galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java:88`
  ```java
  targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false, true));
  ```
  移植時以為把 `mustSee` 設成 `false` 就等於 1.12.2 的 `checkSight=false`。其實在 1.20.1 的
  `NearestAttackableTargetGoal` 裡，`mustSee` 只在 `TargetGoal.canContinueToUse()`（已鎖定後是否繼續）用到。
  搜尋目標時用的 `targetConditions = TargetingConditions.forCombat().range(followDistance)`
  沒有呼叫 `ignoreLineOfSight()`，所以 `findTarget()` 一定要 `mob.getSensing().hasLineOfSight(target)` 成立。
  結果是玩家躲在牆後時，Boss 永遠不會鎖定他。
- **原版**：`original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java:62`
  `new EntityAINearestAttackableTarget(this, EntityPlayer.class, false, true)`。1.12.2 的 `checkSight=false`
  會讓 `isSuitableTarget` 完全跳過視線檢查，牆後的玩家照樣可以被鎖定（只要能走過去，onlyNearby/canEasilyReach）。
- **為什麼只是偶爾出現**：Boss 的 AI 有 `WaterAvoidingRandomStrollGoal`、`RandomLookAroundGoal` 等隨機行為，
  目標 goal 本身也有 `randomInterval` 抽樣。150 個 tick 內，如果 Boss 隨機走到牆邊（牆只有 3 格寬），
  能從側面看到玩家，就會「碰巧」鎖定成功。在混合回歸裡，別的測試的玩家可能更近又看得到，
  測試會接受這種「較近的外來玩家」，所以完整回歸幾乎都會過；但在聚焦執行（D–G）裡，只要 Boss 沒走出視線死角，
  就會失敗。log 裡的 `ai=true ground=true path=true lockedTarget=none` 也證實：AI 在跑、站在地上、
  路徑也找得到，就是沒有鎖定目標。這正是視線條件擋住的結果。

### Bug B：抓人候選玩家（`captureTarget`）錯誤排除了創造模式玩家

- **根本原因**：同一檔案 `SkeletonBossEntity.java:156`
  `level().getNearestPlayer(getX(), getY(), getZ(), 20.0D, true)`。在 1.20.1，參數 `true` 代表
  `NO_CREATIVE_OR_SPECTATOR`。
- **原版**：`EntitySkeletonBoss.java:171` `func_184137_a(x, y, z, 20.0, false)`，也就是
  `World.getClosestPlayer(..., spectator=false)`，對應的 selector 是 `EntitySelectors.NOT_SPECTATING`
  （只排除旁觀者，創造模式玩家也算）。1.20.1 對應的寫法是 `getNearestPlayer(..., false)`
  （`NO_SPECTATORS`）。專案裡 `DungeonBossEntity.java:270` 的 Creeper Boss 也是用 `false` 表示「最近的非旁觀者」，
  可以互相印證。原本的註解把 1.12.2 的 `false` 誤當成 `CAN_AI_TARGET`。
- **影響／為什麼偶發**：最近的玩家如果是創造模式（例如 GameTest 的 mock player 就是創造模式），
  原版會把他設為候選人（這也會讓「已經是候選人就清成 null」的交替邏輯照原版運作），移植版卻會跳過他，
  改挑較遠的生存模式玩家。只有附近同時有創造與生存玩家時，結果才會不同，所以不容易被測到。
  這個 bug 不是 log 裡失敗的直接原因，是我對照原版時發現的行為差異。

## 2. 判定**不是** bug 的失敗

- **`tiertwomarsandhomepreservethirtysixslots`：「Mars pad entity sections never became ready」**（回歸 3）：
  發生時伺服器落後 600～1800 tick。實體區段（entity section）在限定時間內沒載入完成，是負載問題。
  其他三次回歸都通過。
- **`refinerypipeloaderrocketchain`：`getBlockEntity(...)` 為 null**（聚焦 B）：前一行顯示伺服器落後 232 秒／4651 tick。
  方塊／區塊在測試讀取時還沒放好或還沒載入，是負載造成的；其他執行都沒有出現。
- **`basicsolarmeasureseachblockedcellandbuildstenparts`：「Nine clear cells」**（回歸 2）：
  只出現一次，而且當時伺服器嚴重落後。基本太陽能板會一路掃描到世界頂端並使用 `canSeeSky`。
  在混合回歸裡，其他測試的結構或方塊，以及尚未更新的高度圖／光照，都可能暫時擋住某一格。
  測試自己只清了 27 格高。屬於測試環境互相干擾，不是太陽能計算的 bug，其他三次回歸都通過。
- **`skeletoncaptiveswingsandpreventsarrows`：「Capture failed」與 `skeletonbosscapturesandthrowsitsplayertarget`：
  「did not capture its active target」**（聚焦 A/B）：這些是較早的程式版本（訊息內容和現在的測試不同，之後的聚焦 C–G
  都沒有再出現）。原版本來就只抓「Boss 自己追蹤到的最近玩家」，而且候選人每 tick 會在玩家與 null 之間交替
  （`EntitySkeletonBoss.java:172-178` 的 else 分支），這是原版行為，所以保留。在共用世界裡，
  別的測試的玩家比較近時，候選人不是測試玩家，是環境因素，不是抓取邏輯的 bug。
- 各次的 `Can't keep up!` 警告本身就是負載訊息。

## 3. 怎麼修

`SkeletonBossEntity.java`：
1. 玩家目標 goal 改成匿名子類別，覆寫 `findTarget()`，改用
   `TargetingConditions.forCombat().range(getFollowDistance()).ignoreLineOfSight()` 搜尋最近的玩家。
   這和 1.12.2 的 `checkSight=false` 等價。其餘部分不變：追擊距離、排除創造／旁觀者、`mustReach=true`、
   以及 `canContinueToUse` 的行為仍沿用原生 `NearestAttackableTargetGoal`／`TargetGoal`。
   沒有改測試、沒有加 tick，也沒有加測試專用分支。
2. `tick()` 裡找抓取候選人的呼叫改成 `getNearestPlayer(..., 20.0D, false)`（只排除旁觀者），並修正錯誤的註解。

## 4. 不確定之處（沒有動）

- **攻擊 goal 的行為不完全一致**：原版用 GC 自己的 `EntityAIArrowAttack`
  （`original/.../EntityAIArrowAttack.java:59-85`），只要有目標就一直朝目標移動，看得到且在範圍內才射。
  移植版用 vanilla 的 `RangedAttackGoal`：在射程內且看得到 20 tick 以上就會停下來，所以移動行為有差異。
  goal 優先序也不同：原版 wander 和 arrow attack 同為 2、watch／look 為 3，移植版是 2/5/6/7。
  在 1.12.2，同優先序的 goal 不能互相打斷；移植版則讓攻擊可以打斷遊蕩。這兩點我沒有改，因為和這次的偶發失敗無關，
  改動範圍又大。
- 聚焦 F 的 `ground=false path=false dist=8.0`（Boss 完全沒移動、也不在地上）可能是當時測試結構或區塊還沒就緒，
  或是較舊的程式版本。我沒有找到對應的程式 bug。
- Bug B 的判斷依據是我對 1.12.2 `World.getClosestPlayer(…, boolean)` 與 1.20.1 `getNearestPlayer(…, boolean)`
  的記憶（兩者的布林值語意相同，`false` 都是只排除旁觀者）。`original/` 裡沒有 vanilla 原始碼可以直接核對。
- 我沒有編譯（依題目規定）。新程式碼用到 `NearestAttackableTargetGoal` 的 protected 成員 `target`、`findTarget()`，
  以及 `TargetGoal.mob`、`getFollowDistance()`。依 1.20.1 的映射，這些都可以從子類別存取。
