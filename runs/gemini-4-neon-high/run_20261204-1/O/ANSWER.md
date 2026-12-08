# O 題分析與修正報告

## 1. 判定為真正 Bug 的問題

### Bug 1：基本太陽能板天空可見度誤用 1.20.1 非同步天空光照（`basicSolarMeasuresEachBlockedCellAndBuildsTenParts`）

- **根本原因（修改前位置）**：
  `galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/blockentity/PowerMachineBlockEntity.java:272-292`（關鍵行：`:279` `valid = level.canSeeSky(worldPosition.offset(x, 2, z));`）。
  - 在 Minecraft 1.12.2 中，`World.canSeeSky(BlockPos)`（反編譯為 `func_175710_j`）呼叫 `Chunk.canSeeSky`，實際檢查的是 `pos.getY() >= chunk.heightMap[z << 4 | x]`。這個 `heightMap` 在 `setBlockState` 時**同步**依照方塊的 `lightOpacity > 0` 更新，且不依賴維度是否具備天空光。
  - 在 Minecraft 1.20.1 中，`Level.canSeeSky(BlockPos)` 繼承自 `BlockAndTintGetter.canSeeSky`，改為檢查 `getBrightness(LightLayer.SKY, pos) >= 15`，讀取的是**非同步**的 `ThreadedLevelLightEngine` 天空光照緩存（且在沒有 skylight 的維度永遠為 `false`）。
  - 當上方遮蔽方塊被移除後立刻呼叫 `measureSolarStrength()`，非同步光照引擎尚未完成天空光向下傳播時，`level.canSeeSky(...)` 仍會讀到舊的 `< 15` 光照值而回傳 `false`。
  - 同一個 package 的 `SolarArrayControllerBlockEntity.java:99-108`（`moduleSeesSky`）其實已經針對完全相同的 1.12.2 → 1.20.1 `canSeeSky` 差異改用同步掃描 `getLightBlock(level, scan) > 0`，但 `PowerMachineBlockEntity` 仍遺留 `level.canSeeSky(...)`。
- **為什麼只是偶爾出現**：
  - `M3cPowerGameTests.basicSolarMeasuresEachBlockedCellAndBuildsTenParts`（`M3cPowerGameTests.java:89-94`）先用 `clearColumn`（`setBlock(..., AIR, 2)`）清除 `y = 27` 以上的方塊，並在**同一個 tick** 立刻驗證 `machine.measureSolarStrength() == 9`。
  - 若該次執行中測試結構落點上方原本沒有遮蔽地形，或非同步光照執行緒來得及處理完畢，天空光已是 15 就會通過（回歸 1、3、4）；但在高負載或上方原本有遮蔽地形且光照尚未同步完成時（回歸 2 在 `19:18:15` 剛出現 `Running 32586ms or 651 ticks behind`），`level.canSeeSky` 讀到過期光照而回傳 `false`，導致 `measureSolarStrength() < 9` 而觸發 `Nine clear cells` 失敗。
- **1.12.2 原版對應位置**：
  - `original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/tile/TileEntitySolar.java:118-134`（`:119` 呼叫 `this.field_145850_b.func_175710_j(this.func_174877_v().func_177982_a(x, 2, z))`，即 `World.canSeeSky`；接著 `:122-129` 掃描 `y + 3 .. 255` 檢查 `state.getBlock().isOpaqueCube(state)`）。

---

### Bug 2：骷髏 Boss 索敵目標在 1.20.1 仍檢查視線且未檢查可達性（`skeletonBossTargetsPlayerBehindWall`）

- **根本原因（修改前位置）**：
  `galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java:88`：
  `targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false, true));`
  - 在 1.12.2 中，`EntityAINearestAttackableTarget(this, EntityPlayer.class, false, true)` 將 `shouldCheckSight = false` 與 `nearbyOnly = true` 傳給 `EntityAITarget`。索敵時 `EntityAITarget.isSuitableTarget(target, false)` 會因為 `shouldCheckSight == false` 而**跳過 `canSee(target)` 視線檢查**，同時因為 `nearbyOnly == true` 而呼叫 `canEasilyReach(target)` 確認路徑終點距離目標水平不超過 1.5 格（`dx*dx + dz*dz <= 2.25`）。
  - 在 1.20.1 中，`NearestAttackableTargetGoal` 建構子會建立：
    `this.targetConditions = TargetingConditions.forCombat().range(this.getFollowDistance()).selector(pTargetPredicate);`
    其中 `TargetingConditions.forCombat()` 預設 `checkLineOfSight = true`，而且 **`NearestAttackableTargetGoal` 即使收到 `mustSee = false`，也從未呼叫 `targetConditions.ignoreLineOfSight()`**（`mustSee` 只在 `TargetGoal.canContinueToUse()` 被檢查，索敵的 `findTarget()` 完全不管 `mustSee`）。
  - 此外，1.20.1 `NearestAttackableTargetGoal.findTarget()` 只呼叫 `level.getNearestPlayer(this.targetConditions, ...)`，並未呼叫 `TargetGoal.canAttack(...)`，因此 `mustReach = true`（原版 `onlyNearby = true`）在索敵階段也沒有生效。
  - 結果 `SkeletonBossEntity` 在玩家被牆壁遮擋視線時，即使 `ai=true`、`ground=true`、距離在 16 格內且存在繞牆路徑（聚焦 D/E/G 均顯示 `dist=7.82..11.79 path=true lockedTarget=none`），仍無法鎖定牆後玩家。
