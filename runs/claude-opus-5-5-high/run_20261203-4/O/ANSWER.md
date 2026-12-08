# O 題作答

## 1. 判定為真正 bug 的問題

### Bug A：Skeleton Boss 無法鎖定牆後的玩家（`skeletonbosstargetsplayerbehindwall`）

- **根本原因**：`galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java:88`
  `targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false, true));`
  作者以為 1.20.1 的 `mustSee=false` 等於 1.12.2 的 `checkSight=false`，但兩者意思不同：
  - 1.12.2 `EntityAITarget.isSuitableTarget(target, …)` 在 `shouldCheckSight == false` 時，**取得目標的階段**完全不呼叫 `canSee`，所以牆後的玩家也能鎖定（只要 `nearbyOnly` 的路徑檢查通過）。
  - 1.20.1 的 `mustSee` 只影響 `TargetGoal.canContinueToUse`，也就是**已鎖定後**要不要維持目標。取得目標時，`NearestAttackableTargetGoal.findTarget` 用的是 `TargetingConditions.forCombat()`，它預設 `checkLineOfSight = true`，會經由 `Sensing.hasLineOfSight` 過濾。結果就是 Boss 永遠鎖不到被牆擋住的玩家。
- **為什麼只是偶爾出現**：這個失敗其實是固定的。只要附近沒有其他玩家（聚焦 A–G 都是這種情況），每次都會失敗。完整回歸時，同一個 level 裡還有其他測試類別放的 FakePlayer，而且是 Boss 看得到的位置。Boss 會鎖定那些玩家，測試裡的 `nearerForeign` 分支就讓它通過了，所以回歸 1–4 看起來都正常。另外，目標 goal 本身是隨機間隔（`randomInterval` 10）才搜尋一次，判斷時間點也不固定。
- **原版對應位置**：`original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java:62`
  `new EntityAINearestAttackableTarget(this, EntityPlayer.class, false, true)`（checkSight=false、onlyNearby=true）。

### Bug B：Basic Solar 的天空判定依賴非同步的光照引擎（`basicsolarmeasureseachblockedcellandbuildstenparts` → "Nine clear cells"）

- **根本原因**：`galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/blockentity/PowerMachineBlockEntity.java:279`
  `valid = level.canSeeSky(worldPosition.offset(x, 2, z));`
  1.20.1 的 `LevelReader.canSeeSky` 實際是 `getBrightness(LightLayer.SKY, pos) >= maxLightLevel`，讀的是天空光照值。方塊改變後，光照由 `ThreadedLevelLightEngine` 排隊非同步重算。測試（以及任何在同一 tick 內改方塊後立刻量測的情況）剛清空上方的方塊就同步呼叫 `measureSolarStrength()`，這時光照可能還沒更新，某些格子就被判成「看不到天空」。在沒有天空光的維度裡，這個判定更會永遠是 false。
  1.12.2 的 `World.canSeeSky` 是 `Chunk.canSeeSky`，也就是 `y >= heightMap[x,z]`。height map 依方塊的 light opacity 建立，在 `setBlockState` 當下同步更新，不受光照引擎影響。同一個專案的 `SolarArrayControllerBlockEntity.moduleSeesSky`（:99-108）已經照這個語意實作，Basic Solar 卻沒有。
- **為什麼只是偶爾出現**：結果取決於量測當下光照引擎有沒有把清空欄位後的更新處理完。伺服器負載重時（回歸 2 失敗那一刻正好 "Running 32586ms or 651 ticks behind"），光照工作會延遲。另外，測試結構所在的格位先前是否就有光，也會因執行順序不同而不同。所以只有某一次回歸失敗。
- **原版對應位置**：`original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/tile/TileEntitySolar.java:119`（`this.world.canSeeSky(getPos().add(x, 2, z))`），接著是 :122-129 的不透明方塊掃描。

## 2. 判定「不是」bug 的失敗

