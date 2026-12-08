# 骷髏王隔牆鎖定修正

## 原因

- `src/mobai/SkeletonBoss.java:9–13` 原本就把搜尋範圍設為 20 格，並以 `mustSee=false`、`mustReach=true` 搜尋玩家。`src/mobai/TargetingQuery.java:19,24` 在篩選候選者前呼叫 `withRange()`，但 `src/mobai/TargetingConditions.java:44–47` 建立了預設條件，把視線要求恢復為 `true`。因此即使有路，隔牆玩家也會在路徑檢查前被跳過。
- `src/mobai/SkeletonBoss.java:11` 的閒逛行為會改變骷髏王的位置。如果牠恰好走到看得到玩家的格子，下一次搜尋就可能鎖定。`src/mobai/NearestAttackableTargetGoal.java:26–30` 的隨機判定只決定何時搜尋。這與遊戲日誌的描述及測試輸出的失敗、通過、失敗順序相符。
- `src/mobai/TargetingQuery.java:27–34` 還會在所有候選者都未通過 `accept` 時回傳第一個通過基本條件的候選者。這會繞過 `src/mobai/TargetGoal.java:29–35` 的可達性判定，讓必須走得到目標的 Goal 鎖定走不到的候選者。

## 修正

- `src/mobai/TargetingConditions.java` 的 `withRange()` 改用 `copy()` 保留原條件，再設定新範圍。
- `src/mobai/TargetingQuery.java` 移除候補回傳。查詢依距離由近到遠，回傳第一個同時通過搜尋條件與 `accept` 的候選者，沒有合格候選者時回傳 `null`。
- 靜態核對了骷髏王的 20 格玩家搜尋與可達性檢查、苦力怕王／蜘蛛女王／殭屍的視線設定，以及反擊優先序和死亡、創造模式玩家的排除條件。未執行 Gradle、編譯或測試。

## 不確定之處

缺少測試原始碼與每次執行的移動軌跡，無法確認第二次通過時骷髏王在哪一格取得目標，也無法判定共用世界中的額外玩家對那次結果有何影響。導航仍沿用現有的 80 步路徑上限，這次沒有調整。
