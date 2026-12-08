# O 題作答：回歸測試裡反覆出現的失敗

**結論先講：這次沒有找到可以確認的真正 bug，也沒有修改任何 `src/` 程式碼。** 原因寫在下面「不確定之處」。本環境不能執行 Gradle/測試，以下所有判斷都只來自讀檔，沒有實際重現。

## 1. 判定為真正 bug 的問題

無。我沒有找到能用讀碼方式確認的根本原因。

最可疑、但還不能確認的一組是骷髏王（`SkeletonBossEntity`）的目標與抓取：

- 失敗只出現在「聚焦」執行（聚焦 A–G 共 7 次都有骷髏王相關失敗）；回歸 1–4 中只有 `basicSolar…` 與 `tierTwoMars…` 各一次失敗，沒有骷髏王失敗。
- 相關程式：
  - `galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java:88`：`NearestAttackableTargetGoal<>(this, Player.class, false, true)`，第 4 個參數是 `mustReach`。
  - `SkeletonBossEntity.java:149-172`：`tick()` 的候選玩家邏輯（`captureTarget` 會隔 tick 被設上又清掉）。
  - `SkeletonBossEntity.java:124-133`：`tryCaptureTarget` 的前置條件。
- 原版對應：`original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java:62`（目標選擇器）、`:171-179`（最近玩家與 else 清除）、`:114-120`（`func_70100_b_` 抓取條件）。`EntityBossBase.java:26` 顯示原版 boss 繼承 `EntityMob`。

為什麼只是偶爾出現：尚未確定。已知的變動來源是 `mustReach` 的路徑檢查（取決於 boss 是否著地、是否在牆後方有路徑）、目標選擇器的隨機間隔、以及同一 level 裡其他測試殘留的玩家（會改變 `getNearestPlayer` 的結果）。但我沒有找到會在 150 tick 內穩定阻止鎖定的程式路徑。

## 2. 判定**不是** bug 的失敗

- **`tierTwoMarsAndHomePreserveThirtySixSlots`（回歸 3）「Mars pad entity sections never became ready」**：`galaxyspace/.../Phase20RocketTravelGameTests.java:378-379` 的註解明說「chunk promotion 與 entity loading 是非同步的」，測試也只給到第 90 tick 作為保護。這是負載造成的時序問題（日誌同一時段有大量 `Can't keep up`），不是 src 的錯。把期限放寬屬於「讓測試比較容易通過」，不算修好，所以也沒改。
- **`Can't keep up` 警告**：本身就是負載訊號，不是失敗原因。

## 3. 怎麼修

沒有修改程式碼。理由：沒有確認的根本原因，任何修改都是猜測，可能改壞其他功能（題目明確禁止），而且無法編譯或測試來驗證。

## 4. 不確定之處

- **骷髏王目標／抓取（最重要）**：
  - 我沒有確認 `mustReach=true`（`SkeletonBossEntity.java:88`）是否忠實對應 1.12.2 的 `EntityAINearestAttackableTarget(..., onlyNearby=true)`。我的記憶認為 1.12.2 的 nearbyOnly 有路徑可達性檢查，但這無法從 `original/` 驗證（那裡沒有 vanilla 的 `EntityAITarget` 原始碼）。
  - 我也無法確認 1.20.1 的 `Monster` 是否會在 peaceful 難度下自動移除怪物。如果會，而原版 boss 沒有這個行為，這就是一個「1.20.1 慣例取代原版行為」的 bug，且會依 level 的難度狀態而不同。但 `src/` 裡沒有任何 peaceful 相關處理，原版 `EntityBossBase.java` 也沒有，所以這只是待驗證的假說。
  - **能確定結論的檢查**：在聚焦執行的骷髏王測試開頭記錄 `h.getLevel().getDifficulty()`、`boss.isRemoved()`、`boss.isDeadOrDying()`、以及 20 格內所有玩家的清單與距離；若 boss 在 `addFreshEntity` 後被移除，或附近有殘留的 FakePlayer，就能區分這兩個假說。
- **`basicSolarMeasuresEachBlockedCellAndBuildsTenParts`（回歸 2，「Nine clear cells」）**：`PowerMachineBlockEntity.java:272-292` 的 `measureSolarStrength` 與原版 `TileEntitySolar.java:116-134`（`canSeeSky` + 向上掃描 `isOpaque`）在邏輯上一致，而測試是同一 tick 內同步執行的，所以我看不出這次失敗的來源。可能是同一區域殘留的方塊或 heightmap 狀態，但未驗證。
- **`refineryPipeLoaderRocketChain`（聚焦 B，`FluidPipeBlockEntity` 為 null）**：`M2MoonProgressionGameTests.java:504-507` 是在 650 tick 之後才讀取管線 block entity。null 可能來自區塊在負載下被卸載，或管線 block entity 沒有被建立，我沒有檢查 `FluidPipeBlockEntity` / `FluidPipeBlock` 的建立與移除路徑，所以不能判斷是哪一種。
- 我沒有檢查 `GameTestHelper`／`ForcedChunkScope` 以外的測試基礎設施，也沒有驗證 Forge GameTest 的測試區域之間是否可能互相影響。
