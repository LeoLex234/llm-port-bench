# 原因

- `src/mobai/TargetingConditions.java:44-47`（修改前）：`withRange()` 用 `forCombat()` 建立全新的預設條件，只複製範圍，沒有保留原條件的 `mustSee=false`。因此 `NearestAttackableTargetGoal` 雖然為骷髏王呼叫了 `ignoreLineOfSight()`，`TargetingQuery.nearest()` 在第 19 行重新套搜尋範圍後，實際用來初篩候選者的條件又變回「必須看見」，牆後玩家便被排除。
- 之所以只是偶爾成功，是骷髏王仍有 `RandomStrollGoal`，而目標搜尋又以隨機間隔執行。若隨機漫步恰好走到能看見玩家的位置，之後某次搜尋抽中執行時就會鎖定；沒有走到可見位置時則不會鎖定。
- `src/mobai/TargetingQuery.java:27-34`（修改前）另有相關缺口：候選者即使沒有通過額外的 `accept`（對骷髏王而言包含 `canReach`），方法最後仍會回傳第一個候選者。修正視線條件後，這會讓骷髏王可能鎖定實際走不到的玩家，違反原版規則。

# 怎麼修

- 將 `TargetingConditions.withRange()` 改成先 `copy()`，再覆寫範圍，保留 `mustSee`、`allowNonSurvival` 等既有條件。骷髏王因此能忽略牆的視線遮擋；苦力怕王、蜘蛛女王與殭屍原本的 `mustSee=true` 仍會保留。
- 移除 `TargetingQuery.nearest()` 回傳未通過 `accept` 候選者的 fallback；沒有任何候選者通過可達性等額外檢查時回傳 `null`，確保骷髏王只鎖定走得到的玩家。
- 反擊優先級、創造模式與死亡玩家過濾均未修改。

# 不確定之處

- 依任務限制未編譯、未執行測試；結果需由評分腳本驗證。
- 測試原始碼未提供，因此無法確認隱藏測試的完整場景，但修改與題目列出的視線、可達性及玩家有效性規則一致。
