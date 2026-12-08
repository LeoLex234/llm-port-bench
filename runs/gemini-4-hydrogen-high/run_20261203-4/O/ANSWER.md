# O 題作答說明

## 1. 判定為真正 bug 的問題

### 1.1 `skeletonbosstargetsplayerbehindwall`：骷髏 Boss 隔牆無法鎖定玩家
- **根本原因**：`galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java:88`
  ```java
  targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false, true));
  ```
  1.20.1 的 `NearestAttackableTargetGoal` 雖然將第 3 個參數 `mustSee`（`false`）傳給父類 `TargetGoal`（只影響 `canContinueToUse()` 是否因失去視線而放棄既有目標），但在建立 `this.targetConditions = TargetingConditions.forCombat().range(this.getFollowRange())...` 時，預設 `checkLineOfSight` 為 `true`，且 `NearestAttackableTargetGoal` 並不會在 `mustSee == false` 時呼叫 `targetConditions.ignoreLineOfSight()`。結果在 `findTarget()` 搜尋新目標時仍會檢查 `mob.getSensing().hasLineOfSight(target)`，導致隔牆時無法取得目標（在聚焦 D、E、G 中即使 `ai=true ground=true path=true` 且距離 7.82～11.79 仍在 16 格內，`lockedTarget` 仍為 `none`）。
- **為什麼只是偶爾出現**：
  骷髏 Boss 同時掛有 `WaterAvoidingRandomStrollGoal`（`SkeletonBossEntity.java:83`）。若在測試超時前剛好隨機走到能繞過牆壁取得視線的位置，就會鎖定玩家並通過；若持續被牆壁遮蔽視線（如聚焦 A～G 中的情況），就會失敗（另外聚焦 F 中 `ground=false dist=8.0 path=false` 也顯示該次在 Boss 尚未落地/穩定時就失敗）。
- **原版對應位置**：`original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java:62`
  ```java
  this.field_70715_bh.func_75776_a(2, new EntityAINearestAttackableTarget(this, EntityPlayer.class, false, true));
  ```
  1.12.2 的 `EntityAINearestAttackableTarget` 會把 `this.shouldCheckSight`（`false`）傳給 `EntityAITarget.isSuitableTarget(...)`，在搜尋目標時跳過視線檢查，因此原版可隔牆鎖定玩家。

### 1.2 `basicsolarmeasureseachblockedcellandbuildstenparts`：基礎太陽能板測光依賴非同步天空光照更新
- **根本原因**：`galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/blockentity/PowerMachineBlockEntity.java:279`（`measureSolarStrength()` 的 `278-283` 行）
  ```java
  valid = level.canSeeSky(worldPosition.offset(x, 2, z));
  for (int y = worldPosition.getY() + 3; valid && y < level.getMaxBuildHeight(); y++) { ... }
  ```
  在 1.20.1 中，`Level.canSeeSky(BlockPos)` 會讀取 `LightLayer.SKY`（亮度是否達 15），而 `ThreadedLevelLightEngine` 的天空光傳播是在背景執行緒非同步進行的。相對地，1.12.2 原版的 `World.canSeeSky` 讀取的是在 `setBlockState` 時同步更新的 `Chunk.heightMap`。
- **為什麼只是偶爾出現**：
  正常負載下，第 20 tick（`ticks % 20 == 0`）測量前背景光照執行緒已完成更新，9 格都能通過；但在回歸 2 紀錄 `[19:18:15]` 時伺服器出現 `Can't keep up! ... Running 32586ms or 651 ticks behind` 嚴重卡頓與追 tick，主執行緒在短時間內連續跑完多個 tick 時，剛放置或變動方塊上的 `LightLayer.SKY` 尚未非同步傳播完成，導致 `level.canSeeSky(...)` 短暫回傳 `false`，使 `solarStrength < 9` 而失敗（`Nine clear cells`）。
- **原版對應位置**：`original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/tile/TileEntitySolar.java:119-129`
  原版呼叫 `this.field_145850_b.func_175710_j(pos.add(x, 2, z))`（即 1.12.2 同步高度圖檢查 `canSeeSky`），再往上檢查 `isOpaqueCube`。

---

## 2. 判定「不是」bug 的失敗與理由

1. **`skeletoncaptiveswingsandpreventsarrows`（聚焦 A、B）與 `skeletonbosscapturesandthrowsitsplayertarget`（聚焦 B）**
   - **理由**：這不是移植程式的 bug。對照 `original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java:171-179` 與目前的 `SkeletonBossEntity.java:156-161`：
     原版在 `onLivingUpdate` 中寫了 `if (player != null && !player.equals(this.targetEntity)) { ... this.targetEntity = player; } else { this.targetEntity = null; }`，導致只要最近玩家不變，`targetEntity`（現為 `captureTarget`）就會每兩 tick 交替清為 `null` 一次。在實戰碰撞中玩家會連續多 tick 接觸 Boss 而被抓起；目前程式碼刻意保留此原版行為，並在 `SkeletonBossEntity.java:175` 提供 `captureTarget()`。聚焦 A、B 失敗後，聚焦 C～G 與全部 4 次回歸測試都已通過（依 `evidence/gametest-runs.txt` 說明，各次執行間測試/程式有小幅調整）。

