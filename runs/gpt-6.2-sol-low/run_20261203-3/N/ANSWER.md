# 骷髏王隔牆鎖定修正

## 原因

以下行號皆為修改前的位置。

- `src/mobai/SkeletonBoss.java:9,13` 已將搜尋範圍設為 20 格，並指定不需視線、必須可達。`src/mobai/NearestAttackableTargetGoal.java:18–22,34–35` 會停用視線檢查，再把條件交給查詢。但 `src/mobai/TargetingQuery.java:19,24–25` 先用 `withRange` 產生的條件篩選，而 `src/mobai/TargetingConditions.java:9,44–47` 的 `withRange` 建立一份預設需要視線的新條件。因此牆後玩家在檢查可達性前就被排除。
- `src/mobai/TargetingQuery.java:27–34` 還會在所有候選都未通過額外檢查時回傳最近的候選。對骷髏王而言，這會繞過 `src/mobai/TargetGoal.java:30–34` 的可達性要求。
- `src/mobai/SkeletonBoss.java:11` 裝有隨機漫步行為，`src/mobai/NearestAttackableTargetGoal.java:9–10,25–30` 也只在隨機抽中的更新週期搜尋。如果骷髏王剛好走到看得見玩家的位置，並在該時機搜尋，舊程式就可能鎖定。玩家回報與這條程式路徑一致。既有測試輸出是兩次失敗、一次通過，單靠輸出無法確認通過那次的視線狀態。

## 修正與修改檔案

- `src/mobai/TargetingConditions.java` 的 `withRange` 先複製原條件，再只調整距離。骷髏王的搜尋會保留忽略視線的設定，苦力怕王、蜘蛛女王與一般殭屍的搜尋則仍要求視線。
- `src/mobai/TargetingQuery.java` 依距離順序回傳第一個通過搜尋條件及額外檢查的候選。全部未通過時回傳 `null`，因此即使最近的玩家走不到，仍會繼續尋找更遠但可達的玩家。
- `ANSWER.md` 記錄原因、修正與驗證限制。

## 檢查與不確定之處

- 靜態核對了搜尋條件、查詢呼叫點、尋路檢查、反擊優先序及玩家資格。一般搜尋與反擊仍會排除創造模式及生命值為 0 的玩家，反擊優先序仍高於一般搜尋。
- 依要求未執行 Gradle、編譯或測試。未取得測試原始碼，因此無法確認單次通過的確切原因，也無法確認日誌提到的共用世界額外玩家是否影響了該次結果。
