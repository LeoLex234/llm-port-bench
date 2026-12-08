# N 題作答：骷髏王隔牆不鎖定

## 1. 原因（以修改前檔案:行號為準）

### 主因：`TargetingConditions.withRange` 丟失了 `ignoreLineOfSight()` 設定
- `src/mobai/SkeletonBoss.java:13` 建立目標搜尋時傳入 `mustSee = false, mustReach = true`：
  `new NearestAttackableTargetGoal<>(this, Player.class, false, true)`。
- `src/mobai/NearestAttackableTargetGoal.java:18-22` 依此建立 `targetConditions` 並呼叫 `conditions.ignoreLineOfSight()`（將 `mustSee` 設為 `false`）。
- 搜尋目標時，`src/mobai/NearestAttackableTargetGoal.java:35` 呼叫 `TargetingQuery.nearest(...)`，而 `src/mobai/TargetingQuery.java:19` 會先呼叫：
  `TargetingConditions scoped = conditions.withRange(mob.getFollowRange());`
- 問題出在 **`src/mobai/TargetingConditions.java:44-48`（特別是第 45 行）**：
  `withRange(double newRange)` 使用 `TargetingConditions c = forCombat();` 建立全新物件，而不是呼叫同類別第 35 行的 `copy()`。
  由於 `forCombat()` 預設 `mustSee = true`（以及 `allowNonSurvival = false`），導致 `SkeletonBoss` 原本設定的 `mustSee = false` 被重置回 `true`。
- 接著在 `src/mobai/TargetingQuery.java:24` 執行 `scoped.test(mob, candidate)`（`src/mobai/TargetingConditions.java:68`）時，變成強制檢查 `attacker.canSee(target)`，於是隔牆玩家被直接跳過，骷髏王無法鎖定。

### 為什麼只是「偶爾」會鎖定（以及測試三次結果不同）
- `SkeletonBoss` 掛有 `RandomStrollGoal(this, 6)`（`src/mobai/SkeletonBoss.java:11`），在沒有目標時會隨機挑附近可達格子走動（`src/mobai/RandomStrollGoal.java:18-30`）。
- 若骷髏王隨機亂走時一直停在被牆遮擋的一側（如 `evidence/test-output.txt` 第 1、3 次跑完距離分別為 `8.00`、`10.05`，以及 `evidence/game-log.txt:11-12`），`scoped.test` 因 `canSee == false` 永遠過不了，始終維持 `target=none`。
- 只有當它剛好隨機走到牆角外側、與玩家之間沒有阻擋視線的格子時（第 2 次測試通過，以及玩家回報 `evidence/game-log.txt:4`），`canSee` 瞬間變成 `true`，`NearestAttackableTargetGoal` 才成功鎖定；一旦鎖定，後續 `TargetGoal.canContinueToUse()`（`src/mobai/TargetGoal.java:50`）看的是 `TargetGoal` 自己的 `this.mustSee`（為 `false`），就不會因再次失去視線而脫鎖，因此看起來像是「偶爾／隨機才會衝過來」。

### 次因（原本被主因遮蔽的 bug）：`TargetingQuery.nearest` 在所有候選都被 `accept` 拒絕時仍回傳 `best`
- **`src/mobai/TargetingQuery.java:22, 27-29, 34`**：`nearest` 會在第一個通過 `scoped.test` 的候選記錄 `best = candidate`，若後續沒有任何候選通過 `accept.test(candidate)`，迴圈結束後竟 `return best;` 而非 `return null;`。
- 對 `SkeletonBoss`（`mustReach = true`）而言，`accept` 就是 `c -> canAttack(c, targetConditions)`（`src/mobai/TargetGoal.java:34` 會檢查 `mob.getNavigation().canReach(candidate)`）。
- 修復 `withRange` 前，被封死在實心牆後（看不到也走不到）的玩家會先被錯誤的 `mustSee = true` 擋在 `scoped.test` 外，使 `best` 維持 `null`，遮蔽了這個 bug；一旦修復 `withRange` 保留 `mustSee = false`，若不修 `return best;`，骷髏王就會錯誤鎖定「看得到或看不到、但根本走不到」的玩家，違反原版規則「必須走得到」（同樣也會影響 `Guard` 等 `mustReach = true` 的生物）。

（補充：日誌中的殭屍群聚反擊是 `Zombie.java:11` 的 `HelpAlliesGoal` 正常功能；創造模式玩家 `Decoy` 已由 `TargetingConditions.test` 第 62 行與 `GameMode.isTargetable()` 正確排除，並非成因。）

---

## 2. 怎麼修

1. **`src/mobai/TargetingConditions.java`**（`withRange`）：
   - 將 `TargetingConditions c = forCombat();` 改為 `TargetingConditions c = copy();`，讓 `withRange` 複製原本的 `mustSee` 與 `allowNonSurvival` 設定，僅更新 `range`。
2. **`src/mobai/TargetingQuery.java`**（`nearest`）：
   - 移除 `T best = null;` 與 `if (best == null) { best = candidate; }`，在沒有任何候選同時通過 `scoped.test` 與 `accept.test` 時改為 `return null;`，符合該方法 Javadoc 規範並確保 `mustReach = true` 的可達性檢查生效。

---

## 3. 不確定之處

1. **未實際編譯與執行測試**：依規則未執行任何指令與測試，僅以靜態閱讀追蹤所有相關目標選擇、視線與尋路路徑驗證修改正確性。
2. **`TargetingQuery.nearest` 覆寫 `range` 的語意**：`src/mobai/TargetingQuery.java:19` 一律以 `conditions.withRange(mob.getFollowRange())` 覆寫傳入條件的 `range`。這與該方法的 Javadoc（`scoped to the mob's own follow range`）一致，因此保留未動；但在看不到測試原始碼的情況下，無法百分之百確認是否有直接呼叫 `TargetingQuery.nearest` 的單元測試期望保留比 `followRange` 更小的自訂 `range`。
3. **`HurtByTargetGoal` 的邊界行為**：`src/mobai/HurtByTargetGoal.java:10-20` 的 `canUse()` 不檢查距離，但 `canContinueToUse()`（第 25 行）委派給 `TargetGoal.canContinueToUse()`（`src/mobai/TargetGoal.java:46-49`）會檢查 `followRange`；此外若在反擊期間遭另一名玩家攻擊，目標不會在當前目標失效前立即切換。因現有 60 項測試皆通過且與本題無關，未做更動。
4. **未列出完整目錄與測試原始碼**：在僅使用讀檔工具的限制下，已讀完所有與目標選擇、生物 AI、尋路、視線、地圖相關的類別（並確認 `GridWorld.entities` 為實例欄位、非 `static`，僅 `Entity.nextId` 為靜態欄位，不受 `evidence/game-log.txt:10` 提到的同 JVM 其他測試影響），但未讀到 `spawner.case01` 對應的生怪磚類別原始碼（其與 `SkeletonBoss` 鎖定流程無直接參照）。
