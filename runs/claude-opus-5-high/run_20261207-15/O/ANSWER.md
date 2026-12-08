# O 題作答：回歸測試裡反覆出現的失敗

行號一律以**修改前**的檔案為準。原版路徑省略共同前綴 `original/`。

---

## 1. 我判定為真正 bug 的問題

### Bug A — 骷髏王的索敵在 1.20.1 仍然要求視線（`skeletonbosstargetsplayerbehindwall` 的根因）

* **根本原因**：`galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java:88`

  ```java
  targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false, true));
  ```

  註解寫對了原版語意（`checkSight=false, onlyNearby=true`），但這個對應在 1.20.1 是不成立的：
  1.12.2 的 `EntityAINearestAttackableTarget` 把視線檢查放在 `EntityAITarget.isSuitableTarget()` 裡，
  只有 `shouldCheckSight == true` 才呼叫 `getEntitySenses().canSee(target)`；`checkSight=false` 時
  取得目標完全不看視線（`nearbyOnly` 只做 `canEasilyReach` 的路徑檢查）。
  1.20.1 的 `NearestAttackableTargetGoal` 則是在建構子裡建立
  `TargetingConditions.forCombat().range(getFollowDistance()).selector(...)`，而 `TargetingConditions`
  的 `checkLineOfSight` 預設為 `true`，`findTarget()` → `getNearestPlayer(targetConditions, ...)` 每次都會做
  `getSensing().hasLineOfSight()`。`mustSee=false` 只影響「已鎖定後幾 tick 沒看到才放棄」，**不會**關掉取得目標時的視線過濾。
  結果：移植版的王隔著牆永遠鎖不到玩家，和原版相反。

* **為什麼只是偶爾出現**：
  * 王身上有 `WaterAvoidingRandomStrollGoal`（優先度 5，速度 1.0）。測試牆只有 3 格寬，王在 150 tick 內常會晃到牆邊外側，
    一旦取得視線就立刻鎖定 → 這一輪就過了。紀錄裡同一個測試的 `dist` 從 7.8 / 8.06 到 11.8 都有，正是王在亂走。
  * 完整回歸（837 個測試）時其他命名空間的測試玩家和這個王共用同一個世界；測試本身接受「更近的外來玩家」
    （`BossParityGameTests.java:277-278` 的 `nearerForeign`），只要剛好有一個看得到的外來玩家更近，測試就綠燈。
    這就是「回歸 1/4 全過、聚焦 A–G 幾乎每次都掛」的原因。
  * `聚焦 F` 的 `ground=false ... path=false` 是測試自己的擺位問題（王懸空、沒有路徑），
    那種情況連原版的 `onlyNearby=true`（`canEasilyReach`）也不會鎖定，和本 bug 無關。

* **原版對應位置**：`Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java:62`
  （`new EntityAINearestAttackableTarget(this, EntityPlayer.class, false, true)`）。

---

### Bug B — 基礎太陽能板用 1.20.1 的 `Level.canSeeSky()`（讀的是非同步天光），不是原版的高度圖

* **根本原因**：`galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/blockentity/PowerMachineBlockEntity.java:279`

  ```java
  valid = level.canSeeSky(worldPosition.offset(x, 2, z));
  ```

  1.12.2 `World.canSeeSky(BlockPos)`（`func_175710_j`）→ `Chunk.canSeeSky()` 比的是 **chunk 的 heightMap**，
  而 heightMap 是用 `getLightOpacity() != 0` 維護、在 `setBlockState` 當下就同步更新的，所以是確定性的。
  1.20.1 的 `LevelReader.canSeeSky(pos)` 定義是 `getBrightness(LightLayer.SKY, pos) >= 15`，
  讀的是 `ThreadedLevelLightEngine` 的結果：方塊變動後的天光更新是丟到光照執行緒排隊、由 chunk source 的 tick 消化的，
  同一 tick 內讀到的可能還是舊值。

* **為什麼只是偶爾出現**：這是和光照執行緒的競賽。伺服器空閒時光照幾乎馬上算完，測試讀到的是 9 格全亮；
  但紀錄裡每輪都有 `Can't keep up!`（最多落後一萬多 tick），光照任務大量積壓，清空柱狀空間後立刻讀就會拿到舊的天光值 →
  `measureSolarStrength()` 少算格數，`回歸 2` 的 `basicsolarmeasureseachblockedcellandbuildstenparts failed! Nine clear cells` 就是這樣來的。
  （另外，如果維度沒有 skylight，`canSeeSky` 會永遠是 false，基礎太陽能板會完全不發電——同一個 bug 的另一面。）
  本專案自己的另一個實作早就避開了這個陷阱：`SolarArrayControllerBlockEntity.java:99-108`（`moduleSeesSky`）
  的註解明講「1.12 World.canSeeSky uses the column's light-opacity height」，並且是自己掃整根柱子的 `getLightBlock()`。

