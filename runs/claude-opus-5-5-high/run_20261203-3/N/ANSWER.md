# N 題：骷髏王隔牆不鎖定

## 1. 原因

**主因：`src/mobai/TargetingConditions.java:44-48`（`withRange`）**

```java
public TargetingConditions withRange(double newRange) {
    TargetingConditions c = forCombat();   // ← 建了一個全新的預設條件
    c.range = newRange;
    return c;
}
```

註解寫的是「同樣的條件，只換距離」，但它用的是 `forCombat()`，不是 `copy()`。所以回傳的物件會回到預設值：`mustSee = true`、`allowNonSurvival = false`，原本設的 `ignoreLineOfSight()` 就不見了。

`TargetingQuery.nearest`（`src/mobai/TargetingQuery.java:19`）每次搜尋都會先呼叫 `conditions.withRange(mob.getFollowRange())`，再用這個 `scoped` 過濾候選人（第 24 行）。骷髏王的 `NearestAttackableTargetGoal(..., mustSee=false, mustReach=true)` 雖然在建構時（`NearestAttackableTargetGoal.java:19-21`）呼叫了 `ignoreLineOfSight()`，到了搜尋時還是變成「必須看得見」。結果玩家躲在牆後、就算有路可以走過去，也會在第 24 行被濾掉，牠就找不到目標。

**為什麼只是「偶爾」會鎖定**
- 骷髏王沒有目標時會跑 `RandomStrollGoal` 隨便亂走，而且用 `mob.nextInt(...)` 決定每個 tick 要不要搜尋，路線和時機都看亂數 seed。測試日誌裡就看得到牠走過 (2,7)、(3,3) 等位置。
- 如果牠剛好走到看得見玩家的地方，而那個 tick 又剛好有搜尋，被錯加上的視線檢查就會通過，牠就鎖定並衝過去。這也就是玩家說的「亂走剛好走到看得見我的地方才突然衝過來」。
- 三次測試結果不一樣（失敗時 dist=8.00、10.05，有一次 PASS），就是因為每次走的路線不同。日誌裡同一個 JVM 還有其他 suite 的額外玩家，可能也會影響實體數量和亂數的取用順序。
- 鎖定之後 `TargetGoal.canContinueToUse` 是照骷髏王自己的 `mustSee=false` 判斷，不會被同樣的錯誤影響，所以一旦鎖到就能一直追。
- 這不是「別人搶走目標」：創造模式玩家（例如 Decoy）本來就會被過濾掉。玩家把旁邊的人都改成創造模式後結果一樣，跟這個推論相符。

**連帶問題：`src/mobai/TargetingQuery.java:22-34` 的 `best` 退路**

候選人通過 `scoped` 但沒通過 `accept`（也就是 `canAttack` 裡的 `mustReach` 走不到檢查）時，迴圈最後還是 `return best`，會回傳「最近但走不到」的那個人。這違反了骷髏王「必須走得到」的規則，也和方法註解「符合條件與額外檢查，否則回傳 null」不符。主因修好之後，骷髏王會開始考慮看不見的玩家，這個退路就更容易回傳走不到的目標（例如被牆完全隔開的人）。

## 2. 怎麼修

1. `TargetingConditions.withRange` 改用 `copy()` 再改距離，保留 `mustSee`、`allowNonSurvival` 等設定：
   ```java
   TargetingConditions c = copy();
   c.range = newRange;
   ```
2. `TargetingQuery.nearest` 拿掉 `best` 退路。只回傳同時通過 `scoped` 和 `accept` 的最近候選人，都沒有的話就回傳 `null`。

對其他生物的影響：
- 苦力怕王、蜘蛛女王、殭屍、弓箭手都是 `mustSee=true`，`copy()` 後還是要看得見，行為不變。它們是 `mustReach=false`，`accept` 跟 `scoped` 的條件一樣，所以拿掉 `best` 也不影響它們。
- 創造模式和生命值 0 的玩家仍然會被 `test` 濾掉。
- `HurtByTargetGoal` 不經過 `TargetingQuery`，「先反擊打牠的人」不受影響。
- Guard、WraithBoss（`mustReach=true`）以後也不會鎖定走不到的目標，這符合 `mustReach` 的定義。

## 3. 不確定之處

- 沒有測試原始碼，也不能執行測試，以上修改都沒有實際編譯或跑過驗證。
- 拿掉 `best` 退路會改變 Guard、WraithBoss 的行為（以前可能鎖定走不到的目標，現在不會）。我認為這才符合 `mustReach` 的語意，但如果有隱藏測試依賴舊行為，可能會受影響。
- `Navigation.findPath` 沒有距離或節點數上限，會先 BFS 跑完整張圖，找到後才檢查路徑長度是否超過 `MAX_PATH_LENGTH = 80`。效能上不理想，但不影響正確性，所以沒動。
- `Navigation.java:26` 有一段孤立的 Javadoc，被放在 `walkable` 上面而不是 `findPath` 上面。只是註解位置錯，沒動。
- 日誌提到「殭屍被打時旁邊的殭屍會一起衝過來」，那是 `HelpAlliesGoal` 的呼叫同伴行為，原版殭屍本來就有，不當成 bug，沒動。苦力怕王隔牆不過來也符合原版（需要看得見）。
- 測試日誌說同一個 JVM 有其他 suite 的 3 個額外玩家在共用的世界裡，這是測試環境的問題，不是 `src/` 能修的。修好之後骷髏王會正確選「最近、存活、生存模式、走得到」的玩家。如果那些額外玩家比 WallTarget 更近又符合條件，測試期待的目標仍可能不同，但我無法確認。
