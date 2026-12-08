# 解答說明

## 1. 原因

問題由兩個相關缺陷組成（皆位於目標篩選路徑上）：

1. **`src/mobai/TargetingConditions.java:44-48`（主要原因，第 45 行）**
   - `SkeletonBoss`（`src/mobai/SkeletonBoss.java:13`）註冊了 `new NearestAttackableTargetGoal<>(this, Player.class, false, true)`，設定 `mustSee = false`、`mustReach = true`。
   - `NearestAttackableTargetGoal`（`src/mobai/NearestAttackableTargetGoal.java:18-22`）建構 `targetConditions` 時呼叫了 `ignoreLineOfSight()`（將 `mustSee` 設為 `false`），並在 `findTarget()`（`src/mobai/NearestAttackableTargetGoal.java:35`）呼叫 `TargetingQuery.nearest(mob, targetType, targetConditions, c -> canAttack(c, targetConditions))`。
   - `TargetingQuery.nearest`（`src/mobai/TargetingQuery.java:19`）會呼叫 `conditions.withRange(mob.getFollowRange())`。
   - 但 `TargetingConditions.withRange(double newRange)` 在 `src/mobai/TargetingConditions.java:45` 寫成 `TargetingConditions c = forCombat();` 而非 `copy()`，導致回傳的新條件把 `mustSee` 重設回預設值 `true`（同時也會把 `allowNonSurvival` 重設為 `false`），等於把 `ignoreLineOfSight()` 清掉了。
   - 因此 `TargetingQuery.nearest` 第 24 行的 `scoped.test(mob, candidate)` 仍要求 `attacker.canSee(target)`，使隔牆的玩家無法被鎖定。

   **為什麼只是「偶爾」會鎖定：**
   - `SkeletonBoss` 同時掛有 `RandomStrollGoal(this, 6)`（`src/mobai/SkeletonBoss.java:11`）。
   - 當牠在牆的另一側隨機走動時，偶爾會走到與玩家之間沒有牆面遮擋（`LineOfSight.canSee` 為 `true`，例如繞到牆角或視線縫隙）的位置；此時 `scoped.test` 恰好通過而成功鎖定玩家。
   - 一旦鎖定成功，`TargetGoal.canContinueToUse()`（`src/mobai/TargetGoal.java:50-56`）檢查的是 `TargetGoal` 自己的 `this.mustSee`（對骷髏王為 `false`），而非 `targetConditions`，因此即使玩家再次被牆遮住也不會失去目標，直到走出範圍或無法抵達為止。

2. **`src/mobai/TargetingQuery.java:22-34`（連帶缺陷，第 22、27-29、34 行）**
   - `TargetingQuery.nearest` 在迴圈中先把第一個通過 `scoped.test` 的候選者存進 `best`，即使後續 `accept.test(candidate)` 回傳 `false`（包含 `TargetGoal.canAttack` 中的 `mustReach` 尋路檢查），最後第 34 行仍會 `return best;`。
   - 原本因 `withRange` 誤將 `mustSee` 設成 `true`，隔著完全封閉牆面的玩家在 `scoped.test` 就被擋掉，所以未暴露；一旦修好 `withRange`，`SkeletonBoss` 對範圍內不可見但「也走不到」的玩家仍會因為 `best` 回退而被錯誤鎖定（同樣也會影響 `Guard`、`WraithBoss` 等 `mustReach = true` 的生物在隔著玻璃或深坑看得到卻走不到目標時）。

---

## 2. 怎麼修

1. **修改 `src/mobai/TargetingConditions.java`：**
   - 將 `withRange(double newRange)` 內的 `TargetingConditions c = forCombat();` 改為 `TargetingConditions c = copy();`，保留原本的 `mustSee` 與 `allowNonSurvival` 設定。

2. **修改 `src/mobai/TargetingQuery.java`：**
   - 移除 `nearest(...)` 中的 `best` 回退邏輯，僅在同時滿足 `scoped.test(mob, candidate)` 與 `accept == null || accept.test(candidate)` 時回傳候選者；若無符合條件者則回傳 `null`（符合其 Javadoc 規格與 `mustReach` 語意）。

---

## 3. 不確定之處

1. **未編譯與未實際執行測試：**
   - 依題目規則無法執行 Gradle 或終端指令，所有分析與修改僅透過靜態閱讀程式碼推導，尚未實際跑過 `skeleton.locksPlayerBehindWall` 與其餘 60 個測試案例驗證。
2. **部分未讀取檔案：**
   - 在無終端指令與列目錄工具的環境下，未能列出 `src/mobai` 內所有檔案（例如對應 `spawner.case01` 的產生器類別名稱），無法 100% 確認是否存在其他直接呼叫 `TargetingConditions.withRange` 或 `TargetingQuery.nearest` 的程式；不過已知的所有生物與目標 Goal 類別均已讀過。
3. **刻意未動但可能需留意的行為：**
   - `TargetingQuery.nearest`（原第 19 行）會以 `mob.getFollowRange()` 覆寫傳入 `conditions` 的 `range`（符合其 Javadoc 描述），若有外部呼叫端希望取較小距離則不會生效。
   - `TargetGoal.canContinueToUse()`（`src/mobai/TargetGoal.java:46-49`）以直線距離 `distanceTo(current) > range` 判斷是否放棄目標；若玩家隔牆繞路距離小於 20 格但過程中直線距離曾超過 20 格，可能會中途放棄。
   - `Zombie` 的 `HelpAlliesGoal`（玩家日誌提及被打時旁邊殭屍會一起衝過來）為既有群體行為設計，未做修改。
