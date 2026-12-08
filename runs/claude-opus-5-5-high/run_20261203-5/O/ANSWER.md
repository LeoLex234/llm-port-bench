# O 題作答

## 1. 判定為真正 bug 的問題

### Skeleton Boss 的玩家目標選擇要求視線，也沒有做「可到達」檢查（`skeletonbosstargetsplayerbehindwall`）

- **根本原因**：`galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java:88`
  `targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false, true));`
  這行想對應原版的 `checkSight=false, nearbyOnly=true`，但 1.20.1 的 `NearestAttackableTargetGoal` 和 1.12.2 的語意不同：
  - 它的搜尋條件是 `TargetingConditions.forCombat().range(followRange)`，沒有呼叫 `ignoreLineOfSight()`，所以 `findTarget()` → `getNearestPlayer(targetConditions, …)` 一定會檢查 `Sensing.hasLineOfSight`。`mustSee=false` 只影響已鎖定之後的 `canContinueToUse`（看不到目標時的計時）。結果是牆後的玩家永遠不會被選為目標。
  - `mustReach=true` 只在 `TargetGoal.canAttack(...)` 裡用到，`NearestAttackableTargetGoal` 搜尋時根本不會呼叫它，所以原版 `nearbyOnly` 的路徑檢查（`canEasilyReach`）也不見了。
- **原版對應位置**：`original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java:62`
  `new EntityAINearestAttackableTarget(this, EntityPlayer.class, false, true)`。
  1.12.2 的 `EntityAINearestAttackableTarget.shouldExecute` 會對每個候選玩家呼叫 `EntityAITarget.isSuitableTarget(target, false)`。`checkSight=false` 時不檢查視線；`nearbyOnly=true` 時用 `canEasilyReach` 檢查路徑終點是否在目標水平 1.5 格內，並有 10～14 次的快取。
- **為什麼只是偶爾出現**：
  - 會不會失敗取決於執行的組成。完整回歸時整個測試世界裡有很多其他測試的 FakePlayer，常有一個比牆後玩家更近、又看得到的玩家被選中，而測試接受「更近的外來玩家」。所以回歸 1～4 都通過，只有在玩家很少的聚焦執行（A～G）裡才會穩定失敗。
  - 這個 goal 每次 `canUse` 只有 1/5 的機率會搜尋（randomInterval），加上 boss 落地與路徑計算的時機不同，結果也會有差異。
  - 早期測試的牆只有 4 格高，boss 的眼睛比牆高，視線有時沒被擋住，所以那時偶爾會通過。

## 2. 判定不是 bug 的失敗

- **`basicsolarmeasureseachblockedcellandbuildstenparts`：Nine clear cells（回歸 2）**：只出現一次，而且就在「Running 32586ms behind」那一刻。基礎太陽能板要掃描到世界頂端的整個柱子（`PowerMachineBlockEntity.measureSolarStrength`，以及 `canSeeSky`）。在共用世界裡同時跑的其他測試結構或方塊可能剛好落在這些柱子上，屬於測試環境與並行造成的干擾。其他三次回歸都通過，程式邏輯也和原版一致。
- **`tiertwomarsandhomepreservethirtysixslots`：Mars pad entity sections never became ready（回歸 3）**：訊息本身就說是實體區段在等待時間內沒載入好，發生在嚴重落後（93 秒）的期間，屬於負載問題。
- **`refinerypipeloaderrocketchain`：`getBlockEntity(...)` 為 null（聚焦 B）**：發生在「Running 232590ms or 4651 ticks behind」之後。結構或方塊實體還沒放好（或已經被清掉）時測試就去讀取，屬於負載問題。其他執行都沒有重現。
- **`skeletoncaptiveswingsandpreventsarrows`：Capture failed／`skeletonbosscapturesandthrowsitsplayertarget`：did not capture its active target（聚焦 A、B）**：原版 `EntitySkeletonBoss:171-179` 的 `else` 分支會在「最近玩家已經是 targetEntity」時把它清成 null，所以抓取候選每個 tick 都在玩家和 null 之間交替，這是原版行為，移植版忠實保留了。早期測試只跑固定 20 tick 就嘗試抓取，有一半機率剛好落在 null 的那一 tick。後來測試加上 guard 迴圈後就沒有再出現（聚焦 C～G）。這是測試時機問題，不是產品 bug。

## 3. 怎麼修

在 `SkeletonBossEntity` 裡新增私有的 `LegacyNearestPlayerTargetGoal`，繼承 `NearestAttackableTargetGoal<Player>`，取代原本的 target goal：

- 建構時對 `targetConditions` 呼叫 `ignoreLineOfSight()`，對應 `checkSight=false`。
- 在搜尋條件的 selector 裡加入 1.12.2 `isSuitableTarget` 的 `nearbyOnly` 檢查：
  - `isWithinRestriction`（對應 `isWithinHomeDistance`）
  - 帶快取（`reducedTickDelay(10 + rand(5))`）的 `canEasilyReach`：`createPath(target, 0)` 的終點必須在目標水平 1.5 格內
- `start()` 時重設快取，對應 `EntityAITarget.startExecuting`。
- 隨機間隔（10）、跟隨距離、戰鬥條件（排除創造、無敵、旁觀玩家）沿用 1.20.1 原有的等價實作。

這樣只改產品程式，沒有放寬測試，也沒有強制 `setTarget`。原版本來就只從 goal selector 取得攻擊目標，修改後仍然如此。

## 4. 不確定之處

- **抓取候選是否排除創造模式玩家**：`SkeletonBossEntity.java:156` 用 `getNearestPlayer(..., 20.0D, true)`，在 1.20.1 等於 `NO_CREATIVE_OR_SPECTATOR`。原版 `:171` 是 `func_184137_a(x, y, z, 20.0, false)`。依我對 1.12.2 `World.getClosestPlayer(..., boolean)` 的記憶，`false` 對應 `NOT_SPECTATING`（`true` 才是 `CAN_AI_TARGET`，`getNearestPlayerNotCreative` 傳的就是 `true`），也就是原版應該也會把創造模式玩家當成抓取候選。不過專案的註解和 `MobAuditFixGameTests.skeletonBossGrabCandidateDoesNotBecomeAttackTarget` 都明確主張要排除創造玩家，而且這跟紀錄裡的失敗無關，所以我沒有改，留待確認。
- **goal 優先順序**：原版 `EntitySkeletonBoss:57-60` 是 ArrowAttack=2、Wander=2、WatchClosest=3、LookIdle=3，移植版是 2/5/6/7。同優先度的 goal 在兩個版本裡都不能互相搶佔，所以這會改變「遊蕩中能不能被射擊打斷」等細節。這跟紀錄裡的失敗無關，我沒有動。`CreeperBossEntity` 也有同樣的情況。
- 原版 `:174` 的 `getNavigator().getPathToEntityLiving(player)` 只計算路徑、不移動，移植版省略了，我判斷沒有行為差異。
- 我沒辦法編譯或執行。新類別用到的 1.20.1 API（`targetConditions` 是 protected、`TargetingConditions.ignoreLineOfSight()/selector()` 會直接修改物件本身、`Goal.reducedTickDelay`、`Path.getEndNode()`）都是依記憶確認的。
