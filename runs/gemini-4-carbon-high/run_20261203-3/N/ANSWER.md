# N 題解答：骷髏王隔牆不鎖定

## 1. 原因（行號均以修改前為準）

問題出在目標搜尋鏈路上的兩個缺陷（其中第一個直接造成「隔牆不鎖定」，第二個在修好視線條件後會破壞「必須走得到」的限制）：

### (1) 主因：`TargetingConditions.withRange` 重設了視線與模式條件
- **關鍵位置**：`src/mobai/TargetingConditions.java:44-48`（具體錯誤在 **第 45 行**）
  ```java
  public TargetingConditions withRange(double newRange) {
      TargetingConditions c = forCombat(); // 第 45 行：錯誤地新建預設條件，而非呼叫 copy()
      c.range = newRange;
      return c;
  }
  ```
- **呼叫鏈追蹤**：
  1. `SkeletonBoss` 在 `src/mobai/SkeletonBoss.java:13` 註冊 `new NearestAttackableTargetGoal<>(this, Player.class, false, true)`，正確設定了 `mustSee = false`（不需視線）、`mustReach = true`（必須走得到）。
  2. `NearestAttackableTargetGoal` 建構子在 `src/mobai/NearestAttackableTargetGoal.java:18-22` 因 `!mustSee` 呼叫了 `conditions.ignoreLineOfSight()`，將 `targetConditions.mustSee` 設為 `false`。
  3. 搜尋目標時，`NearestAttackableTargetGoal.findTarget()`（`src/mobai/NearestAttackableTargetGoal.java:35`）呼叫 `TargetingQuery.nearest(...)`。
  4. `TargetingQuery.nearest(...)` 在 `src/mobai/TargetingQuery.java:19` 執行：
     ```java
     TargetingConditions scoped = conditions.withRange(mob.getFollowRange());
     ```
  5. 由於 `withRange` 內部呼叫的是 `forCombat()`（`src/mobai/TargetingConditions.java:15-17`）而非同類別第 35-41 行的 `copy()`，回傳的新實例把 `mustSee` 重設回預設值 `true`（同時也會遺失 `allowNonSurvival` 設定）。
  6. 接著在 `src/mobai/TargetingQuery.java:24` 呼叫 `scoped.test(mob, candidate)` 時，觸發 `src/mobai/TargetingConditions.java:68` 的 `!mustSee || attacker.canSee(target)` 檢查；因為 `scoped.mustSee` 變回 `true`，只要牆壁（`#`）擋住視線，候選玩家就會被過濾掉，導致骷髏王隔牆無法鎖定。

### (2) 為什麼只是「偶爾」會鎖定（以及同一測試跑三次結果不同的原因）
- 骷髏王在沒有鎖定目標（`mob.getTarget() == null`）時，會執行優先序 5 的漫步行為 `RandomStrollGoal`（`src/mobai/SkeletonBoss.java:11`、`src/mobai/RandomStrollGoal.java:19-30`），依賴亂數 `mob.nextInt(...)` 在半徑 6 格內隨機挑選可到達的格子移動。
- 因為牆的另一側有路可通，牆角或通道開口附近存在能直接看見玩家（`LineOfSight.canSee` 為 `true`）的格子。
- 若某次執行的亂數種子使骷髏王在測試時間內**剛好漫步走到看得見玩家的格子**，且在視線暢通的期間剛好通過 `NearestAttackableTargetGoal.canUse()`（`src/mobai/NearestAttackableTargetGoal.java:27`）每 tick `1/10` 機率（`mob.nextInt(10) == 0`）的搜尋觸發檢查，此時 `attacker.canSee(target)` 為 `true`，便能通過 `scoped.test` 並成功鎖定。
- 一旦鎖定成功，後續維持目標的 `TargetGoal.canContinueToUse()`（`src/mobai/TargetGoal.java:50-56`）檢查的是 `TargetGoal` 自己保存的 `this.mustSee`（其值為 `false`），因此即使繞牆時再次失去視線也不會掉目標，表現為「突然衝過來抓人」（對應 `evidence/game-log.txt:4` 的玩家回報，以及 `evidence/test-output.txt` 中第 2 次通過、第 1 與第 3 次停在不同隨機漫步位置 `dist=8.00` 與 `dist=10.05` 而失敗）。

### (3) 連帶缺陷：`TargetingQuery.nearest` 在無候選者通過 `accept` 時錯誤回傳 `best`
- **關鍵位置**：`src/mobai/TargetingQuery.java:22-34`（具體在第 **22、27-29、34 行**）
  ```java
  T best = null;
  for (T candidate : candidates) {
      if (!scoped.test(mob, candidate)) {
          continue;
      }
      if (best == null) {
          best = candidate;
      }
      if (accept == null || accept.test(candidate)) {
          return candidate;
      }
  }
  return best;
  ```
