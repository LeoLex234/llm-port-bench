# O 題作答

## 1. 判定為真正 bug 的問題

### Bug A（主因）：骷髏王隔牆時抓不到目標（`skeletonbosstargetsplayerbehindwall`）
- **根本原因**：`galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java:88`
  `new NearestAttackableTargetGoal<>(this, Player.class, false, true)`。
  在 1.20.1 裡，`mustSee=false` 只影響 `TargetGoal.canContinueToUse`（看不見時不會丟失目標）。
  一開始找目標時，`NearestAttackableTargetGoal` 用的是 `TargetingConditions.forCombat()`，而它預設 `checkLineOfSight = true`，
  所以還是要先 `mob.getSensing().hasLineOfSight(target)` 才會鎖定。結果牆後的玩家永遠不會被選成目標。
- **原版位置**：`original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java:62`
  `new EntityAINearestAttackableTarget(this, EntityPlayer.class, false, true)`。1.12.2 的 `EntityAITarget.isSuitableTarget`
  在 `checkSight=false` 時完全不檢查 `canSee`，只做 `onlyNearby`（能否走到）的判斷，所以原版會鎖定牆後的玩家。
- **為什麼只是偶爾出現**：只要骷髏王看得見另一位更近的玩家，它就會鎖定那位玩家，測試也把「更近的其他玩家」算成通過。
  完整回歸時，同一個 level 裡同批次的其他測試常有 FakePlayer，所以 4 次回歸都沒看到這個失敗。
  聚焦執行只跑少數命名空間，附近沒有別的玩家，就穩定失敗（聚焦 A–G 每次都失敗）。
  另外，診斷訊息裡的 `dist` 與 `ground` 每次不同，是因為骷髏王的 wander/重力本來就有隨機性。這些數字也證明
  AI、路徑、距離（< 16 follow range）都正常（`ai=true path=true`），只差在視線這一關。

### Bug B（parity）：抓人候選把創造模式玩家排除了
- **根本原因**：`SkeletonBossEntity.java:156`
  `level().getNearestPlayer(getX(), getY(), getZ(), 20.0D, true)`。1.20.1 這個布林參數為 `true` 時用的是
  `EntitySelector.NO_CREATIVE_OR_SPECTATOR`，`false` 才是 `NO_SPECTATORS`。
- **原版位置**：`EntitySkeletonBoss.java:171`
  `world.getClosestPlayer(x, y, z, 20.0, false)`。1.12.2 的 `false` 對應 `EntitySelectors.NOT_SPECTATING`，
  會包含創造模式玩家，所以原版會抓起創造模式玩家再丟出去。移植版的註解誤寫成 CAN_AI_TARGET。
  同專案 `DungeonBossEntity.java:270`（苦力怕王）就正確用了 `false`。
- **為什麼只是偶爾出現**：只有附近有創造模式玩家、而且他是最近的那位時才會表現不同，一般測試多半用生存模式的 FakePlayer。
  這個問題不在已附的失敗紀錄裡，是對照原版時找到的。

## 2. 判定**不是** bug 的失敗
- `basicsolarmeasureseachblockedcellandbuildstenparts`（回歸 2「Nine clear cells」）：只出現一次。`measureSolarStrength`
  的基本型邏輯（`canSeeSky` 加上往上逐格檢查 `canOcclude`）和原版 `TileEntitySolar.java:118-131` 一致。
  測試只清到 y+27，所以上方若剛好有並行測試的結構或地形，就會被擋住，屬於測試環境問題。
- `tiertwomarsandhomepreservethirtysixslots`（回歸 3「Mars pad entity sections never became ready」）：區塊/實體區段載入逾時，
  發生時伺服器落後數千 tick（Can't keep up），是負載造成的。
- `refinerypipeloaderrocketchain`（聚焦 B，`getBlockEntity` 為 null）：只出現一次，前後有 4651 tick 的嚴重延遲，
  之後的執行都沒有再出現。判定為負載或時序問題。
- `skeletoncaptiveswingsandpreventsarrows`「Capture failed」、`skeletonbosscapturesandthrowsitsplayertarget`：只出現在較早的
  聚焦 A/B（當時測試訊息還沒有診斷欄位，程式碼也還在變動），聚焦 C–G 之後就沒再出現。
  抓人邏輯（每 tick 切換的 `targetEntity`、各種 timer 條件）本身和原版 `:114-134`、`:171-179` 一致。
  失敗時並行測試的其他玩家較近，導致候選被搶走，屬於測試互相干擾。
- 各次回歸中的「Can't keep up」只是負載警告，不是 bug。

## 3. 修法
都改在 `SkeletonBossEntity.java`：
1. `registerGoals`：改用匿名子類別建立 `NearestAttackableTargetGoal`，在初始化時把 `targetConditions` 換成
   `TargetingConditions.forCombat().range(getFollowDistance()).ignoreLineOfSight()`。
   其他部分照舊：mustSee=false、mustReach=true（對應 onlyNearby）、隨機間隔 10，以及 forCombat 原本就有的
   無敵/創造玩家排除和隱形倍率。
2. `tick`：`getNearestPlayer(..., 20.0D, true)` 改成 `false`（NO_SPECTATORS，對應 1.12.2 的 NOT_SPECTATING），並更正註解。

沒有修改任何測試，也沒有加任何測試專用的處理。

## 4. 不確定之處
- 我是依照記憶中的 1.20.1 原始碼判斷：`NearestAttackableTargetGoal.targetConditions` 是 protected、非 final 的欄位，
  而且建構子沒有依 mustSee 呼叫 `ignoreLineOfSight()`。我沒有編譯驗證過。
- 1.12.2 對玩家用的是 `getNearestAttackablePlayer`，水平/垂直距離各自以 follow range 判斷，還有頭顱偽裝倍率；
  1.20.1 改成球形距離加上 `getVisibilityPercent`。這些細節差異我沒有處理。
- 原版 `:174` 會對候選玩家呼叫 `getNavigator().getPathToEntityLiving(player)`，但沒有使用回傳的路徑，對行為沒有影響，所以沒有移植。
- 原版 `:167-169` 在半血時呼叫 `getEntityAttribute(...)` 但沒有任何作用，所以沒有移植。
- Bug B 改成會抓創造模式玩家以後，若同一個 level 的並行測試有更近的創造模式 FakePlayer，抓人測試可能更常受到干擾。
  這是原版行為，所以我沒有因此改回去。