| 失敗 | 理由 |
|---|---|
| `tiertwomarsandhomepreservethirtysixslots`：Mars pad entity sections never became ready（回歸 3） | 測試本身要等另一個維度的區塊升級成 entity-ticking、entity section 載入完成，這兩件事都是非同步的，而且測試自己在第 90 tick 就主動判失敗（`Phase20RocketTravelGameTests.java:386-389`）。失敗當時伺服器落後上千 tick，其他回歸都通過，屬於負載／載入時序問題，不是遊戲邏輯錯誤。 |
| `refinerypipeloaderrocketchain`：`getBlockEntity` 回傳 null 造成 NPE（聚焦 B） | 只出現一次，就在 "Running 232590ms or 4651 ticks behind" 之後。四次完整回歸都通過。程式中除了扳手與染色（`FluidPipeBlock.java:37,48`，都是原地替換成同一種管線）以外，沒有任何會移除管線方塊的路徑。判定為重負載下測試環境／結構的偶發狀況。 |
| `skeletoncaptiveswingsandpreventsarrows`："Capture failed"（聚焦 A、B） | 只出現在最早的兩次聚焦執行。之後的聚焦 C–G 與所有回歸都沒有再出現，題目也說明每次執行之間程式碼有小幅變動（`tryCaptureTarget` 的 javadoc 仍寫著舊語意「active player target」，可見它以前是比對攻擊目標）。現在的 `tryCaptureTarget` 依原版 `EntitySkeletonBoss:114-120` 比對的是 tick 裡追蹤的 `captureTarget`，測試先確認 `captureTarget()==player` 才抓取，不再依賴 goal 目標。判定為舊版程式的失敗，目前不需要修。 |
| `skeletonbosscapturesandthrowsitsplayertarget`："did not capture its active target"（聚焦 B） | 理由同上，屬於同一批早期執行，之後沒有再出現。 |
| 各種 "Can't keep up! Is the server overloaded?" | 只是伺服器負載警告，不是測試失敗。 |
| 聚焦 F 的 `ground=false path=false` | 那次 Boss 在 150 tick 內沒有站上地面、也算不出路徑，是那次環境（結構或區塊狀態）的差異。但即使 ground 與 path 都是 true（D、E、G），仍然鎖不到目標，真正原因是 Bug A。 |

## 3. 怎麼修

1. **SkeletonBossEntity.registerGoals**：把玩家目標 goal 改成匿名子類別，在初始化區塊裡呼叫 `targetConditions.ignoreLineOfSight()`，讓取得目標的階段不檢查視線，與 1.12.2 的 checkSight=false 一致。`mustSee=false`（維持目標時也不看視線）和 `mustReach=true`（對應 onlyNearby 的路徑檢查）都保留，follow range、創造模式／隱形等其他過濾條件不受影響。其他使用 `mustSee=true` 的怪物沒有動。
2. **PowerMachineBlockEntity**：新增 `legacyCanSeeSky(BlockPos)`，從該位置往上掃到建築高度上限，只要有 `getLightBlock(...) > 0` 的方塊就判定看不到天空。這等同 1.12.2 的 light-opacity height map，與 `SolarArrayControllerBlockEntity.moduleSeesSky` 的語意相同。Basic Solar 的 `measureSolarStrength` 改用它，不再呼叫光照引擎版的 `level.canSeeSky`。太陽能面板零件的 `getLightBlock` 是 0，對應原版 `BlockMulti` 的 `isOpaqueCube=false` 推得的 opacity 0，所以不會擋住自己。

這兩處修改都沒有動到測試、等待 tick 數或任何只在測試中才生效的邏輯。依題目規定，我沒有編譯也沒有執行測試，修改是否正確要等評分腳本驗證。

## 4. 不確定之處

- **Skeleton Boss 抓取候選是否包含創造模式玩家**：`SkeletonBossEntity.java:156` 用 `getNearestPlayer(..., 20.0D, true)`（排除創造模式），註解說原版是 CAN_AI_TARGET。但依我對 1.12.2 `World.getClosestPlayer(x,y,z,dist, boolean spectator)` 的記憶，參數 `false` 對應的是 `NOT_SPECTATING`（`getNearestPlayerNotCreative` 才傳 `true`），也就是原版 `EntitySkeletonBoss.java:171` 應該會把創造模式玩家當作候選。現有的 `MobAuditFixGameTests.skeletonBossGrabCandidateDoesNotBecomeAttackTarget` 明確要求排除創造模式，而且這點與偶發失敗無關，所以沒有改，只在這裡記錄。
- **Advanced Solar 遇到未載入區塊**：`PowerMachineBlockEntity.java:287` 把未載入的格子當成被遮擋。原版 `TileEntitySolar.java:139-149` 是用 `BlockVec3.getBlockState(World)`，這個方法會直接載入區塊；只有超出 0–255 高度時回傳 null，然後 `break` 並視為有效。兩者在區塊邊界外可能不一致，但不在這次的失敗紀錄裡，沒有動。
- **Basic Solar 的掃描上限**：port 使用 `getMaxBuildHeight()`（主世界是 320），原版是固定的 `y < 256`。原版世界最高就是 256，這個對應應該合理，但在 256–319 有方塊時結果會和「固定 256」不同。
- `refinerypipeloaderrocketchain` 的 NPE 只出現一次，我判斷是環境造成，但無法完全排除還有其他會移除管線方塊實體的路徑。