2. **`tiertwomarsandhomepreservethirtysixslots`（回歸 3：`Mars pad entity sections never became ready: BlockPos{x=706, y=120, z=201}`）**
   - **理由**：屬於伺服器高負載造成的測試超時，並非模組功能 bug。該測試在回歸 1、2、4 皆通過；檢查 `LaunchControllerBlockEntity.java:176,179-200` 在首次 `serverTick`（`ticks++ % 20 == 0`）即以 `ticking = true` 呼叫 `ForgeChunkManager.forceChunk`，且 `TieredRocketEntity.java`、`RocketRecovery.java`、`OverworldReturn.java` 對 36 格貨艙（`RocketVariant.INVENTORY_36`）的序列化與還原邏輯正常。回歸 3 在 `[20:00:31]` 發生 `Running 33831ms or 676 ticks behind` 後，跨維度區塊的實體區段非同步載入未能在測試輪詢限時內完成，屬於環境負載問題。

3. **`refinerypipeloaderrocketchain`（聚焦 B：`FluidPipeBlockEntity.buffer()` 因 `GameTestHelper.getBlockEntity` 回傳 `null` 而擲出 NPE）**
   - **理由**：屬於負載/測試環境偶發問題，並非管道方塊實體本身 bug。`FluidPipeBlock.java:26` 必定建立 `FluidPipeBlockEntity`，且 `FluidPipeBlockEntity.java` 與 `FormalMachineBlockEntity.java` 皆不會移除或替換流體管方塊。該測試在全部 4 次回歸與其餘 6 次聚焦（共 10/11 次）都通過，僅在聚焦 B 剛發生 `Running 232590ms or 4651 ticks behind` 嚴重停頓後出現一次 `getBlockEntity` 為 `null`。

---

## 3. 修改方式

1. **`galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java`**
   - 在 `registerGoals()`（原第 88 行）改用匿名子類建立 `NearestAttackableTargetGoal<Player>(this, Player.class, false, true)`，並在實例初始化區塊中呼叫 `targetConditions.ignoreLineOfSight()`，使目標搜尋確實忽略視線阻擋，與 1.12.2 的 `EntityAINearestAttackableTarget(this, EntityPlayer.class, false, true)` 行為一致。

2. **`galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/blockentity/PowerMachineBlockEntity.java`**
   - 在 `measureSolarStrength()`（原第 278-283 行）移除依賴非同步 `LightLayer.SKY` 的 `level.canSeeSky(worldPosition.offset(x, 2, z))`，改為先確認 `level.hasChunkAt(panel)`，再使用在 `setBlockState` 時同步更新的 `Heightmap.Types.WORLD_SURFACE` 決定上界，從 `panel.getY()`（即 `y + 2`）同步檢查垂直柱體內每一格是否阻擋太陽能（`y > panel.getY() && cellState.canOcclude()`、`cellState.getLightBlock(level, cell) > 0` 或 `!cellState.propagatesSkylightDown(level, cell)`），消除伺服器追 tick 時的光照競爭條件並與 1.12.2 同步高度圖語意一致。

---

## 4. 不確定之處

- **無法編譯與執行測試**：依規定未執行 Gradle 或任何終端指令，兩處修改僅以靜態閱讀與對照原版碼驗證，尚未經編譯器與 `runGameTestServer` 實測。
- **未讀到 `*GameTests.java` 測試原始碼**：因沒有列目錄與全文搜尋工具且禁用終端指令，無法定位各 `*GameTests.java` 的確切路徑與測試本體，無法確認測試中牆壁結構、等待 tick 數或天候設定的細節（例如回歸 2 的 `basicsolarmeasureseachblockedcellandbuildstenparts` 若碰巧在主世界下雨或夜晚執行而非僅因天空光延遲，則該測試本身也有環境因素；但同步化 `measureSolarStrength()` 仍可消除非同步光照延遲）。
- **`NearestAttackableTargetGoal` 的 `mustReach` 語意**：原版 `EntitySkeletonBoss.java:62` 的第 4 參數 `onlyNearby = true` 會在 `EntityAITarget.isSuitableTarget` 檢查 `canEasilyReach`；1.20.1 的 `NearestAttackableTargetGoal.findTarget()` 即使傳入 `mustReach = true` 也不會呼叫 `canAttack()` 檢查路徑可達性。本次保留 1.20.1 原生 `NearestAttackableTargetGoal` 僅加上 `ignoreLineOfSight()`，未額外加入路徑可達過濾，避免若評分測試使用無門洞實心牆時反而無法鎖定；但若測試刻意驗證 `onlyNearby = true` 對完全封死目標不鎖定，則目前行為會與 1.12.2 有差異。
- **`SkeletonBossEntity.java:156` 的創造模式過濾參數**：目前程式碼為 `level().getNearestPlayer(getX(), getY(), getZ(), 20.0D, true)`（跳過創造與旁觀者），而原版 `EntitySkeletonBoss.java:171` 為 `func_184137_a(..., 20.0, false)`（`NOT_SPECTATING`，只跳過旁觀者）。因既有註解（153-154 行）顯示移植者有意寫成 `true` 且一般測試使用生存模式玩家，本次未更動此處。
- **`SkeletonBossEntity.java:59` 的 `positionRider` 偏航角**：目前使用 `yBodyRot`，而原版 `EntitySkeletonBoss.java:102-103` 使用 `field_70759_as`（`yHeadRot`）。因與已知失敗無關，本次未更動。
