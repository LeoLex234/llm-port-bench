# 骷髏王隔牆鎖定

## 原因（行號以修改前為準）

`src/mobai/SkeletonBoss.java:9–13` 已正確設定搜尋半徑 20 格、無須視線、必須可達。`src/mobai/TargetingQuery.java:19` 在搜尋前呼叫 `withRange`，但 `src/mobai/TargetingConditions.java:44–47` 從預設戰鬥條件重新建立物件，遺失了忽略視線的設定。結果是玩家即使在範圍內且有路可達，只要視線被牆擋住，就會在 `TargetingQuery.java:24–25` 被跳過。

骷髏王閒置時會隨機走動（`src/mobai/RandomStrollGoal.java:18–29、38–39`），一般目標搜尋每次也只有十分之一機會執行（`src/mobai/NearestAttackableTargetGoal.java:9–10、26–31`）。若剛好繞到看得到玩家的位置，又在那時搜尋，就能鎖定。這與既有紀錄中兩次失敗、一次通過的現象一致。

另有一條路徑會違反「必須可達」：`src/mobai/TargetingQuery.java:27–34` 在執行額外篩選前先記住最近候選者。即使所有候選者都沒通過 `TargetGoal.java:30–34` 的可達性檢查，仍會回傳第一個候選者。

## 修正與檢查

- `src/mobai/TargetingConditions.java` 的 `withRange` 使用既有的 `copy()` 複製原條件，再改副本的距離。骷髏王因此可搜尋牆後玩家，苦力怕王、蜘蛛女王及一般殭屍則沿用各自的視線要求。
- `src/mobai/TargetingQuery.java` 依距離順序回傳第一個通過全部條件的候選者。遇到不可達的玩家會繼續找，全部被排除時回傳 `null`。
- 已靜態核對目標註冊、存活與遊戲模式篩選、可達性檢查及反擊優先順序。依題意未執行 Gradle、編譯或測試。

## 不確定之處

現有日誌缺少第二次測試鎖定瞬間的位置與視線資料，因此無法確認當次走過的路徑或其他玩家的影響。殭屍呼援的回報與這次隔牆搜尋無直接關聯，未調整該行為。修正後的執行結果仍待評分腳本驗證。
