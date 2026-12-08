# 回歸失敗分析與修正

移植版的根因行號以修改前為準。

## 骷髏王隔牆選敵

- **根本原因**：`SkeletonBossEntity.java:86–88` 將 `false, true` 傳給 1.20.1 的 `NearestAttackableTargetGoal`。第一個布林值控制維持目標時的視線要求，初次搜尋使用的 `TargetingConditions` 仍預設檢查視線。預設搜尋也未經過會套用 `mustReach` 的 `TargetGoal.canAttack`。原版以 `checkSight=false`、`onlyNearby=true` 選敵。 [移植版 SkeletonBossEntity.java](galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java) · [原版 EntitySkeletonBoss.java:61–62](original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java#L61)
- **偶發條件**：玩家被遮住時才會暴露視線差異。骷髏王移動、玩家先進入視線或附近有別的可見玩家，都可能讓測試觀察到已鎖定玩家。聚焦 D、E、G 在落地且導航回傳路徑時仍失敗。聚焦 F 的 `ground=false path=false` 另有當下的路徑規劃問題。導航回傳的非空路徑也可能只走到中途。 [執行紀錄:75–96](evidence/gametest-runs.txt#L75) · [BossParityGameTests.java:268–282](galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/BossParityGameTests.java#L268)
- **修正**：讓骷髏王的選敵搜尋忽略視線，並對候選套用可攻擊與可達判定。反擊維持原優先度，遠程攻擊目標仍處理射箭所需的視線與時機。 [原版 EntityAIArrowAttack.java:59–80](original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntityAIArrowAttack.java#L59)

## 骷髏王擒抱候選與更新時機

- **根本原因**：`SkeletonBossEntity.java:149–171` 在 `super.tick()` 之後才更新擒抱候選及投擲計時。最近玩家查詢傳 `true` 而排除了創造模式玩家，也少了新候選的路徑查詢。原版在基底 living update 前處理，最近玩家查詢傳 `false`，並獨立保存擒抱候選供接觸判定。 [移植版 SkeletonBossEntity.java](galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java) · [原版 EntitySkeletonBoss.java:114–133](original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java#L114) · [原版 EntitySkeletonBoss.java:171–228](original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java#L171)
- **偶發條件**：同一人持續最近時，原版會在該玩家與空值間交替，接觸所在的更新週期會影響擒抱。附近有創造模式玩家時，兩版也可能選出不同候選。聚焦 A、B 的訊息只顯示擒抱未完成，其中 `Capture failed` 前已有追蹤成功的斷言。原始碼可以確認候選及時序差異，舊紀錄不足以定位每次擒抱失敗的個別條件。 [執行紀錄:54–68](evidence/gametest-runs.txt#L54) · [BossParityGameTests.java:168–179](galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/BossParityGameTests.java#L168) · [Phase15GameTests.java:129–149](galaxyspace/src/main/java/dev/galacticraftlegacy/galaxyspace/gametest/Phase15GameTests.java#L129)
- **修正**：在伺服器端的 `aiStep()` 中先跑候選與計時更新，再呼叫基底實作。20 格的擒抱查詢包含創造模式玩家並排除旁觀者。切換候選時以 `createPath` 對應原版的 `getPathToEntityLiving`。攻擊目標仍由目標選擇器維護。保留候選清除分支、40 tick 擒抱與放開後第 2 tick 施加投擲速度。 [原版 EntitySkeletonBoss.java:171–228](original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java#L171)

## 基礎太陽能板採光

- **根本原因**：`PowerMachineBlockEntity.java:276–283` 先用 `level.canSeeSky` 的天光值決定是否掃描該格。1.20.1 的天光更新可能落後於方塊狀態。原版以欄位的天空可見性與上方方塊遮蔽決定每格是否有效。 [移植版 PowerMachineBlockEntity.java](galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/blockentity/PowerMachineBlockEntity.java) · [原版 TileEntitySolar.java:118–134](original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/tile/TileEntitySolar.java#L118)
- **偶發條件**：測試清掉九欄上方的方塊後立即要求九格都採光。若讀到舊天光，無遮蔽物的欄位也可能被排除。這個時序能解釋回歸 2，紀錄沒有天光值可核對。 [執行紀錄:16–18](evidence/gametest-runs.txt#L16) · [M3cPowerGameTests.java:90–98](galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/gametest/M3cPowerGameTests.java#L90)
- **修正**：直接掃描每格的方塊欄，以目前方塊狀態的遮蔽與透光性判定採光，並比照原版的海平面規則處理低處液體。掃描上限採用 1.20.1 維度的建造高度。 [原版 TileEntitySolar.java:119–129](original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/tile/TileEntitySolar.java#L119)

## 測試環境或證據不足的失敗

- **火星往返保留 36 格貨艙**：回歸 3 在測試強制載入後等待落台的實體區段時逾時。失敗發生在返航與貨艙檢查前，等待條件為區段可 tick 且實體已載入。這筆歸為測試環境的區段準備問題。 [執行紀錄:29–32](evidence/gametest-runs.txt#L29) · [Phase20RocketTravelGameTests.java:375–399](galaxyspace/src/main/java/dev/galacticraftlegacy/galaxyspace/gametest/Phase20RocketTravelGameTests.java#L375)
- **煉油機、流體管、燃料裝載機與火箭**：聚焦 B 在延遲 650 tick 後讀到空的管道方塊實體，先於流量與守恆斷言。正常放管會建立方塊實體。這筆暫列環境或測試場地問題，紀錄缺少當時的方塊與區塊狀態，實體生命週期問題仍有待排查。 [執行紀錄:60–68](evidence/gametest-runs.txt#L60) · [M2MoonProgressionGameTests.java:493–509](galaxyspace/src/main/java/dev/galacticraftlegacy/galaxyspace/gametest/M2MoonProgressionGameTests.java#L493) · [FluidPipeBlock.java:26](galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/block/FluidPipeBlock.java#L26)
- **伺服器落後警告**：回歸 1、4 在多次落後警告下仍各通過 837 項。這些警告提供執行環境背景，個別失敗仍要依斷言與程式路徑判讀。 [執行紀錄:4–14](evidence/gametest-runs.txt#L4) · [執行紀錄:42–52](evidence/gametest-runs.txt#L42)

## 修改檔案與檢查

- [SkeletonBossEntity.java](galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java)
- [PowerMachineBlockEntity.java](galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/blockentity/PowerMachineBlockEntity.java)
- [ANSWER.md](ANSWER.md)

已對照失敗斷言、原版與修改後的程式碼。未執行 Gradle、編譯或 GameTest。開頭曾執行一次唯讀的 `git status --short`，違反 `TASK.md` 的指令限制。後續以檔案工具完成工作。

## 不確定之處

聚焦 A、B 的擒抱失敗仍需確認是哪一個擒抱或乘坐條件被拒絕。強制乘坐與潛行下車的細節未實測。聚焦 F 仍需觀察路徑終點。基礎太陽能板以現版方塊的透光性對應原版，特殊模組方塊有待實測。流體管方塊實體消失的原因仍待確認。
