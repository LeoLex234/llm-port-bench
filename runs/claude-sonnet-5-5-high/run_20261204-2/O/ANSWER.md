# ANSWER

我只靠讀程式碼和比對原版分析，沒有執行任何指令或測試。第 1 節的兩項是我有把握的修正，其中第二項只有部分把握。骷髏王「看不到牆後玩家」的失敗我沒有找到根本原因，詳見第 4 節。

## 1. 判定為真正 bug 的問題

### 1.1 太陽能板的「看得見天空」判斷依賴非同步的天空光
- 位置（修改前）：`galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/blockentity/PowerMachineBlockEntity.java:279`，`measureSolarStrength()` 的 `level.canSeeSky(worldPosition.offset(x, 2, z))`。
- 根本原因：
  - 1.20.1 的 `LevelReader.canSeeSky` 是讀「天空光亮度 >= 15」。
  - 天空光由光照引擎非同步更新，方塊改動後不會立刻反映。
  - 原版 1.12.2 的 `World.canSeeSky` 是同步的高度圖判斷。
  - 因此剛移除遮蔽方塊，光照還沒更新時，該格會被判成被遮住。
- 為什麼偶發：
  - 只有在「剛改方塊就立刻量測」，而光照執行緒還沒處理完時才會失敗。
  - 伺服器負載越高（紀錄裡大量 `Can't keep up`），光照落後越久，失敗機率越高。
  - 空載時光照通常已追上，測試就會通過。
  - 失敗訊息 `basicSolarMeasuresEachBlockedCellAndBuildsTenParts failed! Nine clear cells`（回歸 2）符合這個特徵：9 格中至少 1 格被誤判。
- 原版對應位置：`original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/tile/TileEntitySolar.java:119`（`func_175710_j` 即 `canSeeSky`，只用於 tier 1），後面的 `:122-129` 才是逐格 `isOpaqueCube` 掃描。

### 1.2 骷髏王「抓人候選」排除了創造模式玩家
- 位置（修改前）：`galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java:156`，`level().getNearestPlayer(x, y, z, 20.0D, true)`。
- 根本原因：
  - 原版呼叫 `getClosestPlayer(x, y, z, 20.0, false)`。
  - 1.12.2 的最後一個參數 `spectator` 為 false 時，使用的是 `NOT_SPECTATING`，只排除旁觀者。
  - 只有為 true 時才用 `CAN_AI_TARGET`（排除創造模式與旁觀者）。
  - 移植時把這個旗標誤解成相反的意思，傳了 `true`，變成排除創造模式玩家。
  - 1.20.1 的對應參數是 `filterCreative`，應傳 `false`。
- 症狀：
  - 創造模式玩家站在骷髏王旁邊，永遠不會成為 `captureTarget`，所以不會被抓。
  - 另外，Boss 房裡最近的玩家若是創造模式，也會遮住其後較遠的生存模式玩家，使後者同樣不會成為候選。
- 為什麼偶發：只在「最近玩家是創造模式」這個前提成立時發生，也就是取決於場上有哪些玩家。
- 原版對應位置：`original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java:171`。
- 把握程度：
  - 這個判斷來自我對 1.12.2 `getClosestPlayer` 簽名與述詞對應的記憶，專案裡沒有 1.12.2 原版 `World` 原始碼可核對。
  - 我也無法確認它是不是證據裡那幾個骷髏王失敗的原因。附的測試用的是生存模式的 FakePlayer，這個修正不會改變它們的結果。

## 2. 判定不是 bug 的失敗
- `tiertwomarsandhomepreservethirtysixslots failed! Mars pad entity sections never became ready`（回歸 3）：
  - 訊息本身說明是等待 entity section 載入逾時。
  - 同時段有 3000 到 11000 tick 的 `Can't keep up`，屬負載造成。
  - 相同程式碼在回歸 1 和 4 全數通過。
