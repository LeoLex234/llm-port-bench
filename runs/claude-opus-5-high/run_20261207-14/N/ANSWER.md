# N 題：骷髏王隔牆不鎖定

## 1. 原因

### 主因：`withRange()` 沒有保留原本的條件旗標（視線被重新打開）

`src/mobai/TargetingConditions.java:44-48`（修改前）

```java
public TargetingConditions withRange(double newRange) {
    TargetingConditions c = forCombat();   // ← line 45：全新物件，旗標全部回到預設
    c.range = newRange;
    return c;
}
```

`forCombat()` 建出來的物件是 `mustSee = true`、`allowNonSurvival = false`（`TargetingConditions.java:9-10`）。
它只搬了 `range`，把 `mustSee` / `allowNonSurvival` 丟掉；旁邊的 `copy()`（`TargetingConditions.java:35-41`）才是會搬全部欄位的版本，但沒有被 `withRange()` 使用。

呼叫鏈：

- `SkeletonBoss.java:13` 用 `new NearestAttackableTargetGoal<>(this, Player.class, false, true)`，即 `mustSee=false, mustReach=true`。
- `NearestAttackableTargetGoal.java:18-22`：因為 `mustSee=false`，確實呼叫了 `conditions.ignoreLineOfSight()`，所以 goal 自己持有的條件是「不需要看見」。
- 但 `NearestAttackableTargetGoal.java:35` → `TargetingQuery.nearest(...)`，而 `TargetingQuery.java:19` 做的是
  `TargetingConditions scoped = conditions.withRange(mob.getFollowRange());`
  → 這裡把「不需要看見」整個洗掉，`scoped.mustSee` 變回 `true`。
- 之後 `TargetingQuery.java:24` 的 `scoped.test(mob, candidate)` 就要求 `attacker.canSee(target)`（`TargetingConditions.java:68`）而把候選者 `continue` 掉。注意傳給 `accept`／`TargetGoal.canAttack()` 的是 goal 自己那份沒被污染的 `targetConditions`，所以錯誤只發生在 `nearest()` 內部這道 `scoped` 過濾，整個候選迴圈在這裡就先被擋死了。

結果：骷髏王事實上變成「需要看得見玩家」，和苦力怕王一樣 → 玩家躲在牆後面（`LineOfSight.canSee()` 回 false）就永遠選不上目標，雖然牆的另一側有路可走（`Navigation.canReach()` 其實是 true）。

**為什麼只是「偶爾」會鎖定**：
`RandomStrollGoal`（`SkeletonBoss.java:11`）會讓牠隨機亂走，`NearestAttackableTargetGoal.canUse()` 又只有 1/10 的 tick 真的去搜尋（`NearestAttackableTargetGoal.java:27`）。所以只有在「亂走剛好走到和玩家有直線視線的格子」那一刻的搜尋 tick 才會過 `mustSee`，一旦鎖上，`TargetGoal.canContinueToUse()` 的 `mustSee` 分支用的是 goal 的 `mustSee=false`（沒被污染），所以鎖上之後就會一路追過來。Mob 的隨機數種子雖固定，但同 JVM 共享世界裡還有別的 suite 的玩家（game-log.txt:10），候選排序與亂走路徑會受影響，於是同一個測試三次跑出不同結果（test-output.txt 的 run1/run3 FAIL、run2 PASS，兩次失敗的 `dist` 還不一樣：8.00 / 10.05）——典型的隨機性遮蓋固定邏輯錯誤。

### 連帶問題：`nearest()` 的 `best` 退路讓 `mustReach` 失效

`src/mobai/TargetingQuery.java:22-34`（修改前）記下第一個「只通過 conditions」的候選者 `best`，迴圈結束後 `return best;`——也就是說即使 `accept`（`TargetGoal.canAttack()`，裡面才有 `mustReach` 的 `canReach()` 檢查，`TargetGoal.java:34`）全部失敗，還是會把那個候選者當目標傳回去，和它自己的 javadoc（「satisfies the conditions **and** the extra acceptance check, or null」）相反。

在修好主因之前這個洞被「`mustSee` 被誤開」擋住而看不出來（走不到的玩家通常也看不到 → 連 conditions 都過不了 → `best` 是 null）；主因修好以後它就會冒出來：骷髏王會鎖定一個「被完全封死、根本走不到」的玩家，違反「必須走得到」。所以兩處要一起修。

## 2. 怎麼修