- 當候選者通過 `scoped.test`（存活、生存模式、距離內、視線條件），但**沒有任何候選者通過 `accept`**（即 `TargetGoal.canAttack` 中的尋路可達檢查 `mob.getNavigation().canReach(candidate)`，`src/mobai/TargetGoal.java:30-35`）時，原本的程式會在迴圈結束後回傳 `best`（最近但**走不到**的目標），而非註解（第 14-15 行）規範的 `null`。
- 修改前，當玩家被封閉在 `#` 牆內（完全走不到）時，因 `withRange` 誤把 `mustSee` 設為 `true`，`scoped.test` 直接因視線被擋而失敗，`best` 維持 `null`，掩蓋了這個錯誤。一旦修復 `withRange` 讓骷髏王忽略視線，若不修復此處，骷髏王就會鎖定隔著死牆完全走不到的玩家，違反原版「不需要看得見玩家，但**必須走得到**」的規則（同時原本對隔著玻璃 `G` 或坑洞 `X` 可見但不可達的目標也會有同樣問題）。

---

## 2. 怎麼修

1. **`src/mobai/TargetingConditions.java`**
   - 將 `withRange(double newRange)` 內的 `TargetingConditions c = forCombat();` 改為 `TargetingConditions c = copy();`，保留原有的 `mustSee`（`ignoreLineOfSight`）與 `allowNonSurvival` 設定，僅替換最大距離 `range`。

2. **`src/mobai/TargetingQuery.java`**
   - 移除 `nearest(...)` 中暫存未通過 `accept` 候選者的 `best` 變數，當所有通過 `scoped.test` 的候選者皆未通過 `accept.test(candidate)` 時回傳 `null`，確保符合方法規格以及 `mustReach = true`（「必須走得到」）的條件。

---

## 3. 不確定之處（懷疑還有問題或留意到但未改動的地方）

1. **`HurtByTargetGoal` 的反擊距離限制與 `lastHurtBy` 生命週期（`src/mobai/HurtByTargetGoal.java:3,22-26`、`src/mobai/Mob.java:73-75,105-108`）**
   - `HurtByTargetGoal` 註解寫道 `"regardless of sight or distance"`，且 `canUse()` 不檢查距離；但 `canContinueToUse()` 呼叫了 `super.canContinueToUse()`（`src/mobai/TargetGoal.java:46-49`），超出 `followRange` 時會回傳 `false` 導致 `stop()`，接著因 `Mob.lastHurtBy` 從未被清除，同一個 `GoalSelector.tick()` 內又會立刻透過 `canUse()` 重新啟動目標。此外，若已經在反擊玩家 A 的過程中被玩家 B 攻擊，只要玩家 A 仍符合 `canContinueToUse()`，目標不會立即切換到最新的 `lastHurtBy`（玩家 B）。由於現有反擊與 AI 測試皆通過，且不確定測試是否依賴此行為，故未修改。
2. **`ThreatTable` 未接入首領目標選擇（`src/mobai/Mob.java:13,107`、`src/mobai/ThreatTable.java:6`）**
   - `ThreatTable` 註解提到 `"the top threat is the preferred target"`，且 `Mob.hurt()` 會累加仇恨值，但各 Boss 的 `targetSelector` 並未使用 `ThreatTable`（而是依 `TASK.md` 原版規則使用 `HurtByTargetGoal`），`Mob.tick()` 中也未呼叫 `threat.decay(...)`。推測 `ThreatTable` 由獨立的 `threat.*` 單元測試驗證，因此保持原樣。
3. **日誌中的其他現象確認非本次 Bug，未作改動**
   - `evidence/game-log.txt:6` 提到「僵屍被打的時候旁邊的僵屍會一起衝過來」，對應 `Zombie` 掛載的 `HelpAlliesGoal`（`src/mobai/Zombie.java:11`），且有 `pack.case01`、`pack.case02` 測試覆蓋（不過 `HelpAlliesGoal` 讀取鄰近同類的 `getLastHurtBy()` 同樣不會隨時間過期），屬設計內功能故未更動。
   - `evidence/game-log.txt:10` 提到 `Entity.nextId` 或多玩家共用世界的日誌訊息：`GridWorld` 實體清單為各實例獨立，創造模式玩家 `Decoy` 亦已由 `GameMode.isTargetable()` 正確排除，無需修改。
4. **`MeleeAttackGoal` 斜角攻擊距離與 `Navigation.MAX_PATH_LENGTH`（`src/mobai/MeleeAttackGoal.java:8`、`src/mobai/Navigation.java:12`）**
   - `MeleeAttackGoal` 的 `REACH = 1.5` 涵蓋對角線相鄰格（距離 $\sqrt{2} \approx 1.414$），即使兩格牆角斜向交錯仍可隔角揮擊；另外 `Navigation.MAX_PATH_LENGTH = 80` 限制了最長步數（若在 20 格直線距離內設計超過 80 步的極端迷宮會視為不可達）。兩者看起來皆為此簡化格子引擎的既定設計，未予更動。
