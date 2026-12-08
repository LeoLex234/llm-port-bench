# 骷髏王隔牆不鎖定

## 原因

- `src/mobai/SkeletonBoss.java:9–13` 已把玩家搜尋範圍設為 20 格，並指定 `mustSee=false`、`mustReach=true`。`src/mobai/NearestAttackableTargetGoal.java:18–22` 也確實關閉視線檢查。
- `src/mobai/TargetingQuery.java:19–25` 在篩選候選人前呼叫 `withRange()`。`src/mobai/TargetingConditions.java:44–47` 原先用 `forCombat()` 建立新條件，讓 `mustSee` 回到預設的 `true`（第 9 行）。因此牆後的玩家會在查詢的第一道條件被排除，即使有路可繞，也到不了 `src/mobai/TargetGoal.java:30–34` 的尋路檢查。
- `src/mobai/RandomStrollGoal.java:18–29` 會讓沒有目標的骷髏王隨機走動，而 `src/mobai/NearestAttackableTargetGoal.java:26–31` 只在隨機抽查命中時搜尋。如果骷髏王剛好走到看得見玩家的位置，且當下觸發搜尋，就可能鎖定玩家。這個機制符合玩家回報，以及 `evidence/test-output.txt` 三次執行依序失敗、通過、失敗的結果。
- 另外，`src/mobai/TargetingQuery.java:22–34` 原先會在所有候選人都未通過額外檢查時，退回第一個符合基本條件的候選人。對骷髏王而言，這會讓不可達的玩家被選中。

## 修改的檔案與修法

- `src/mobai/TargetingConditions.java` 的 `withRange()` 先複製現有條件，再更新副本的範圍，保留呼叫端設定的視線與玩家模式條件。
- `src/mobai/TargetingQuery.java` 依距離檢查候選人，回傳第一個通過所有條件的目標。若只找到不可達的玩家，查詢回傳 `null`。
- `ANSWER.md` 記錄原因、修法、檢查及不確定之處。

## 檢查

靜態比對兩處程式變更，並沿著呼叫端核對目標篩選和優先序。依程式流程，20 格內可達的牆後玩家能通過骷髏王的搜尋，較近但不可達的玩家會被略過。苦力怕王、蜘蛛女王和一般殭屍的通常搜尋仍要求視線。反擊仍有較高優先序，通常搜尋與直接反擊都會排除創造模式及死亡玩家。

## 不確定之處

- 題目未提供測試原始碼，也未提供通過那次的逐刻紀錄，因此無法確認那一次通過時骷髏王的實際位置，或共享世界裡的額外玩家是否影響結果。
- 一般殭屍呼援有既有的 `HelpAlliesGoal`，因此保留該行為。日誌不足以判定它從哪個版本開始出現。
- 依任務限制，未執行 Gradle、編譯或測試。修正後的實際運行結果待評分腳本驗證。