* **原版對應位置**：`Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/tile/TileEntitySolar.java:119`
  （`func_175710_j(pos + (x,2,z))`），後面接著 `:122-129` 由 y+3 往上檢查 `isFullBlock`。

---

### Bug C — 抓人候選者把創造模式玩家排除了（`false` 被寫成 `true`）

* **根本原因**：`galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java:156`

  ```java
  Player nearest = level().getNearestPlayer(getX(), getY(), getZ(), 20.0D, true);
  ```

  原版是 `world.getClosestPlayer(x, y, z, 20.0, false)`。這個布林在兩個版本的語意完全一樣
  （1.12.2：`spectator ? EntitySelectors.CAN_AI_TARGET : EntitySelectors.NOT_SPECTATING`；
  1.20.1：`pCreativePlayers ? EntitySelector.NO_CREATIVE_OR_SPECTATOR : EntitySelector.NO_SPECTATORS`），
  也就是 `false` = 只排除旁觀者、**創造模式玩家仍然算**；`true` 才是連創造模式一起排除。
  移植版傳 `true`，所以創造模式玩家永遠不會成為 `targetEntity`（抓人候選），`playerTouch` → `tryCaptureTarget` 也就一定失敗。
  旁邊的程式碼都沒有這個問題，同一個 API、同一個原版寫法在
  `DungeonBossEntity.java:270`（註解還寫 "nearest non-spectator"）、`DungeonBossSpawnerBlockEntity.java:59`、
  `JuicerEntity.java:86` 都是 `false`，只有這一行是 `true`，而 `:153-155` 的註解主張原版用的是 `CAN_AI_TARGET`——
  和它自己引用的 `:171` 相矛盾。

* **為什麼只是偶爾出現**：只有當 20 格內最近的玩家是創造模式時才看得出差別。
  `GameTestHelper.makeMockPlayer()` 造出來的玩家 `isCreative()` 回傳 `true`，用它跑抓人測試就必定失敗
  （`聚焦 A` 的 `Capture failed`、`聚焦 B` 的 `Skeleton Boss did not capture its active target`，
  而 `Phase15GameTests.java:132` 的註解也說「舊版測試用的是 mockPlayer」）；
  改用 Forge `FakePlayer`（預設生存模式）之後同一段程式碼就看不出問題了，所以後面幾輪聚焦執行沒再出現。
  混合執行時，附近有沒有別的測試的玩家、那些玩家是什麼模式，也會讓候選者在兩種實作下指向不同的人。

* **原版對應位置**：`Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java:171`
  （候選者的取得）與 `:114-120`（抓人條件 `entityPlayer.equals(this.targetEntity)`）。
  同一個呼叫在 `planets/mars/entities/EntityCreeperBoss.java:139,192`、
  `GalaxySpace-1.12.2-2.2.0/.../ceres/entities/EntityBossBlaze.java:184`、
  `.../io/entities/EntityBossGhast.java:137` 也全部是 `false`。

---

## 2. 我判定**不是** bug 的失敗

1. **所有 `Can't keep up! Is the server overloaded?`**：純粹是測試機負載。全綠的回歸 1、4 一樣每輪都有，
   甚至有落後 10,720 tick 的紀錄，和程式邏輯無關（但它是 Bug B 浮現的觸發條件）。

2. **`tiertwomarsandhomepreservethirtysixslots failed! Mars pad entity sections never became ready: BlockPos{...}`（回歸 3）**：
   測試自己的等待期限到了。`galaxyspace/.../gametest/Phase20RocketTravelGameTests.java:378-389` 的註解就寫著
   「chunk promotion and entity loading are asynchronous」，它在 `onEachTick` 裡等
   `isPositionEntityTicking` / `areEntitiesLoaded`，並在第 90 tick 前主動失敗以便執行清理。
   嚴重落後時強制載入的 chunk 無法在 90 tick 內升級到 entity-ticking，產品程式碼沒有參與這個判斷。

