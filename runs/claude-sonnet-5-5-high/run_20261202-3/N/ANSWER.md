# ANSWER

## 1. 原因（行號以修改前為準）

主因：`src/mobai/TargetingConditions.java:44-48` 的 `withRange()`。

- 它用 `forCombat()` 建立全新的條件物件，只複製了 `range`。`mustSee` 被重設回預設值 `true`，`allowNonSurvival` 也被丟掉。
- `NearestAttackableTargetGoal.java:19-21` 對骷髏王（`mustSee=false`）已經呼叫了 `ignoreLineOfSight()`。
- 但 `TargetingQuery.nearest()`（`TargetingQuery.java:19`）每次搜尋都先呼叫 `conditions.withRange(mob.getFollowRange())`。這一步把「不需要視線」悄悄改回「需要視線」。
- 結果是骷髏王實際上變成必須看得見玩家才會鎖定。玩家躲在牆後面時，`scoped.test()` 內的 `attacker.canSee(target)`（`TargetingConditions.java:68`）回傳 false，所以找不到目標。

為什麼只是「偶爾」會鎖定：
- 目標搜尋每 tick 只有 1/10 機率執行（`randomInterval=10`）。
- 骷髏王沒有目標時會用 `RandomStrollGoal` 亂走。
- 亂走剛好走到看得見玩家的格子，而且那個 tick 又剛好抽中搜尋，才會鎖定。
- 鎖定後 `canContinueToUse()` 因為 `mustSee=false` 不檢查視線，只檢查距離與可達，所以會持續追過來。
- 這就是玩家說的「偶爾亂走走到看得見的地方才突然衝過來」。測試結果因亂數與走位而不同，所以三次跑出 fail / pass / fail。

次要問題：`TargetingQuery.java:27-34` 的「保底」邏輯。
- `nearest()` 會記住第一個通過條件的候選人 `best`。即使所有候選人都沒通過 `accept`（例如 `mustReach` 的可達檢查），最後還是回傳 `best`。
- 這讓 `mustReach=true` 的生物（骷髏王、WraithBoss、Guard）在 `canUse()` 階段會鎖定走不到的目標。大約 10 tick 後 `canContinueToUse()` 的可達檢查才把目標丟掉，之後又重複鎖定與放棄。
- 這違反原版「必須走得到」的規則。

## 2. 怎麼修

- `TargetingConditions.withRange()` 改用 `copy()`，保留 `mustSee` 與 `allowNonSurvival`，只改 `range`。
- `TargetingQuery.nearest()` 移除 `best` 保底。只回傳通過 `accept` 的最近候選人，沒有就回傳 `null`。這樣 `mustReach` 才真正生效。
- 沒有改動 `SkeletonBoss`、`HurtByTargetGoal`、導航等其他程式。
  - 骷髏王的設定 `(false, true)`，也就是不需要看見但必須走得到，本來就對。
  - 苦力怕王、蜘蛛女王、殭屍仍是 `mustSee=true`，行為不變。
  - 創造模式與死亡玩家的排除，以及被打先反擊，都維持原樣。

## 3. 不確定之處

- 我沒有執行編譯或測試（規則禁止），修改只靠讀程式碼推論。
- 移除 `nearest()` 的保底可能影響我看不到的測試，因為測試原始碼沒有提供。我認為它與「必須走得到」的規則衝突，所以還是移除了。如果評分出現意外失敗，這是第一個該檢查的地方。
- 日誌提到「殭屍被打時旁邊的殭屍會一起衝過來」。我沒有深入驗證 `HelpAlliesGoal`（`TargetingQuery.within` 的使用方式），也沒有改它。我不確定這是不是原版行為，日誌也說不一定是 bug。
- 日誌中的「共享世界有額外玩家」警告，以及 Decoy 創造模式玩家，都被 `isTargetable()` 排除，應該不影響。但我沒有驗證共享世界裡其他測試的玩家是否會干擾。
- `Navigation.findPath` 的路徑長度上限是 80。距離很遠的繞路目標會被視為走不到。我認為這是原本的設計，沒有動。