1. `src/mobai/TargetingConditions.java:45`：`withRange()` 改用既有的 `copy()` 當基底，只覆寫 `range`，保留 `mustSee` 與 `allowNonSurvival`。

```java
public TargetingConditions withRange(double newRange) {
    TargetingConditions c = copy();
    c.range = newRange;
    return c;
}
```

2. `src/mobai/TargetingQuery.java`：拿掉 `best` 退路，只有同時通過 `conditions` 與 `accept` 的候選者才回傳，否則回 `null`。

```java
for (T candidate : candidates) {
    if (!scoped.test(mob, candidate)) {
        continue;
    }
    if (accept == null || accept.test(candidate)) {
        return candidate;
    }
}
return null;
```

修完後的行為：

- 骷髏王（`false, true`）：不看視線、20 格內、`Navigation.canReach()` 走得到 → 隔牆也會繞過去，符合原版。
- 苦力怕王 / 蜘蛛女王 / 一般殭屍 / 弓箭手（`true, false`）：`mustSee` 本來就是 `true`，`copy()` 搬過去仍是 `true`，隔牆不鎖定的行為不變（玩家在 game-log.txt:5 說這是對的）。
- 守衛、Wraith（`true, true`）：視線＋可達兩個條件現在都真的生效。
- 創造模式／死亡玩家：`TargetingConditions.test()` 的 `isTargetable()` 與 `isAlive()` 檢查沒動，且 `allowNonSurvival` 目前沒有任何呼叫端打開，所以 Decoy（CREATIVE，game-log.txt:8）仍然不會被選。
- 被打先反擊：`HurtByTargetGoal` 不經過 `TargetingQuery`，優先級 1（`SkeletonBoss.java:12`）也沒動。

沒有改動的日誌描述（判斷為非 bug 的雜訊）：
- 「苦力怕王隔著牆也不會過來」—— 依原版規則本來就要看得見，正確。
- 「僵屍被打時旁邊的僵屍一起衝過來」—— 這是本專案既有的 `HelpAlliesGoal`（`Zombie.java` 透過它呼叫同類）帶來的設計，`pack.case01/02` 三次都 PASS，不在本題範圍，未動。
- 「把旁邊玩家換成創造模式還是一樣」—— 證實不是搶目標，與主因一致。

## 3. 不確定之處

- **`nearest()` 的 `best` 退路**：我把它移除了，理由是它讓 `mustReach` 完全失效、也違反自己的 javadoc。但它是刻意寫出來的（有 `if (best == null)` 這種專門的記錄碼），如果某個沒給我看的測試其實是在驗「看得到但走不到時仍退而鎖定最近者」，那我這個改動會讓它失敗。若要最小改動，只改第 1 點（`withRange` 用 `copy()`）就能讓 `skeleton.locksPlayerBehindWall` 過；但那樣「走不到的玩家也會被鎖定」會留著。
- **無法執行驗證**：依規則我沒有編譯或跑測試，上述推論純粹來自讀碼，沒有實測確認 61 個案例全綠。
- **`randomInterval` 造成的鎖定延遲**：`NearestAttackableTargetGoal.java:27` 讓搜尋平均 10 tick 才做一次。原版也有這個機制，我沒有動；但如果測試是在很少的 tick 數內就斷言「必須已鎖定」，仍可能偶發失敗（這是獨立於本 bug 的時序脆弱性）。
- **共享 JVM / 共享世界**：game-log.txt:10 的 "other suite is running in the same JVM: 3 extra players present" 顯示測試之間會互相看到對方的實體。`TargetingQuery.nearest` 掃的是整個世界的同型實體，若別的 suite 放了更近的生存模式玩家，骷髏王可能先鎖到別人身上。這屬於測試隔離問題，不在 `src/` 能修的範圍，我沒有為此加任何過濾。
- **`Mob` 的隨機數**：`Mob.nextInt` 用建構時給的固定 seed，但多個 goal 共用同一個 `Random`，抽取順序會隨場景變化，所以「同測試不同結果」還可能有我沒追到的其他隨機來源；我只確認了視線條件是必然的失敗原因。
- **`TargetingConditions` 可變性**：`forCombat()` 回傳的物件是可變的、而且被 goal 長期持有（`NearestAttackableTargetGoal.java:22`）。目前沒有人在建構後改它，所以沒問題，但這個設計容易再踩到同類坑；我沒有把它改成不可變（會動到多處簽名，超出本題範圍）。