3. **`refinerypipeloaderrocketchain failed! ... getBlockEntity(...) is null`（聚焦 B）**：
   失敗點在 `galaxyspace/.../gametest/M2MoonProgressionGameTests.java:507`，是測試在 650 tick 後才回頭讀
   `(3..5, 1, 2)` 的管線 BlockEntity。我找不到任何會把 `FluidPipeBlockEntity` 移除的程式路徑
   （`FluidPipeBlock` 只用 `level.setBlock(pos, 同一個 Block 的其他 state, 3)`，1.20.1 在同一個 Block 之間換 state 會保留 BE），
   因此判定是長時間等待後該位置的 chunk/BE 在讀取時已不可用的環境問題，只出現過一次。詳見第 4 節。

4. **`聚焦 F` 的 `skeletonbosstargetsplayerbehindwall ... ground=false path=false`**：
   和 Bug A 是同一個測試，但那一輪的失敗原因是王懸空、到玩家沒有路徑；
   原版的 `onlyNearby=true`（`canEasilyReach`）在沒有路徑時同樣不會鎖定目標，所以那一輪的失敗本身不是行為差異。

---

## 3. 怎麼修

三處修改，全部在 `src/` 底下，沒有動測試、`build.gradle`、`original/`、`evidence/`。

1. **Bug A** — `SkeletonBossEntity.java`：把目標 goal 換成一個私有巢狀類別，建構時關掉 1.20.1 多出來的視線過濾，
   其他條件（`mustSee=false`、`mustReach=true`、預設 10 的 randomInterval）全部保持和原版一致：

   ```java
   targetSelector.addGoal(2, new SightlessPlayerTargetGoal(this));
   ...
   private static final class SightlessPlayerTargetGoal extends NearestAttackableTargetGoal<Player> {
       private SightlessPlayerTargetGoal(SkeletonBossEntity boss) {
           super(boss, Player.class, false, true);
           targetConditions.ignoreLineOfSight();
       }
   }
   ```

   這樣「取得目標不看視線、但要有可走到的路徑」就和 `EntitySkeletonBoss:62` 一致；
   沒有碰 `tick()`（原版 `:171-176` 從來不會在 tick 裡強制 `setTarget`），也沒有放寬任何測試條件。

2. **Bug B** — `PowerMachineBlockEntity.java`：基礎太陽能板的那一格改成掃柱子的光學不透明度，
   和同專案的 `SolarArrayControllerBlockEntity.moduleSeesSky` 用同一種寫法（等價於 1.12.2 的 heightMap 判斷，且與光照執行緒無關）：

   ```java
   valid = columnSeesSky(worldPosition.offset(x, 2, z));
   ...
   private boolean columnSeesSky(BlockPos pos) {
       if (!level.hasChunkAt(pos) || level.isOutsideBuildHeight(pos)) return false;
       var chunk = level.getChunkAt(pos);
       for (int y = pos.getY(); y < level.getMaxBuildHeight(); y++) {
           BlockPos scan = new BlockPos(pos.getX(), y, pos.getZ());
           if (chunk.getBlockState(scan).getLightBlock(level, scan) > 0) return false;
       }
       return true;
   }
   ```

   `TileEntitySolar:122-129` 原本由 y+3 往上檢查 `isFullBlock` 的迴圈原樣保留；
   進階太陽能板（射線）那一支完全沒動。注意太陽能板自己的面板方塊 `SolarPanelPartBlock`
   已經是 `getLightBlock() == 0`、`propagatesSkylightDown() == true`，所以 y+2 這一格不會被自己擋住
   （這也是為什麼不能改用 `Heightmap.Types.MOTION_BLOCKING`——面板會擋住移動，會把 9 格全判成遮蔽）。

3. **Bug C** — `SkeletonBossEntity.java`：`getNearestPlayer(..., 20.0D, true)` → `false`，
   並把那段誤導的註解改成原版實際的 `EntitySelectors.NOT_SPECTATING` 語意。其餘抓人/丟人流程（40 tick、
   `postThrowDelay` 20→18、候選者每隔一 tick 歸零的原版怪癖）一律沒動。

---

## 4. 不確定之處

1. **Bug C 與附帶測試直接衝突（三項修改中我最沒把握的一項）**：
   `galacticraft/.../common/entity/MobAuditFixGameTests.java:112-114`
   （`skeletonBossGrabCandidateDoesNotBecomeAttackTarget`）明確斷言
   「Creative player became the grab candidate」為失敗，註解也宣稱 `EntitySkeletonBoss:171-179` 用的是 `CAN_AI_TARGET`。
   我選擇依照原版那一行實際傳入的 `false`、以及本專案其他三處一致的對應來改，因為題目要求以原版行為為準、
   且附帶測試不列入評分。**如果評分的 parity 測試反而要求排除創造模式玩家，只要把那一行的 `false` 改回 `true` 即可，
   不影響 Bug A 與 Bug B 的修正。**

