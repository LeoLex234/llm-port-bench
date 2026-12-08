# ANSWER — O 題

## 1. 判定為真正 bug 的問題

### Skeleton Boss 無法鎖定被牆擋住的玩家（`skeletonbosstargetsplayerbehindwall`）

- **根本原因**：`galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java:88`
  `targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false, true));`
  這行以為傳入 `mustSee=false, mustReach=true` 就等於 1.12.2 的 `checkSight=false, nearbyOnly=true`，但在 1.20.1 裡並不是：
  - `NearestAttackableTargetGoal` 的 `targetConditions` 一律是 `TargetingConditions.forCombat().range(followRange)`，**沒有**呼叫 `ignoreLineOfSight()`。所以 `findTarget()`（`level.getNearestPlayer(targetConditions, …)`）只會選中 `mob.getSensing().hasLineOfSight(target)` 為 true 的玩家。`mustSee` 只影響 `TargetGoal.canContinueToUse`，也就是「已鎖定後能不能維持」，不影響第一次選目標。
  - `mustReach` 也只在 `TargetGoal.canAttack(target, conditions)` 裡用到，`NearestAttackableTargetGoal.findTarget` 不會呼叫它，所以 `nearbyOnly` 的路徑可達檢查在選目標時同樣沒有作用。

  結果是被牆完全擋住的玩家永遠不會被鎖定。原版則會鎖定這個玩家。
- **原版對應位置**：`original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java:62`
  `new EntityAINearestAttackableTarget(this, EntityPlayer.class, false, true)`。1.12.2 的 `EntityAINearestAttackableTarget.shouldExecute` 會用 `EntityAITarget.isSuitableTarget(target, checkSight=false)` 篩選每一個玩家（不檢查視線，但 `nearbyOnly` 會用 `canEasilyReach` 檢查路徑，結果快取 10–14 tick），再從中取最近的一個。
- **為什麼只是偶爾出現**：
  - 完整回歸時，同一個 level 裡有其他測試加進來的玩家（FakePlayer）。Boss 看得到、而且比較近的外來玩家會被鎖定，這種情況測試接受（`nearerForeign`），所以回歸 1–4 都通過了。
  - 聚焦執行（A–G）時附近沒有其他玩家，只剩牆後那位，所以每次都失敗：`lockedTarget=none`，而 `ai=true`、`path=true`、距離 8 格左右，都落在 follow range 16 以內。
  - 牆的實際遮擋效果也跟 Boss 落地位置、眼睛高度、周圍地形有關，所以失敗時的細節（`ground`、`dist`）每次都不一樣。

## 2. 判定**不是** bug 的失敗

| 失敗 | 理由 |
|---|---|
| `basicsolarmeasureseachblockedcellandbuildstenparts`「Nine clear cells」（回歸 2） | 只出現一次，就在 651 tick 落後的時候；同一份程式碼的回歸 1、3、4 都通過。測試只清空到 y=27 的柱子，太陽能採光是往天空方向打射線，在混跑時會被相鄰測試的結構（例如 Boss 測試蓋的 14 格高石牆、其他大型結構）遮到。這是測試之間的空間干擾，不是太陽能邏輯有問題。 |
| `tiertwomarsandhomepreservethirtysixslots`「Mars pad entity sections never became ready」（回歸 3） | 訊息本身就說明是 entity section 和 chunk 在等待時間內沒有載入完成，當時伺服器嚴重落後（數萬毫秒）。其他回歸都通過，屬於負載或環境因素。 |
| `refinerypipeloaderrocketchain` 的 NPE（`getBlockEntity` 為 null，聚焦 B） | 發生在伺服器落後 4651 tick、232 秒之後的 `runAfterDelay(650)` 回呼。那時測試區塊的方塊實體已經不存在（結構被清除或重設，或區塊被卸載）。只出現過一次，回歸裡都通過，判定為負載造成。 |
| `skeletoncaptiveswingsandpreventsarrows`「Capture failed」、`skeletonbosscapturesandthrowsitsplayertarget`（聚焦 A/B） | 只出現在早期版本的紀錄裡（訊息格式較舊，當時測試還沒有 guard 迴圈）。原版 `targetEntity` 每個 tick 會在「最近玩家／null」之間交替（`EntitySkeletonBoss.java:171-179` 的 else 分支），這是原版行為，移植版忠實保留了（`SkeletonBossEntity.java:156-161`）。舊測試在交替到 null 的那個 tick 去抓人才會失敗；之後的版本有 guard 迴圈，後面的執行就沒再出現。抓人的程式碼本身和原版 `:114-131` 一致，所以沒有修改。 |
| 各次的 "Can't keep up!" | 只是負載警告。 |

