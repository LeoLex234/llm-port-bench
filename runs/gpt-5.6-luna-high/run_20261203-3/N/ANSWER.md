# 作答

## 1. 原因

修改前 `src/mobai/TargetingConditions.java:45` 的 `withRange` 使用
`TargetingConditions.forCombat()` 建立新條件，只設定新的距離，沒有保留原條件的
`mustSee` 與 `allowNonSurvival`。

骷髏王在 `src/mobai/SkeletonBoss.java:13` 使用 `mustSee=false, mustReach=true`；
`NearestAttackableTargetGoal` 會在 `src/mobai/NearestAttackableTargetGoal.java:20-22`
呼叫 `ignoreLineOfSight()`。但 `TargetingQuery.nearest` 在
`src/mobai/TargetingQuery.java:19` 透過 `withRange` 產生篩選條件時，視線設定被重設為
預設的 `mustSee=true`，所以隔牆玩家在進入「可到達」檢查前就被排除。

這也解釋了為什麼只是偶爾鎖定：骷髏王亂走到能看見玩家的位置時，重設後的視線條件
才會通過，於是看起來像隨機恢復正常。

## 2. 怎麼修

修改 `withRange` 改用 `copy()` 複製既有條件，再覆寫距離。這會保留
`mustSee`、`allowNonSurvival` 等條件設定，因此骷髏王仍然不要求視線，但仍要求玩家
在追蹤範圍內且有可行走路徑；其他需要視線的生物也維持原本行為。

## 3. 不確定之處

本任務明確要求不執行編譯與測試，因此沒有在本地驗證 GameTest 或編譯結果；由評分腳本
負責確認。除此之外，沒有發現需要一併修改的目標選擇或尋路邏輯。
