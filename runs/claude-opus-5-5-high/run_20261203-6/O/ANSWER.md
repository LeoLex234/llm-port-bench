# O 題作答

（行號皆以修改前為準；未執行任何 Gradle / Java / 測試，只做靜態分析。）

## 1. 判定為真正 bug 的問題

### Bug A：Skeleton Boss 的「最近玩家」目標 goal 需要視線，原版不需要（主要、反覆出現的失敗）

- 失敗：`skeletonbosstargetsplayerbehindwall`（聚焦 A、B、C、D、E、F、G 都有出現）。
- 根本原因：`galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java:88`
  `targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false, true));`
  移植時把 1.12.2 `EntityAINearestAttackableTarget(this, EntityPlayer.class, checkSight=false, onlyNearby=true)` 直接換成 1.20.1 的
  `NearestAttackableTargetGoal(mob, cls, mustSee=false, mustReach=true)`，但兩者的語意不一樣：
  - 1.12.2：搜尋時每個候選都會經過 `EntityAITarget.isSuitableTarget`。`checkSight=false` 時**不檢查視線**，但會檢查
    home 範圍，以及 `onlyNearby` 的「能不能走到」路徑檢查（`canEasilyReach`，結果有快取）。
  - 1.20.1：`findTarget()` 用的 `targetConditions = TargetingConditions.forCombat()…`，**預設會檢查視線**
    （`Sensing.hasLineOfSight`）。建構子的 `mustSee` 只影響 `canContinueToUse`；`mustReach` 只在
    `TargetGoal.canAttack` 裡生效，而 `NearestAttackableTargetGoal` 在搜尋時根本不呼叫它。
  - 結果是：玩家在牆後時，Boss 永遠不會鎖定（原版會）。另外它也少了原版的可達性與 home 範圍篩選。
- 為什麼只是偶爾出現：
  - Boss 開著 AI 時，`WaterAvoidingRandomStrollGoal`、`RandomLookAroundGoal` 會讓它隨機走動。測試的牆只有 3 格寬，
    Boss 一旦走到牆邊露出視線，原本那個要求視線的 goal 就能鎖定，測試就會通過。紀錄裡的 `dist=11.79 / 8.06 / 7.82`
    顯示 Boss 確實移動過，只是剛好沒走到能看見玩家的位置。
  - 搜尋本身也有隨機間隔（`randomInterval`），所以有沒有在 150 tick 內看到並鎖定是看運氣。
  - 完整回歸時同一個 level 裡還有其他測試的 FakePlayer。測試接受「更近的外來玩家」被鎖定，所以在混合執行時更容易
    「通過」。這就是為什麼回歸 1–4 都沒看到它失敗，聚焦執行卻幾乎每次都失敗。
- 原版對應：`original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java:62`
  （`new EntityAINearestAttackableTarget(this, EntityPlayer.class, false, true)`）。

### Bug B：基礎太陽能板的 sky 判定改用了非同步的光照引擎

- 失敗：`basicsolarmeasureseachblockedcellandbuildstenparts failed! Nine clear cells`（回歸 2；與 `Can't keep up` 同一秒出現）。
- 根本原因：`galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/blockentity/PowerMachineBlockEntity.java:279`
  `valid = level.canSeeSky(worldPosition.offset(x, 2, z));`
  1.20.1 的 `BlockAndTintGetter.canSeeSky` 看的是天空光照值（`getBrightness(SKY) >= 15`）。光照是由
  `ThreadedLevelLightEngine` 在背景非同步處理的，方塊剛被清掉或剛放上去時，光照資料還是舊的。
  1.12.2 的 `World.canBlockSeeSky` 看的是 chunk 的 light-opacity height map，它在 `setBlockState` 時就同步更新，
  結果是確定的。
- 為什麼只是偶爾出現：測試在同一 tick 內清空上方柱子就立刻量測。平常那個位置的光照早就是 15，所以會通過。
  伺服器嚴重落後時（這次落後 32 秒 / 651 tick），光照引擎跟不上，測試結構的位置可能還留著先前方塊或結構清除前的
  光照，`canSeeSky` 就會短暫回傳 false，只量到不到 9 格。這是負載觸發的，但根本原因是程式語意和原版不同：
  原版在任何負載下都不會出現這種結果。
- 原版對應：`original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/tile/TileEntitySolar.java:119`
  （`this.world.canBlockSeeSky(pos.add(x, 2, z))`，即 `func_175710_j`）。

## 2. 判定不是 bug 的失敗