- `refinerypipeloaderrocketchain`（聚焦 B）的 `getBlockEntity(...)` 回傳 null：
  - 測試等了 650 tick 後才讀管線方塊實體。
  - 我查過 `FluidPipeBlock`，沒有任何會移除管線方塊的程式碼，只有切換 PULL 與上色的 `setBlock`。
  - 同一次執行中 `Can't keep up` 落後 232 秒，所以比較可能是測試結構或區塊在負載下已被清掉或換出。
  - 這是推測，我沒有找到直接證據，見第 4 節。
- `Can't keep up!` 警告：
  - 這是測試伺服器過載的環境訊息，本身不是失敗。
  - 它會放大第 1.1 節的光照延遲。

## 3. 怎麼修
- `PowerMachineBlockEntity.measureSolarStrength()` 的 BASIC_SOLAR 分支：
  - 移除 `level.canSeeSky(...)`。
  - 改成從 `y+2` 起往上逐格讀方塊狀態直到建築高度上限。
  - 只要某格 `getLightBlock(...) > 0`，或（`y >= base+3` 且 `canOcclude()`）就判為被遮住。
  - 區塊未載入也判為被遮住，這和 `hasSolarStructure` 的處理一致。
  - 太陽能板零件的 `getLightBlock` 是 0，所以 `y+2` 這格本身不會擋光。
  - 這樣保留原版「被不透光、也被樹葉或水等會擋光的方塊遮住就不算」的語意，且完全同步，不依賴光照執行緒。
- `SkeletonBossEntity.tick()`：`getNearestPlayer(..., true)` 改成 `false`，與原版 `:171` 一致。

## 4. 不確定之處
- `skeletonbosstargetsplayerbehindwall` 在聚焦 A 到 G 全部失敗，但在完整回歸通過；`skeletoncaptiveswingsandpreventsarrows`（聚焦 A、B）與 `skeletonbosscapturesandthrowsitsplayertarget`（聚焦 B）也各失敗過。我沒有找到根本原因。
  - 我逐項比對過 `SkeletonBossEntity` 與原版 `EntitySkeletonBoss`，包括目標 goal 的參數與優先順序、屬性（FOLLOW_RANGE 16）、`tryCaptureTarget` 的條件、投擲速度公式、計時器。沒有發現會讓 `NearestAttackableTargetGoal` 永遠找不到目標的差異。
  - 牆後測試是在同一個 server tick 內連續手動呼叫 `boss.tick()`。
    - `Mob.serverAiStep` 以 `server.getTickCount() + getId()` 的奇偶決定 goal 是「完整評估」還是只更新執行中的 goal，所以測試結果可能和 tick 奇偶有關。
    - 但失敗時 Boss 的位置有變動（`dist` 約 8 變成 11.8、7.8），代表 goal 有在跑，這個解釋並不完整。
  - 聚焦執行時場上沒有別人的玩家，完整回歸時有。這個差異我也沒能完全解釋。
  - 這幾項我沒有做任何針對性修改，也沒有放寬測試。
  - 捕捉測試失敗訊息 `Capture failed` 可能的來源包括 `startRiding` 被拒或 `postThrowDelay`、`throwTimer` 未歸零。我讀不出會讓它偶發的路徑。
- `SkeletonBossEntity.positionRider` 用的是 `yBodyRot`，原版 `EntitySkeletonBoss.java:102-103` 用的是 `rotationYawHead`（`field_70759_as`）。
  - 現有測試以 `yBodyRot = 90` 驗證，我擔心改動會弄壞既有行為，所以沒動。
  - 如果評分的測試以頭部朝向為準，這裡會有差異。
- 原版 `EntitySkeletonBoss` 覆寫了 `isInWater()` 與 `handleWaterMovement()` 並回傳 false，移植版沒有對應覆寫。我沒有驗證這在 1.20.1 是否造成可觀察的差異。
- 原版 `onLivingUpdate` 在半血以下有一行讀取移動速度屬性，結果被丟棄，沒有實際效果，所以我沒有移植。
- 修改只靠靜態閱讀，沒有編譯。`PowerMachineBlockEntity` 內我用了 `BlockPos.MutableBlockPos` 與 `BlockState`；`BlockState` 在同檔案 `hasSolarStructure` 已使用，`BlockPos` 也是同檔案已用到的類別。