2. **`positionRider` 用 `yBodyRot`，原版用 `rotationYawHead`**：
   `SkeletonBossEntity.java:57-63`（修改前）以 `yBodyRot` 計算被抓玩家的擺盪位置，
   但 `EntitySkeletonBoss.java:100-109` 用的是 `field_70759_as`（= `rotationYawHead`，身體朝向是 `field_70761_aq`）。
   頭和身體的朝向在遊戲中經常不同（王身上有 `LookAtPlayerGoal`），所以這是一個真實的差異。
   我沒有改：紀錄裡沒有任何相關失敗，而 `BossParityGameTests.java:180-188` 是以 `yBodyRot` 寫死期望值的，
   在無法編譯驗證的情況下我不想同時翻動兩件事。**這是我最懷疑還沒修好的地方。**

3. **進階太陽能板遇到未載入 chunk 的處理**：`PowerMachineBlockEntity.java:286-287`（修改前）把未載入的格子當成「被遮蔽」。
   原版 `BlockVec3.getBlockState`（`api/vector/BlockVec3.java:72-102`）是用 `world.getChunk()`（會同步載入），
   只有 y 超出 0..255 或座標越界才回傳 null，而回傳 null 時 `TileEntitySolar:142-144` 是 `break` → 該格算「晴空」。
   嚴格說移植版兩邊都不一樣（原版會載入 chunk 並看真正的方塊）。我沒有改：改成同步載入 chunk 在 1.20.1 是危險的，
   而改成「未知 = 晴空」則會讓發電量隨 chunk 載入狀態跳動。這一點若評分有涵蓋，可能還需要調整。

4. **`RangedAttackGoal` 與原版 `EntityAIArrowAttack` 的差異**：原版（`EntityAIArrowAttack.java:59-85`）每 tick 都
   `tryMoveToEntityLiving`、開火前同時檢查距離與視線；1.20.1 的 `RangedAttackGoal` 在進入射程且連續看到 5 tick 後會停止導航，
   且開火只檢查視線。這影響的是移動手感而非命中判定，紀錄裡也沒有對應失敗，所以沒有動。

5. **goal 優先度編號**：原版是 `ArrowAttack=2, Wander=2, WatchClosest=3, LookIdle=3`，移植版是 `2/5/6/7`。
   相對壓制關係一致，只有 1.12.2「同優先度且 mutex 衝突時先啟動者可繼續跑」這種細節不同，判定可忽略，沒有動。

6. **`EntitySelectors.field_180132_d` 的真名無法從提供的素材確認**：
   `EntitySkeletonBoss.java:159`（成就觸發迴圈）用的是這個欄位，移植版 `triggerFindMoonBoss` 把它當成 `NOT_SPECTATING`
   （只排除旁觀者）。若它其實是 `CAN_AI_TARGET`，那段就該連創造模式一起排除。
   因為 `original/` 裡只有這一處引用、無法交叉比對，而且原版的判定條件本身幾乎不會發成就（`:136-139` 註解也說明了），
   影響極小，我沒有動。注意這和第 1 點是**不同**的程式路徑：Bug C 的依據是 `World.getClosestPlayer` 自己的布林語意，
   不依賴這個欄位的真名。

7. **`refinerypipeloaderrocketchain` 的 NPE**：我把它列為環境問題，但我只檢查了 `FluidPipeBlock` /
   `FluidPipeBlockEntity` 不會自己移除 BlockEntity，並沒有把整個流體管網在 650 tick 尺度上的狀態機看完。
   如果這個失敗之後還會重現，值得從「該 chunk 在測試結束前是否一直保持載入」開始查。

8. **全部修改都只經過閱讀審查**：依題目規則我沒有執行 Gradle／Java／git，也沒有編譯或跑測試。
   Bug A 的修法用到兩個 1.20.1 API 細節：`NearestAttackableTargetGoal` 的 `protected TargetingConditions targetConditions`
   欄位與 `TargetingConditions.ignoreLineOfSight()`。若編譯環境的對應名稱不同，等價的替代做法是在子類別覆寫
   `findTarget()`，用 `level().getNearestPlayer(...)` 自己挑最近的玩家後 `setTarget(...)`。
