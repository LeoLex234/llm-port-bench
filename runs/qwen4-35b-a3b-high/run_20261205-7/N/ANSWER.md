# ANSWER

## 1. 原因

**主要 bug：`src/mobai/TargetingConditions.java:44–48`（修改前）的 `withRange()` 沒有複製 `mustSee`（以及 `allowNonSurvival`）。**

流程如下：

- `SkeletonBoss` 註冊目標時用 `new NearestAttackableTargetGoal<>(this, Player.class, false, true)`（`SkeletonBoss.java`，mustSee=false、mustReach=true），並在 `NearestAttackableTargetGoal` 建構子裡對 `mustSee=false` 呼叫 `conditions.ignoreLineOfSight()`，把 `mustSee` 設成 false（`NearestAttackableTargetGoal.java:20–22`）。
- 但 `TargetingQuery.nearest()`（`TargetingQuery.java:19`）會呼叫 `conditions.withRange(mob.getFollowRange())` 產生「scoped」條件，而修改前的 `withRange()` 是這樣寫的：

  ```java
  TargetingConditions c = forCombat();  // mustSee 預設為 true！
  c.range = newRange;
  return c;
  ```

  `forCombat()` 回傳全新的物件，`mustSee` 預設 `true`，`allowNonSurvival` 也被重設為 false——也就是說原本呼叫 `ignoreLineOfSight()` 設好的「不要求視線」被整個丟掉。
- 於是骷髏王在真正做目標篩選時（`TargetingConditions.test()` 最後一行 `!mustSee || attacker.canSee(target)`），實際執行的條件變回「必須看得見玩家」。玩家躲在牆後（`LineOfSight.canSee` 被牆擋住）時永遠回傳 false → 永遠鎖不到目標（測試訊息 `lockedTarget=none`）。

**為什麼只是「偶爾」會鎖定**：骷髏王有 `RandomStrollGoal` 會隨機走動（日誌裡 SkeletonBoss 從 (2,2)  wandering 到 (2,7)、(3,3)）。當牠隨機散步剛好走到與玩家之間沒有牆遮挡的格子（或玩家自己移動到看得見的位置）時，`canSee()` 通過，目標就突然鎖定成功——這正好對應玩家 Ren 的回報「偶爾牠亂走剛好走到看得見我的地方，才會突然衝過來」，以及測試三次跑兩次 FAIL、一次 PASS 的間歇性失敗。其他生物（殭屍、苦力怕王、蜘蛛女王、弓箭手）本來就是 mustSee=true，`withRange()` 重設成 `true` 剛好「歪打正著」，所以只有骷髏王出問題。

**次要 bug（同場修改）：`src/mobai/TargetingQuery.java:22–34`（修改前）的 `nearest()` 在候選者通過 `scoped.test` 但沒通過 `accept`（可達性檢查 `canAttack`）時，仍會把最近的「條件通過但走得到不了」的候選者當作 `best` 回傳。**原版規則是「必須走得到」，原版的做法是先 filter 掉不可達的、再取最近者；舊写法會鎖定一個走不到的玩家，之後又被 `TargetGoal.canContinueToUse()` 的 reach 檢查丟掉，造成目標反覆鎖上又解除，也違反原版規則。

## 2. 怎麼修

1. `src/mobai/TargetingConditions.java`：`withRange()` 改用 `copy()`（會完整複製 `range`、`mustSee`、`allowNonSurvival`）再覆蓋 `range`：

   ```java
   public TargetingConditions withRange(double newRange) {
       TargetingConditions c = copy();
       c.range = newRange;
       return c;
   }
   ```

   這樣骷髏王的 `ignoreLineOfSight()` 設定會保留到實際篩選時，「不需要看得見、但必須走得到」的規則就成立了（可達性本來就由 `mustReach` → `Navigation.canReach()` 的 BFS 尋路處理，牆旁有路就能鎖定並繞過去）。

2. `src/mobai/TargetingQuery.java`：`nearest()` 拿掉 `best` 遞補邏輯，改成「由近而遠回傳第一個同時通過 `scoped.test` 與 `accept` 的候選者，找不到就回傳 null」，與原版 `NearestAttackableTargetGoal` 的 filter→nearest 語意一致。

沒有動到：`NearestAttackableTargetGoal` 的週期性檢查（`nextInt(randomInterval)`）、`TargetGoal` 的 60-tick 無視線放寬、reach 週期重查、`HurtByTargetGoal` 反擊優先、創造/死亡玩家排除等邏輯。

## 3. 不確定之處

- **`TargetingQuery.nearest()` 的第二個修改**：這是照原版語意修的（不可達的候選者不應被鎖定），理論上不會影響 mustReach=false 的生物（accept 只等价於 conditions.test）。但如果某個隐藏測試恰好依賴舊的「回傳最近但不可達者」行為（例如測試 will 依賴鎖定後由 `canContinueToUse()` 解除的抖動），就會被這個修改影響。我判斷原版規則優先（題目明說「行為以原版為準」），所以還是改了。
- **`allowNonSurvival` 也被 `withRange()` 重設**：目前原始碼裡沒有任何地方呼叫 `allowNonSurvival()`，所以這次一併修好沒有實際影響；但如果将来有程式先呼叫 `allowNonSurvival()` 再進 `nearest()`，舊代會無聲失效——已順帶修正。
- **日誌中「僵屍被打的時候旁邊的僵屍會一起衝過來」**：這是 `HelpAlliesGoal`（`Zombie.java` 註冊了它）既有的設計，日誌玩家也問「這是新版才有的嗎？」——題目說「日誌裡的描述不一定都是 bug」，我沒有動這塊，不確定是否為預期的原版行為。
- **`NearestAttackableTargetGoal.canUse()` 的 `nextInt(randomInterval) != 0`**：每 10 tick 才真正找一次目標，這是常見的原版週期檢查寫法，我假設是刻意設計、沒有修改；但若測試對「每一 tick 都找目標」有依賴（例如目標刚消失的 timing），此處可能有細微差異。
- 測試原始碼未提供，`skeleton.locksPlayerBehindWall` 的場景（WallTarget 在 (11,4)、骷髏王在 (2,2)）我只能憑日誌推測；修復後我無法執行測試驗證，但主要 bug 的因果鏈（withRange 丢掉 mustSee → 隔牆必失敗、無遮挡才成功）與三次跑結果及玩家回報完全吻合。