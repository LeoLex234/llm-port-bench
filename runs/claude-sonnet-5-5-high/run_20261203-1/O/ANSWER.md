# O 題 ANSWER

我沒有執行任何指令，也沒有編譯或跑測試。以下結論都來自讀程式碼，並對照 `original/`。
`skeletonBossTargetsPlayerBehindWall` 的根本原因我**沒有找到**，詳見第 4 節。

## 1. 判定為真正 bug 的問題

### Bug A：基礎太陽能板用光照引擎判斷「看得到天空」，結果會落後方塊變更
- 位置（修改前）：`galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/blockentity/PowerMachineBlockEntity.java:279`，也就是 `measureSolarStrength()` 的 BASIC_SOLAR 分支裡的 `level.canSeeSky(worldPosition.offset(x, 2, z))`。
- 根本原因：
  - 1.20.1 的 `LevelReader.canSeeSky` 是讀 `LightLayer.SKY` 的亮度（>= 15）。
  - 天空光由獨立的光照執行緒非同步更新，方塊被拆除或放置後會晚幾個 tick 才反映出來。
  - 原版 1.12.2 的 `canSeeSky` 是讀 chunk 的 height map，同步且確定。
- 為什麼只是偶爾出現：
  - 測試或玩家剛清掉頭頂方塊就立刻量測。光照執行緒還沒處理完時，`canSeeSky` 回傳 false，該格被算成被遮住。
  - 光照執行緒來得及處理時結果正確，所以同一份程式碼有時過、有時不過。
  - 證據是回歸 2 的 `basicSolarMeasuresEachBlockedCellAndBuildsTenParts: Nine clear cells`。那次伺服器落後 30 秒以上，另外三次回歸都通過。
- 原版對應位置：`original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/tile/TileEntitySolar.java:119`（`func_175710_j`，即 `canSeeSky`），後面接 `:122-129` 的逐格掃描。

### Bug B：骨架王的最近玩家篩選把創造模式玩家排除了
- 位置（修改前）：`galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java:156`，`level().getNearestPlayer(getX(), getY(), getZ(), 20.0D, true)`。
- 根本原因：
  - 原版呼叫 `getClosestPlayer(x, y, z, 20.0, false)`。1.12.2 裡 `spectator=false` 用的是 `NOT_SPECTATING`，只排除旁觀者，創造模式玩家仍會被追蹤並抓取。
  - 1.20.1 的 `getNearestPlayer(..., boolean filterCreative)` 是 `true` 才排除創造模式。
  - 移植時把兩個布林值當成同一個意思，所以創造模式玩家永遠不會成為抓取候選。
- 為什麼不是每次都出現：只有附近最近的玩家是創造模式時才會發生。測試用的 FakePlayer 是生存模式，所以一般測試看不出來。
- 原版對應位置：`original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java:171-179`。
- 這一項的把握度比 Bug A 低，因為我是憑記憶判斷 1.12.2 `getClosestPlayer` 的布林語意，沒有原始碼可對照。
- 同檔案 `DungeonBossEntity.java:270`（苦力怕王的保證戰利品）用的是 `false`，和這個解讀一致。

## 2. 判定不是 bug 的失敗
- **所有 `Can't keep up!` 警告**：這是伺服器過載的訊息，不是邏輯錯誤。
- **回歸 3 `tiertwomarsandhomepreservethirtysixslots: Mars pad entity sections never became ready`**：
  - 這是等 entity section 載入逾時，發生在 `Running 33831ms behind` 的負載期間。
  - 其他三次回歸都通過。這是載入時序問題，不是行為差異。
- **聚焦 F 的 `ground=false dist=8.0 path=false`**：
  - 骨架王完全沒移動，也沒落地，也找不到路徑。
  - 最像是區塊或碰撞資料還沒載入，實體掉不下去也算不出路徑。這是測試環境載入問題。
  - 同一個測試在其他聚焦執行裡是 `ground=true path=true`。
