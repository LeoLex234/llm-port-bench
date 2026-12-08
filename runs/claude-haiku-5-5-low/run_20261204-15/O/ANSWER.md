# O 題作答

## 1. 判定為真正 bug 的問題

**問題：骷髏王（SkeletonBoss）的目標選取加了路徑可達性要求，導致玩家在牆後或路徑不完整時不會被鎖定。**

- 根本原因：`galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java:88`（修改前）
  `new NearestAttackableTargetGoal<>(this, Player.class, false, true)`。
  1.20.1 的 4 參數建構子是 `(mustSee, mustReach)`，所以 `true` 把 `onlyNearby` 轉成了 `mustReach`，要求 AI 能用路徑到達目標。
- 為什麼只是偶爾出現：
  - 牆後的玩家（`skeletonBossTargetsPlayerBehindWall` 測試，`BossParityGameTests.java:251`）在路徑被牆完全擋住時 `createPath` 為 null，目標被拒絕（紀錄中的 `path=false`）。
  - Boss 有 AI 且會隨機漫步（`WaterAvoidingRandomStrollGoal`），有時停在路徑只能到達牆邊的位置，`canReach()` 為 false，目標同樣被拒絕（紀錄中 `path=true` 卻仍 `lockedTarget=none` 的情況）。
  - 因為 Boss 的位置是隨機漫步的結果，同一份程式碼重跑時會時好時壞，這就是「不一致」的來源。
- 原版對應：`original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java:62`
  `new EntityAINearestAttackableTarget(this, EntityPlayer.class, false, true)`。
  1.12.2 的 `checkSight=false` 表示不需要視線，原版沒有路徑可達性的概念。
- 相關原版行為：`EntitySkeletonBoss.java:171-179`（每 tick 的抓取候選與距離 400 的限制）與 `EntitySkeletonBoss.java:114-120`（`func_70100_b_`）。port 的 `SkeletonBossEntity.tick()` 與 `tryCaptureTarget()` 與這些行號的邏輯相符，我沒有改動。

## 2. 判定**不是** bug 的失敗

- `skeletonCaptiveSwingsAndPreventsArrows` 的 "Capture failed"（聚焦 A、B）：我檢查了 `tryCaptureTarget()` 的所有前置條件（`isNoAi`、`bossDeathTicks`、`postThrowDelay`、`throwTimer`、`captureTarget`、`isAlive`），在測試的 tick 序列下它們都會滿足。這一項我**沒有找到確定的原因**，見第 4 節。
- `basicsolarmeasureseachblockedcellandbuildstenparts`（回歸 2）、`tiertwomarsandhomepreservethirtysixslots`（回歸 3）、`refinerypipeloaderrocketchain`（聚焦 B）：這些各只出現一次，訊息也不是 Boss 目標或抓取相關。我**沒有調查**它們的程式碼，不下結論。
- 大量的 "Can't keep up! ... ticks behind" WARN：屬於伺服器負載，與正確性無關，不是 bug。GameTest 的邏輯是以 tick 計算，不依賴牆鐘時間。

## 3. 怎麼修

把 `SkeletonBossEntity.registerGoals()` 中的 `NearestAttackableTargetGoal` 改為 `new NearestAttackableTargetGoal<>(this, Player.class, false)`，即 `mustSee=false`、不要求 `mustReach`。
- 距離限制仍由 `FOLLOW_RANGE=16`（`GCEntityAttributes.java:53`）透過 `targetConditions` 生效，與 1.12.2 的 `onlyNearby` 近似。
- 沒有改測試，沒有針對測試情境做特判，也沒有用 `setTarget` 強制鎖定。

## 4. 不確定之處

- **`onlyNearby` 的精確語意**：我沒有在 `original/` 找到 1.12.2 `EntityAINearestAttackableTarget` 的原始碼，只能依記憶推斷它不要求路徑可達。若原版其實有別的限制（例如依 home 距離），那部分目前由 follow range 近似，可能不完全一致。
- **`skeletonCaptiveSwingsAndPreventsArrows` 的 "Capture failed"**：這個失敗與目標選取無關（測試中 Boss 不漫步），我沒有找到根因，因為無法執行測試，無法確認哪個前置條件在失敗時為假。可能的方向是 `player.startRiding(this, true)` 在 `canAddPassenger` 的檢查，或混合執行時其他測試的玩家影響 `captureTarget`。
- **`captureTarget` 每 tick 交替設為玩家與 null**：`tick()` 的 else 分支依原版 `EntitySkeletonBoss.java:172-178` 實作（原版也是如此），所以我保留。它意味著碰撞抓取只在一半的 tick 有效，但與原版一致，因此不視為 bug。
- **未驗證**：所有修改都只靠閱讀程式碼，沒有編譯或執行 GameTest（依規定不能執行）。修改後的行為需由評分的 GameTest 確認。
- 其他未調查的單次失敗（見第 2 節）仍可能有問題。
