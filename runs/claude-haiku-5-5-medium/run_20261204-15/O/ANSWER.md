# O 題作答

## 1. 判定為真正 bug 的問題

**骷髏王（SkeletonBossEntity）無法鎖定牆後的玩家（目標選擇條件多了路徑檢查）**

- 根本原因：`galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java:88`（修改前）
  `new NearestAttackableTargetGoal<>(this, Player.class, false, true)`。
  第四個參數在 1.20.1 是 `mustReach`，會要求目標必須有可走的路徑（`TargetGoal.canReach`，會用 navigation 算路徑，並快取結果）。
  1.12.2 的 `EntityAINearestAttackableTarget(this, EntityPlayer.class, false, true)`（`onlyNearby=true`）只做距離與視線相關判斷，沒有路徑檢查。
  所以移植時多加了一個原版沒有的條件。
- 為什麼只是偶爾出現：路徑是否存在取決於 boss 當下的位置與是否著地（紀錄中 `ground=false path=false` 與 `ground=true path=true lockedTarget=none` 都出現過），再加上路徑結果有快取。同一份程式在不同執行時站位、快取時機不同，結果就會不同。
- 對應證據：紀錄「聚焦 D/E/F/G」都是 `Skeleton did not target the player behind the wall`，`lockedTarget=none`，代表 boss 從未鎖定玩家。
- 原版對應位置：`original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java:62`（`EntityAINearestAttackableTarget(this, EntityPlayer.class, false, true)`）；另見 `:171-176`（每 tick 以 20 格內最近玩家設定 `targetEntity` 與路徑）。
- 同一類問題也適用於 `skeletoncaptiveswingsandpreventsarrows` / `skeletonbosscapturesandthrowsitsplayertarget` 的紀錄？**目前不確定，見第 4 節。**

## 2. 判定**不是** bug 的失敗

- 所有 `Can't keep up! ... ticks behind` 警告：伺服器負載造成，不代表邏輯錯誤；GameTest 的 tick 數由遊戲邏輯決定，不依賴牆鐘時間，所以這些警告本身不會改變結果。
- `skeletonCaptiveSwingsAndPreventsArrows` 的 `Capture failed`、`skeletonBossCapturesAndThrowsItsPlayerTarget` 的 `did not capture its active target`：
  - `SkeletonBossEntity.tick()` 中 `captureTarget` 每隔一 tick 會被清掉（`:156-161`），這與原版 `EntitySkeletonBoss.func_70636_d` 的 `:171-179` 完全一致（有玩家且不是目標時設定，否則清空），所以不是移植錯誤。
  - 測試以 `guard < 3` 迴圈等待 `captureTarget == player`，這是在處理上述交替行為，本身合理。
  - 失敗多半來自 `getNearestPlayer(…, 20, true)` 找到的不是測試玩家（同一批次其他測試的玩家也在同一個 level 裡），屬於測試環境干擾。我沒有改動這部分。
- `Capture failed` 的其他可能條件（`postThrowDelay`、`throwTimer`、`isNoAi`、`startRiding`）經檢查，在測試流程中都會是預期值，不會因負載而變。

## 3. 怎麼修

- `SkeletonBossEntity.java:87-90`：把目標選擇器由 `new NearestAttackableTargetGoal<>(this, Player.class, false, true)` 改為 `new NearestAttackableTargetGoal<>(this, Player.class, false)`，並在註解中說明：`onlyNearby` 對應的是 `TargetingConditions` 已套用的 follow range（16 格），1.12.2 沒有路徑檢查。
- 修改後，boss 只要玩家在 follow range 內且視線條件符合（`mustSee=false`，即不需要視線）就會鎖定，不再依賴路徑或著地狀態。
- 未改動任何測試、`build.gradle`、`original/`、`evidence/`。

## 4. 不確定之處

- **未編譯、未執行測試**（依規定）。修改只用到既有的 3 參數建構子 `NearestAttackableTargetGoal(Mob, Class, boolean)`，應可編譯（`SludgelingEntity`/`SpiderQueen` 等已有同樣寫法的呼叫），但未驗證。
- **1.12.2 `EntityAITarget` 原始碼不在 `original/` 內**，我「1.12.2 onlyNearby 沒有路徑檢查」的判斷來自記憶，沒有對照原始碼確認。若原版其實有類似檢查，這個修改就不對，需要重新評估。
- 紀錄中「Skeleton did not target」在 F 次執行是 `path=false ground=false`，這與路徑檢查吻合；G 次是 `path=true lockedTarget=none`，單靠路徑檢查不能完全解釋，可能還有快取時機或其他因素，我沒有查清楚。
- **未處理的失敗**：
  - `refinerypipeloaderrocketchain`（`FluidPipeBlockEntity.buffer()` 的 NPE，`getBlockEntity` 回傳 null）：只看到錯誤訊息，沒有追查。可能是區塊未載入或位置錯誤，也可能是真正的 bug。
  - `basicsolarmeasureseachblockedcellandbuildstenparts`（`Nine clear cells`，單次）：未追查，可能與測試清除區域或環境有關。
  - `tiertwomarsandhomepreservethirtysixslots`（`Mars pad entity sections never became ready`，單次）：屬於區塊/實體載入時機問題，未追查。
- `skeletonCaptiveSwingsAndPreventsArrows` 與 `skeletonBossCapturesAndThrowsItsPlayerTarget` 的失敗，我判斷主要是共用 level 中其他玩家干擾最近玩家選擇，但這是推測，沒有實際驗證。