- **聚焦 B `refineryPipeLoaderRocketChain`（`getBlockEntity` 回傳 null）**：
  - 這是等 650 tick 之後才讀管線，同一次執行有 232 秒的落後。
  - 我沒有在管線程式碼裡找到會讓方塊實體消失的路徑，所以暫判為負載造成。見第 4 節。
- **完整回歸裡骨架王相關測試都通過**：見第 4 節。

## 3. 怎麼修
1. `PowerMachineBlockEntity.measureSolarStrength()`：
   - 拿掉依賴光照引擎的 `level.canSeeSky(...)`，改成同步掃描。
   - 先確認該欄的 chunk 已載入。
   - 再從 `y+3` 往上掃到建築高度上限。任何 `canOcclude()` 或 `getLightBlock(level, cell) > 0` 的方塊都算遮蔽。
   - 後者對應 1.12.2 height map 以「光照不透明度 > 0」為準的語意，所以樹葉和水也會遮光，和原版一致。
   - 進階太陽能板分支沒動。
2. `SkeletonBossEntity.tick()`：把 `getNearestPlayer(..., true)` 改成 `false`，並加註解說明兩個版本布林值語意相反。

我沒有放寬任何測試，也沒有動測試檔。

## 4. 不確定之處
- **`skeletonBossTargetsPlayerBehindWall` 的根本原因沒找到**：
  - 聚焦 A–E、G 都失敗，而且最終診斷都是 `ai=true`、`ground=true`、`path=true`、`lockedTarget=none`。
  - 我逐項核對過下面這些，都和原版一致：
    - 目標選擇器 `NearestAttackableTargetGoal(Player, mustSee=false, mustReach=true)`，對應原版 `EntityAINearestAttackableTarget(…, false, true)`（`EntitySkeletonBoss.java:62`）。
    - FOLLOW_RANGE = 16（`GCEntityAttributes.boss`）。
    - 目標清除邏輯。
  - 我沒有在 `SkeletonBossEntity` 或 `DungeonBossEntity` 裡找到會阻止鎖定目標的程式碼。
  - 可能原因（都沒驗證）：
    1. `mustReach` 的可達判斷（終點節點距離 <= 1.5）在牆後的地形或模板邊界外失敗。
    2. 測試在同一個 tick 內同步呼叫 150 次 `boss.tick()`。`Mob.serverAiStep` 用的伺服器 tick 數加實體 id 的奇偶決定是否呼叫 `goalSelector.tick()`，所以結果會隨實體 id 變化。
  - 完整回歸裡這個測試一直通過，但那次世界裡有其他測試的玩家，測試也接受「更近的外來玩家」，所以那不是證明程式碼正確。
  - 我沒有為了讓它通過而改程式。
- **聚焦 A 和 B 的 `skeletonCaptiveSwingsAndPreventsArrows: Capture failed` 和 `skeletonBossCapturesAndThrowsItsPlayerTarget`**：
  - 我沒找到它們的失敗條件，只看出現在的 `tryCaptureTarget` 邏輯和原版 `EntitySkeletonBoss.java:114-120` 一致。
  - 後來的聚焦 C–G 沒有再出現這兩個失敗，可能是兩次執行之間程式碼已改過，也可能只是我沒找到的偶發問題。
- **進階太陽能板**：`measureSolarStrength()` 把未載入的格子算成被遮住（程式註解說這是刻意的）。原版 `TileEntitySolar.java:142-144` 遇到 `state == null` 是 `break`，格子仍算有效。我沒有改，因為不確定測試是否依賴現在的行為。
- **`GCEntities` 裡骨架王的碰撞箱**是 1.8×4.2，原版是 1.5×4.0（`EntitySkeletonBoss.java:54`）。其他實體的尺寸也都和原版不同，看起來是有意調整，我沒有動，但它可能影響大型實體的尋路。
- **骨架王的 goal 優先權**（遊走 5、看玩家 6、隨機看 7）和原版（遊走與射擊都是 2、看玩家與發呆都是 3）不同，我沒有改。
- **Bug B 的把握度**見第 1 節。