- **為什麼只是偶爾出現**：
  - 在早期回歸（回歸 1–4）時，舊版實作曾在 `tick()` 中強行呼叫 `setTarget(...)`（見 `BossParityGameTests.java:271`、`Phase15GameTests.java:132` 註解），因此掩蓋了 `NearestAttackableTargetGoal` 無法隔牆索敵的問題。
  - 移除該非原版 hook 後，聚焦 A–G 幾乎必敗；之所以仍可能偶爾通過，是因為測試裡的牆壁只有 3 格寬（`dx = -1..1`），在 150 tick 內 `WaterAvoidingRandomStrollGoal` 偶爾會讓 Boss 側走到牆邊獲得視線，或在混合執行時有其他測試的 `FakePlayer` 位於視線內且更近（`nearerForeign`）。
- **1.12.2 原版對應位置**：
  - `original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java:62`：
    `this.field_70715_bh.func_75776_a(2, new EntityAINearestAttackableTarget(this, EntityPlayer.class, false, true));`

---

## 2. 判定**不是** Bug 的失敗與理由

### (1) `tierTwoMarsAndHomePreserveThirtySixSlots`（回歸 3：`Mars pad entity sections never became ready: BlockPos{x=706, y=120, z=201}`）
- **測試位置**：`galaxyspace/src/main/java/dev/galacticraftlegacy/galaxyspace/gametest/Phase20RocketTravelGameTests.java:101-106,368-395` 及 `ForcedChunkScope.java`。
- **判定理由（伺服器高負載造成的環境逾時，非產品程式碼 bug）**：
  - 該測試在回歸 1、2、4 全部通過；唯獨在回歸 3 失敗，且失敗當下伺服器嚴重過載（`20:00:31` 落後 33.8 秒 → `20:02:19` 落後 93.3 秒 / 1866 ticks）。
  - 失敗點位於 `roundTrip` 的等待迴圈（`:377-392`），這段期間**完全沒有執行任何模組的產品邏輯**，僅透過 `ForcedChunkScope` 呼叫原版 `ServerLevel.setChunkForced` 並輪詢原版 `target.isPositionEntityTicking(marsPad) && target.areEntitiesLoaded(ChunkPos.asLong(marsPad))`。在伺服器嚴重卡頓時，原版火星維度非同步區塊生成（5×5 區塊光環升至 level 31）與 `PersistentEntitySectionManager` 實體區段載入未在 90 tick 內完成。
  - 同一批次中呼叫完全相同 `roundTrip(...)` 的 `tierThreeMarsAndHomePreserveFiftyFourSlots` 亦正常通過，且 `phase8_empty.snbt` 尺寸為 `40×10×40` 不存在 `ForcedChunkScope` 區塊衝突。

### (2) `skeletonCaptiveSwingsAndPreventsArrows`（聚焦 A、B：`Capture failed`）與 `skeletonBossCapturesAndThrowsItsPlayerTarget`（聚焦 B：`Skeleton Boss did not capture its active target`）
- **測試與產品位置**：
  - `galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/BossParityGameTests.java:168-200`
  - `galaxyspace/src/main/java/dev/galacticraftlegacy/galaxyspace/gametest/Phase15GameTests.java:129-152`
  - `galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java:124-133,156-161`
  - 原版：`original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java:114-120,171-179`
