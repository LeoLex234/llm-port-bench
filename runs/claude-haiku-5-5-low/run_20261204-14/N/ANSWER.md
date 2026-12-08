# N 題：骷髏王隔牆不鎖定

## 1. 原因

- `src/mobai/TargetingConditions.java:44-48`（修改前）：`withRange()` 用 `forCombat()` 建立新物件，只帶入新的距離，**沒有複製原本的 `mustSee`（看不看得見）與 `allowNonSurvival`**。`forCombat()` 預設 `mustSee = true`，所以原本設成「不需要看見」的條件被悄悄改回「必須看見」。
- `src/mobai/TargetingQuery.java:19`：`nearest()` 每次查詢都呼叫 `conditions.withRange(...)`，因此骷髏王的條件在這裡被改壞。
- `src/mobai/NearestAttackableTargetGoal.java:19-21`：骷髏王建構時 `mustSee = false`，會呼叫 `ignoreLineOfSight()`；這個設定到了 `TargetingQuery` 就失效。
- 為什麼只是「偶爾」：`NearestAttackableTargetGoal.canUse()`（第 27 行）有 `randomInterval = 10` 的隨機閘門，約每 10 次才查一次。查詢時條件又被當成「必須看見」，所以只有在查詢的那一刻剛好看得到玩家（亂走到牆的另一側）才會鎖定，之後 `TargetGoal` 的 `canContinueToUse` 因為 `mustReach` 允許走過去，但鎖定本身沒發生。日誌中「偶爾亂走到看得見的地方才衝過來」正是這個行為。
- 測試對應：`test-output.txt` 三次執行中，run 2 通過，run 1 與 run 3 失敗（`dist=8.00`、`dist=10.05`，`lockedTarget=none`），與隨機閘門造成的時機差異一致。

## 2. 怎麼修

把 `TargetingConditions.withRange()` 改成先 `copy()` 再設定新距離：

```java
TargetingConditions c = copy();
c.range = newRange;
return c;
```

這樣 `mustSee` 與 `allowNonSurvival` 都會被保留，骷髏王不需看見也能以 20 格搜尋，並仍要求 `mustReach`（`TargetGoal.canAttack` 的走得到檢查）。

影響範圍檢查（僅讀取，未執行）：
- `withRange` 只在 `TargetingQuery.nearest` 被呼叫。
- `allowNonSurvival()` 在程式中沒有任何呼叫端，所以複製它不會改變其他生物的行為。
- 其他生物（殭屍、苦力怕王、蜘蛛女王等）的 `mustSee` 原本就是 `true`（預設值），複製後結果相同，行為不變。
- 創造模式玩家與死亡玩家仍由 `TargetingConditions.test` 排除，沒有改動。

## 3. 不確定之處

- 我沒有編譯或執行測試（依規定由評分腳本負責），以上結論是靠閱讀程式碼推導，尚未實際驗證。
- `test-output.txt` 的警告「other suite is running in the same JVM: 3 extra players present」顯示測試與其他套件共用同一個世界。我認為這不是主因（日誌中玩家已確認把旁邊玩家改成創造模式仍然發生，且創造模式玩家本來就會被排除），但共享世界可能還會影響 `TargetingQuery.nearest` 的排序與候選，我沒有深入確認。
- `Navigation.canReach` 與 `LineOfSight.canSee` 我只看了呼叫端，沒有逐行檢查；若骷髏王走得到的判定本身有誤，這次修正不會涵蓋。
- 日誌中「僵屍被打時旁邊的僵屍一起衝過來」是否為新版行為，我沒有修改，因為這不在本題的症狀範圍內（尚未確認是否為 bug）。
- 沒有修改 `NearestAttackableTargetGoal` 的隨機閘門（`randomInterval = 10`）。它是原版的設計意圖還是額外的延遲，我沒有把握，因此保持原樣。
