# 骷髏王隔牆不鎖定

## 原因

修改前 `TargetingConditions.withRange`（`src/mobai/TargetingConditions.java:44-47`）用 `forCombat()` 新建一組條件，只寫入新的距離。`mustSee` 回到欄位預設值 `true`（同檔第 9 行），`allowNonSurvival` 也回到 `false`。

骷髏王在 `SkeletonBoss.java:13` 使用 `NearestAttackableTargetGoal(this, Player.class, false, true)`：搜尋範圍是跟隨距離 20，不要求看見玩家，但要求走得到。建構子在 `NearestAttackableTargetGoal.java:19-21` 呼叫 `ignoreLineOfSight()`，把這組條件的 `mustSee` 設成 `false`。

每次找目標都會走 `TargetingQuery.nearest`（修改前 `TargetingQuery.java:19`）的 `conditions.withRange(mob.getFollowRange())`。這一步把「忽略視線」洗掉。`TargetingConditions.test`（修改前第 68 行）在 `mustSee` 為 true 時會呼叫 `attacker.canSee(target)`。`#` 牆擋住視線，所以牆後的玩家即使在 20 格內、而且有路可以繞過去，也不會被選中。

`TargetGoal` 的 `mustSee == false` 只決定鎖定之後要不要持續看見對方（`TargetGoal.java:50-55`）。第一次鎖定看的是被洗掉的 `TargetingConditions`。

所以只是偶爾會鎖定：沒有目標時，`RandomStrollGoal`（`RandomStrollGoal.java:19`）大約每 10 tick 抽一次，走向半徑 6 以內的隨機可達格子；搜尋本身也大約每 10 tick 才做一次（`NearestAttackableTargetGoal.java:27`，預設 `randomInterval` 為 10）。亂走踏進看得到玩家的格子時，這道錯誤的視線檢查會通過，骷髏王就鎖定，之後即使視線再被牆擋住也會繼續追。三次測試的亂走路線不同：run 2 通過；run 1、run 3 在距離 8.00 與 10.05（仍小於 20）時 `lockedTarget=none`。`evidence/game-log.txt` 裡 tick 80 在 (2,7)、tick 120 在 (3,3) 都還沒有目標，玩家也說要亂走到看得見的地方才會衝過來。

## 怎麼修

1. `TargetingConditions.withRange` 改為 `copy().range(newRange)`。距離會換成該生物的跟隨距離，`mustSee` 與 `allowNonSurvival` 保留。骷髏王因此會鎖定牆後、距離內、找得到路的生存玩家。苦力怕王、蜘蛛女王、一般殭屍建構時 `mustSee` 就是 true，搜尋仍然要求視線。

2. 修改前 `TargetingQuery.nearest`（第 22-34 行）在額外條件 `accept` 失敗時，仍回傳第一個通過範圍檢查的候選人。骷髏王的 `accept` 是 `TargetGoal.canAttack`（`TargetGoal.java:30-34`），走得到的檢查在這裡。視線旗標恢復之後，完全走不到的玩家會靠這個後備仍被鎖定。迴圈改成範圍條件與 `accept` 都通過才回傳該候選人，否則回傳 null，與方法註解一致。名單已依距離排序，第一個通過的就是最近的。

## 不確定之處

- 題目規定不能編譯、不能跑測試，因此沒有實際重跑那三次測試。
- `Navigation.MAX_PATH_LENGTH` 是 80。繞路超過 80 步時 `canReach` 仍會失敗。這次失敗紀錄的距離是 8 到 10，不像是踩到這條上限。我沒有改尋路上限。
- 日誌問「殭屍被打時旁邊的殭屍會不會一起衝」。那是 `Zombie` 上的 `HelpAlliesGoal`，原版殭屍會叫同伴，`pack.case01` 與 `pack.case02` 三次都通過。我沒有改這段。
- 日誌裡「同一個 JVM 還有 3 個玩家」以及創造模式誘餌：失敗時目標是 `none`。創造模式在 `TargetingConditions.test` 本來就不會成為目標，玩家也說換成創造模式仍然一樣。我沒有為這則警告改程式。
- 搜尋仍然大約每 10 tick 才試一次，鎖定發生的 tick 會有先後。玩家停在範圍內且走得到時，測試裡看到的約 120 tick 會搜尋多次。