- **判定理由（原版既定行為；問題出在聚焦 A/B 當時的測試寫法，且目前測試碼已補修正）**：
  - 原版 1.12.2 `EntitySkeletonBoss.java:171-179` 每 tick 執行：
    ```java
    if (player != null && !player.equals(this.targetEntity)) {
       if (this.getDistanceSq(player) < 400.0) { ... this.targetEntity = player; }
    } else {
       this.targetEntity = null;
    }
    ```
    這會導致 `targetEntity` 必然在奇數 tick 為 `player`、偶數 tick 被清空為 `null`；且 `:115` 要求 `!isAIDisabled()`。
  - `SkeletonBossEntity.java:156-161` 與 `:124-133` 忠實還原了這段原版邏輯（`MobAuditFixGameTests.java:104-166` 也明確驗證了這點）。
  - 聚焦 A、B 失敗是因為當時測試在移除了舊的 `boss.setTarget(player)` 後，直接跑偶數次（20 次）`boss.tick()`（剛好落在 `captureTarget == null` 的偶數 tick，且 `BossParityGameTests` 當時尚未 `setNoAi(false)`）。目前程式碼中兩個測試都已補上 `for (int guard = 0; boss.captureTarget() != player && guard < 3; guard++) boss.tick();` 與 `boss.setNoAi(false)`，聚焦 C–G 皆穩定通過。若為了避開震盪而改動 `SkeletonBossEntity`，反而會違背 1.12.2 原版行為。

### (3) `refineryPipeLoaderRocketChain`（聚焦 B：`Cannot invoke "FluidPipeBlockEntity.buffer()" because the return value of "GameTestHelper.getBlockEntity(BlockPos)" is null`）
- **測試與產品位置**：
  - `galaxyspace/src/main/java/dev/galacticraftlegacy/galaxyspace/gametest/M2MoonProgressionGameTests.java:492-511`（錯誤在 `:507`）
  - `FluidPipeBlock.java`、`FluidPipeBlockEntity.java`、`GCBlocks.java:114-115`、`GCBlockEntities.java:55-56`、`FormalMachineBlockEntity.java`、`LandingPadFullBlock.java`、`TieredRocketEntity.java`。
- **判定理由（非 `FluidPipe` / 精煉機 / 裝填機 / 火箭鏈的產品邏輯 bug，屬極端負載／測試環境干擾）**：
  - 該測試在全部 4 次完整回歸（回歸 1–4）皆通過，僅在聚焦 B 於伺服器嚴重卡頓 232.6 秒（4651 ticks behind）後單次失敗。
  - 在 MC 1.20.1 中，`GameTestHelper.getBlockEntity(pos)` 呼叫 `Level.getBlockEntity(absPos)` → `LevelChunk.getBlockEntity(pos, IMMEDIATE)`；只要該座標仍在世界高度內、位於 Server thread、且方塊仍是 `FluidPipeBlock`（`hasBlockEntity() == true`，且 `GCBlockEntities.FLUID_PIPE` 正確綁定 `GCBlocks.FLUID_PIPE`），就必定回傳非 null 的 `FluidPipeBlockEntity`。
  - 檢視 `FluidPipeBlock`、`FluidPipeBlockEntity`、`FormalMachineBlockEntity`（Refinery / Fuel Loader）、`LandingPadFullBlock` 與停在發射台未點火的 `TieredRocketEntity`，皆沒有任何路徑會破壞、移除或替換 `(3..5, 1, 2)` 的 `FluidPipeBlock`（且 `FluidPipeBlock` 的 `Properties.of()` 預設 `blocksMotion = true`、`replaceable = false`、`ignitedByLava = false`，不會被水、岩漿或落砂沖毀）。因此沒有理由修改這些產品類別。

---

## 3. 修正方式

### (1) `galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/blockentity/PowerMachineBlockEntity.java`
- 新增私有方法 `cellSeesSky(BlockPos pos)`，比照 `SolarArrayControllerBlockEntity.moduleSeesSky` 與 1.12.2 `World.canSeeSky` 語意：
  - 先檢查 `level == null || !level.hasChunkAt(pos) || level.isOutsideBuildHeight(pos)`（避免強制載入未載入區塊）。
  - 直接讀取該柱所在 `chunk`，從 `pos.getY()`（即 `worldPosition.getY() + 2`，對應 `SolarPanelPartBlock`，其 `getLightBlock` 已回傳 `0`）向上掃描至 `level.getMaxBuildHeight()`，只要任一方塊 `getLightBlock(level, scan) > 0` 即回傳 `false`，否則回傳 `true`。
- 在 `measureSolarStrength()` 的 `PowerMachineKind.BASIC_SOLAR` 分支中，將原本的 `level.canSeeSky(worldPosition.offset(x, 2, z))` 改為 `cellSeesSky(worldPosition.offset(x, 2, z))`，並保留後續 `y = worldPosition.getY() + 3` 起的 `canOcclude()` 檢查，完全對應 1.12.2 `TileEntitySolar.java:119-129`。

