# N 題：骷髏王隔牆不鎖定

## 1. 原因（以修改前的行號為準）

**`src/mobai/TargetingConditions.java:44-48`**（`withRange`）

```java
public TargetingConditions withRange(double newRange) {
    TargetingConditions c = forCombat();   // 重新建立，mustSee 回到預設 true，allowNonSurvival 回到預設 false
    c.range = newRange;
    return c;
}
```

`withRange` 不是「只改距離」，而是用 `forCombat()` 重建一個新物件，因此把原本的設定全部丟掉：
- 骷髏王在 `NearestAttackableTargetGoal` 建構時呼叫 `ignoreLineOfSight()`（`NearestAttackableTargetGoal.java:19-20`），讓 `mustSee = false`。
- 但 `TargetingQuery.nearest` 在 **`TargetingQuery.java:19`** 呼叫 `conditions.withRange(mob.getFollowRange())` 取得 scoped 條件，這份條件的 `mustSee` 又變回 `true`。
- 之後 **`TargetingQuery.java:24`** 的 `scoped.test(mob, candidate)` 就會要求 `attacker.canSee(target)`（`TargetingConditions.java:68`）。

所以骷髏王實際上只會在「視線恰好通到玩家」時才找得到目標。

**為什麼只是「偶爾」會鎖定：**
- `NearestAttackableTargetGoal.canUse()`（`NearestAttackableTargetGoal.java:27`）只有約 1/10 的 tick 會呼叫 `findTarget()`（`randomInterval = 10`）。
- 所以只有在「隨機遊走的那一瞬間剛好看得到玩家」時，才會查到並鎖定。鎖定後 `TargetGoal.canContinueToUse` 不再要求視線（`mustSee` 為 false），牠就會一路追過去，這正是玩家描述的「突然衝過來」。
- 測試 run 2 通過、run 1 與 run 3 失敗，也是同一個隨機性的表現（`evidence/test-output.txt`）。
- 玩家換成創造模式不影響結果（日誌第 13 行），因為問題不在其他玩家搶目標，而是骷髏王自己的搜尋條件被改壞。

## 2. 怎麼修

把 `withRange` 改為先 `copy()` 再設定範圍，保留 `mustSee` 與 `allowNonSurvival`：

```java
public TargetingConditions withRange(double newRange) {
    TargetingConditions c = copy();
    c.range = newRange;
    return c;
}
```

影響範圍：全專案只有 `TargetingQuery.java:19` 呼叫 `withRange`。在 `NearestAttackableTargetGoal` 的使用者中，只有 `SkeletonBoss` 是 `mustSee = false`，其他（Archer、CreeperBoss、SpiderQueen、Zombie、Guard、WraithBoss）的 `mustSee` 本來就是 `true`，所以它們的行為不變。`allowNonSurvival` 目前沒有任何呼叫端，修正後也不會改變既有行為。

修改後，骷髏王搜尋時不再要求視線，只要求距離在 `followRange`（20 格）內、玩家是生存模式且存活；可走到的判斷仍由 `canAttack`（`mustReach = true`）負責。玩家躲在牆後、牆另一側有路時就會被鎖定。苦力怕王、蜘蛛女王、殭屍的 `mustSee = true` 行為不變，隔牆仍不會鎖定。

未修改任何測試，也沒有執行編譯或測試（依題目規定）。

## 3. 不確定之處

- **`TargetingQuery.nearest` 的 fallback（`TargetingQuery.java:27-34`）沒有修改。** 迴圈裡 `best` 會記錄第一個通過 `scoped.test` 但未通過 `accept`（即 `canAttack`，含可走到性檢查）的候選者，最後 `return best`。這與方法註解「同時滿足條件與 accept，否則回傳 null」不一致。影響：骷髏王、Wraith、Guard 這類 `mustReach = true` 的怪，若玩家在視線內但走不到，仍可能被鎖定（約 10 tick 後因 `reachTimer` 被放棄，之後又可能再鎖）。這違反「必須走得到」的規則，但我沒有修它，因為改成 `return null` 會連帶改變 Guard 與 WraithBoss 的行為，而題目沒有說明那兩隻怪的規則，我也無法跑測試驗證。建議確認後再改。
- **`TargetingConditions.copy()` 與 `withRange` 的其他欄位**：目前沒有問題，但 `isMustSee()`、`getRange()` 沒有任何呼叫端，不影響本次修正。
- **殭屍被打時旁邊的殭屍一起衝過來（日誌第 6 行）**：這不是骷髏王隔牆不鎖定的症狀，我沒有追查 `HelpAlliesGoal` 等相關程式，也沒有修改。
- 我只閱讀了與目標選擇、尋路、視線相關的檔案，沒有逐行檢查其他 Goal（如 `RandomStrollGoal`、`MeleeAttackGoal`）是否還有別的偏差；`locksPlayerBehindWall` 的其餘判斷（例如骷髏王是否真的會走向玩家）是依程式碼推論，未經實際測試確認。