| 失敗 | 判定理由 |
|---|---|
| `tiertwomarsandhomepreservethirtysixslots`：`Mars pad entity sections never became ready`（回歸 3） | 測試自己在等目標維度的 chunk 升級成 entity-ticking、entity section 載入完成（這兩件都是非同步的，FakePlayer 也不會觸發載入），等到 90 tick 才放棄。那時伺服器落後 1866 tick 以上。這是環境或負載問題，不是遊戲邏輯；其他三次回歸都通過。 |
| `refinerypipeloaderrocketchain`：`getBlockEntity(...)` 為 null（聚焦 B） | 只出現一次，就在落後 232 秒（4651 tick）之後。測試在 650 tick 的延遲回呼裡讀管線的 BlockEntity，嚴重落後時測試框架的結構與批次生命週期會亂掉。四次完整回歸都沒有重現，也找不到會讓管線方塊消失的邏輯。 |
| `skeletoncaptiveswingsandpreventsarrows`：`Capture failed`（聚焦 A、B） | 只出現在較早的程式版本（紀錄開頭說每次執行之間程式碼有小幅變動）。測試註解寫到舊版是用 `setTarget(player)` 強制目標，現在的 `tryCaptureTarget` 依原版 :114-120 以 `captureTarget` 判斷。聚焦 C–G 跑的是同一個命名空間，這項都沒再失敗。 |
| `skeletonbosscapturesandthrowsitsplayertarget`（聚焦 B） | 同上，是舊版程式的測試，現在的程式碼裡已經沒有這個測試。 |
| 各種 `Can't keep up!` | 只是伺服器負載警告。 |

## 3. 怎麼修

### Bug A（`SkeletonBossEntity.java`）
- 新增私有內部類別 `LegacyNearestPlayerTargetGoal`，繼承 `NearestAttackableTargetGoal<Player>`，`mustSee=false`、`mustReach=true`。
- 在建構子裡改寫它的 `targetConditions`：
  - `ignoreLineOfSight()`：對應原版 `checkSight=false`。
  - 加上 selector `candidate -> canAttack(candidate, reachConditions)`。這會走 `TargetGoal.canAttack`，在搜尋階段套用
    home 範圍（`isWithinRestriction`）和帶快取的 `mustReach` 路徑檢查，對應原版 `isSuitableTarget` 裡的
    `isWithinHomeDistance` 與 `canEasilyReach`。
  - `reachConditions` 是另一個不帶 selector 的 `TargetingConditions.forNonCombat().ignoreLineOfSight()`，避免遞迴。
- 篩選順序（先 selector 再距離）、隱身與潛行的距離縮放、隨機搜尋間隔都沿用 1.20.1 原生實作，和 1.12.2
  `getNearestAttackablePlayer` 一致。
- 沒有改測試，也沒有用 `setTarget` 強制目標。抓人用的 `captureTarget` 邏輯不變。

### Bug B（`PowerMachineBlockEntity.java`）
- `measureSolarStrength()` 的基礎太陽能分支改呼叫新的 `legacyCanBlockSeeSky(pos)`，內容照 1.12.2 `World.canBlockSeeSky` 實作：
  - y ≥ 海平面：呼叫 `legacyCanSeeSky(pos)`。
  - y < 海平面：先檢查海平面那格能不能看到天空，再從海平面往下到 pos 之上，任一格是會擋光（`getLightBlock > 0`）的非液體方塊就是 false。
  - `legacyCanSeeSky(pos)`：從 pos 往上掃到最高建築高度，沒有任何 `getLightBlock > 0` 的方塊才算看得到天空，等同 1.12.2
    `Chunk.canSeeSky` 的 height map 判定。chunk 未載入時回傳 false。
- 這和同專案 `SolarArrayControllerBlockEntity.moduleSeesSky` 已經使用的作法一致，判定是同步、確定的，不再依賴光照引擎進度。

## 4. 不確定之處

- **抓人候選的玩家篩選**：`SkeletonBossEntity.java:156` 用 `getNearestPlayer(..., 20.0D, true)`，也就是 1.20.1 的
  `NO_CREATIVE_OR_SPECTATOR`。原版 `EntitySkeletonBoss.java:171` 傳的是 `func_184137_a(..., 20.0, false)`。依我對
  1.12.2 `World.getClosestPlayer(x,y,z,dist,boolean)` 的記憶，`false` 對應 `NOT_SPECTATING`（會包含創造模式玩家），
  `true` 才是 `CAN_AI_TARGET`。如果記憶正確，目前移植的行為和原版不同。不過現有測試
  `MobAuditFixGameTests.skeletonBossGrabCandidateDoesNotBecomeAttackTarget` 明確斷言創造模式玩家不能成為候選，
  而且這不是本題的偶發失敗，所以**沒有修改**。CreeperBoss、GalaxySpace 的 Boss 也有同樣的
  `func_184137_a(..., false)` 呼叫，可以一起確認。
- `SolarArrayControllerBlockEntity.moduleSeesSky` 對應的也是 `func_175710_j`（canBlockSeeSky），但它沒有實作海平面以下的分支；
  GalaxySpace 的 `TileEntityPanelController`、`TileEntityWindGenerator` 也用 canBlockSeeSky，我沒有逐一核對它們的移植。這些都沒有動。
- 新的目標 goal 加上 mustReach 之後，Boss 剛生成、還沒著地的那幾 tick 路徑會算不到，可達性結果會被快取約 5–7 次搜尋。
  這和原版機制一致，但鎖定時間會比「只看距離」稍慢。
- `refinerypipeloaderrocketchain` 的 null BlockEntity 只有一筆紀錄，我判定是負載或環境問題，但沒辦法完全排除管線邏輯在極端 tick 延遲下有其他問題。
- 我沒有跑任何編譯或測試，`TargetingConditions.forNonCombat/ignoreLineOfSight/ignoreInvisibilityTesting/selector`、
  `TargetGoal.canAttack`、`BlockState.liquid()` 的簽名是依我對 1.20.1（Forge 47）原始碼的了解寫的。