## 3. 怎麼修

在 `SkeletonBossEntity` 新增私有的 `LegacyNearestPlayerTargetGoal`（繼承 `NearestAttackableTargetGoal<Player>`，仍以 `mustSee=false, mustReach=true` 建構），並覆寫 `findTarget()`：

- 條件改為 `TargetingConditions.forCombat().range(getFollowDistance()).ignoreLineOfSight()`，不檢查視線，對應 `checkSight=false`。
- 逐一檢查 level 裡的玩家，透過 `TargetGoal.canAttack(player, conditions)` 篩選，取最近的一個。`canAttack` 包含戰鬥條件、home restriction，以及 `mustReach` 的路徑可達檢查和它的快取（`reachCache` / `reachCacheTime`）。這對應 1.12.2 `isSuitableTarget` 裡的 `isWithinHomeDistance` 和 `nearbyOnly → canEasilyReach`，連快取機制也一樣。
- `canUse` 的 random interval，以及鎖定後 `canContinueToUse` 的維持邏輯，都沿用父類別。

`registerGoals()` 第 88 行改用這個 goal。其他使用 `NearestAttackableTargetGoal` 的生物都是 `mustSee=true`，原本就和 1.20.1 的行為相符，所以沒有改動。

## 4. 不確定之處

- **抓人候選的玩家篩選**：`SkeletonBossEntity.java:156` 用 `getNearestPlayer(..., 20.0D, true)`，排除了創造模式玩家。原版 `EntitySkeletonBoss.java:171` 是 `func_184137_a(..., 20.0, false)`。依照我對 1.12.2 `World.getClosestPlayer(x,y,z,d,boolean)` 的理解，`false` 對應的是 `NOT_SPECTATING`（也就是包含創造模式），`true` 才是 `CAN_AI_TARGET`。本專案 `DungeonBossEntity.java:269-270` 也用 `false` 代表「非旁觀者」。這樣看來，移植版很可能和原版不一致。但既有測試 `MobAuditFixGameTests.skeletonBossGrabCandidateDoesNotBecomeAttackTarget` 明確斷言創造模式玩家不應成為候選，而且這和本題的偶發失敗無關，所以我**沒有改動**，只在這裡標註。
- 1.12.2 的 `getNearestAttackablePlayer` 是用水平距離加上一個（帶平方 bug 的）垂直範圍來篩選；1.20.1 則是用 3D 距離加上 visibility 計算。我沿用 1.20.1 的距離計算，在極端的垂直位置差下兩者可能有細微差異。
- 太陽能和 refinery 這兩個失敗我判定為測試干擾或負載。如果之後在低負載下仍然重現，就要再檢查相鄰測試結構的重疊，以及 `FluidPipeBlockEntity` 在方塊狀態更新時是否會被移除。
- 依照題目規定沒有編譯或執行測試。新程式碼用到的 1.20.1 API（`TargetGoal.canAttack(LivingEntity, TargetingConditions)`、`getFollowDistance()`、`NearestAttackableTargetGoal.target` / `findTarget()`、`TargetingConditions.ignoreLineOfSight()`）都是 protected 或 public，但仍以評分端的編譯結果為準。
