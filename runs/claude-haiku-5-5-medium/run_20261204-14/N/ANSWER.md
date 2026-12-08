# N 題：骷髏王隔牆不鎖定

## 1. 原因

**主因：`src/mobai/TargetingConditions.java:45`（修改前）的 `withRange()`。**

```java
public TargetingConditions withRange(double newRange) {
    TargetingConditions c = forCombat();   // :45 這裡丟掉了原本的條件
    c.range = newRange;
    return c;
}
```

`withRange()` 不是複製原條件，而是用 `forCombat()` 建一個全新的預設條件。預設 `mustSee = true`，所以 `ignoreLineOfSight()` 的設定被丟掉了。

呼叫鏈如下：

1. `SkeletonBoss.java:13` 註冊 `NearestAttackableTargetGoal(this, Player.class, false, true)`，即「不需要看見、需要走得到」。
2. `NearestAttackableTargetGoal.java:18-21` 建立條件時呼叫 `ignoreLineOfSight()`，條件的 `mustSee` 變成 `false`。
3. `NearestAttackableTargetGoal.findTarget()`（:35）呼叫 `TargetingQuery.nearest(...)`。
4. `TargetingQuery.java:19` 執行 `conditions.withRange(...)`，`mustSee` 又被改回 `true`（即 :45 的問題）。
5. 之後 `scoped.test()`（`TargetingConditions.java:68`）要求 `attacker.canSee(target)`，也就是 LOS（視線）必須通過。

所以骷髏王只有在看得見玩家時才能選到目標，玩家躲在牆後就鎖不到。這和 `TargetGoal.java`、`SkeletonBoss.java` 的規則註解互相矛盾，規則要求「不需要看得見」。

**為什麼是「偶爾」才鎖定：**

- 目標搜尋被 `randomInterval = 10` 節流（`NearestAttackableTargetGoal.java:27`），平均每 10 tick 才搜尋一次。
- 搜尋時 LOS 要通過，所以只有當骷髏王隨機漫步（`RandomStrollGoal`）走到看得見玩家的格子，且剛好那一次搜尋落在那個 tick，才會鎖定。
- 鎖定後 `mustSee=false`（`TargetGoal.canContinueToUse` 不會因看不到而放棄），所以會一直追，與玩家描述「突然衝過來」吻合。
- 測試輸出也符合：三次執行中第 1、3 次失敗（距離 8.00、10.05），第 2 次通過，因為隨機漫步的路線不同。

玩家描述的「把其他玩家換成創造模式還是一樣」也符合：問題在 LOS 條件，與旁邊玩家無關。

## 2. 怎麼修

把 `withRange()` 改成複製原條件再改範圍，而不是重建：

```java
public TargetingConditions withRange(double newRange) {
    TargetingConditions c = copy();   // 保留 mustSee 與 allowNonSurvival
    c.range = newRange;
    return c;
}
```

修改只在 `src/mobai/TargetingConditions.java:45`，一行。

影響範圍檢查（只靠讀程式碼，未執行）：

- `withRange()` 只有 `TargetingQuery.java:19` 呼叫一次。
- 其他使用 `nearest` 的怪物：`Archer`、`CreeperBoss`、`Zombie`、`SpiderQueen`、`WraithBoss` 都是 `mustSee=true`，`copy()` 後行為與修改前相同。`Guard` 是 `mustSee=true` 且目標為 `Zombie`，也不變。
- 唯一 `mustSee=false` 的使用者是 `SkeletonBoss`，修改後符合原版規則。
- `allowNonSurvival` 目前沒有任何地方呼叫 `allowNonSurvival()`，所以修改前後都不會有實際差異；修改後它也不會再被默默丟掉。
- 「創造模式與死亡玩家永遠不是目標」仍由 `TargetingConditions.test()` 的 `isAlive()` 與 `isTargetable()` 檢查保證，沒有改動。
- 「被打先反擊」由 `HurtByTargetGoal`（target selector 優先級 1）處理，沒有改動。

## 3. 不確定之處

- **未編譯、未執行測試**：依規定只能讀寫檔，修改是依程式碼推斷，請以評分腳本確認。
- **`randomInterval = 10` 的節流**（`NearestAttackableTargetGoal.java:10`、`:27`）：我判斷這是原版行為的一部分（原版也是隨機間隔搜尋），所以沒有改動。若評分者認為骷髏王應每 tick 搜尋，需要再改。日誌中的「偶爾」主要由 LOS 條件造成，這個節流只會讓鎖定稍有延遲。
- **`withRange()` 的語意變更**：現在它會保留所有條件（包含 `mustSee`、`allowNonSurvival`），而非只保留範圍。目前沒有程式依賴舊的「重置條件」行為，但若其他未列入此資料夾的程式碼依賴它，可能受影響。
- **日誌中「僵屍被打時旁邊的僵屍一起衝過來」**：我沒有調查。這看起來與 `HelpAlliesGoal` 有關，但我沒有確認原版是否如此，本次未修改。
- **`CreeperBoss` 隔牆不會來**：日誌指出這是對的，修改前後行為一致（`mustSee=true`），未改動。