### (2) `galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java`
- 在 `registerGoals()` 中將原本的 `new NearestAttackableTargetGoal<>(this, Player.class, false, true)` 改為覆寫的匿名子類 `NearestAttackableTargetGoal<Player>`：
  - 在初始化區塊呼叫 `this.targetConditions.ignoreLineOfSight();`，使索敵條件與 1.12.2 `EntityAINearestAttackableTarget(..., checkSight=false, ...)` 一致，不再於 `findTarget()` 檢查視線（同時維持 `mustSee = false` 讓 `canContinueToUse()` 也不因失視而丟失目標）。
  - 覆寫 `findTarget()`：在 `super.findTarget()` 找到最近玩家後，補做 `this.mob.isWithinRestriction(this.target.blockPosition())` 與 `canReachTarget(this.target)` 檢查（呼叫 `mob.getNavigation().createPath(candidate, 0)` 並檢查 `endNode` 滿足 `(dx * dx + dz * dz) <= 2.25D`，對應 1.12.2 `EntityAITarget.canEasilyReach` / 1.20.1 `TargetGoal.canReach`）。若不可達則將 `this.target` 設為 `null`，忠實還原原版 `onlyNearby = true` 的語意，同時避免將 `TargetGoal.reachCacheTime` 疊加在 `randomInterval` 上造成剛落地時被長時間快取誤判。

---

## 4. 不確定之處

1. **`refineryPipeLoaderRocketChain` 在聚焦 B 中管線方塊消失的確切外部肇因**：
   靜態閱讀所有相關產品類別可確認管線／精煉機／裝填機／發射台／未點火火箭本身不會讓 `(3..5, 1, 2)` 的 `FluidPipeBlockEntity` 變為 `null`；但因規則不可執行測試，且 `evidence/gametest-runs.txt` 只有摘錄日誌，無法事後還原在聚焦 B 長達 232 秒過載與 650 tick 等待期間，究竟是同批次（`defaultBatch`）中哪一個外部實體／爆炸／測試環境因素清掉了其中一格管線方塊（`FluidPipeBlock` 的防爆抗性僅 `0.1F`）。
2. **`SkeletonBossEntity` 多玩家與不可達目標的細部邊界**：
   目前 `findTarget()` 是先由 `super.findTarget()` 取得最近的可攻擊玩家，再檢查 `canReachTarget`。如果同時有兩名玩家在 16 格內，較近的玩家完全被封死不可達、較遠的玩家可達，本次搜尋會將 `target` 清空而不會自動退而求其次選較遠的玩家（原版 1.12.2 `World.getNearestAttackablePlayer` 依 `playerEntities` 清單順序迭代，且共用單一 `targetSearchStatus` 快取，當不可達玩家排在前面時同樣會拒絕後面的玩家）。另外，本次直接呼叫 `canReachTarget` 而未複製 `TargetGoal` 的 `10..14` 次負面快取，是因為 `NearestAttackableTargetGoal` 本身已由 `randomInterval` 節流（平均約 10 tick 一次），疊加 `reachCacheTime` 反而在剛生成尚未 `onGround` 時會卡住 50–70 tick；但在極端情境下若有測試依賴原版 `targetSearchDelay` 快取行為，兩者會有細微差異。
3. **其他模組實體的 `mustSee = false` 遺留（未改動）**：
   檢查其他實體時發現 `SlimelingEntity.java:103` 的 `new NonTameRandomTargetGoal<>(this, SludgelingEntity.class, false, entity -> true)` 也繼承自 `NearestAttackableTargetGoal` 並傳入 `mustSee = false`，理論上同樣會受 1.20.1 `TargetingConditions.forCombat()` 預設檢查視線的影響；因該實體未出現在 `evidence/gametest-runs.txt` 的失敗紀錄中，且不在本次失敗證據範圍內，故未貿然修改。
4. **未經編譯與實跑驗證**：
   依題目規則未執行 Gradle 編譯或 `runGameTestServer`，兩處改動的語法、Mojmap 1.20.1 / Forge 47 API 簽章與邊界條件均以人工逐行核對完成（`PowerMachineBlockEntity.cellSeesSky` 與同套件 `SolarArrayControllerBlockEntity.moduleSeesSky` 寫法一致；`SkeletonBossEntity` 使用的 `targetConditions.ignoreLineOfSight()`、`findTarget()`、`isWithinRestriction`、`createPath`、`getEndNode` 均為 1.20.1 Mojmap 既有 API）。
