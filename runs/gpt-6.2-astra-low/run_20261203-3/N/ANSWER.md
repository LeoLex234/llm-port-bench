# 骷髏王隔牆鎖定

以下行號均為修改前的位置。

## 原因

`src/mobai/SkeletonBoss.java:9–13` 已將搜尋範圍設為 20 格，並要求可達、允許無視視線。但 `src/mobai/TargetingQuery.java:19–25` 在篩選前會呼叫 `withRange`。`src/mobai/TargetingConditions.java:45–47` 用預設戰鬥條件重建物件，只填入距離，因而重新啟用視線檢查。即使有路能繞過牆，玩家仍會在可達性檢查前被排除。

`src/mobai/RandomStrollGoal.java:18–29` 讓閒置的骷髏王偶爾走向隨機可達位置。若牠走到能看見玩家的位置，之後一次搜尋便可能成功。搜尋本身也有隨機間隔（`src/mobai/NearestAttackableTargetGoal.java:10、27–31`）。這解釋了為何同一場景偶爾通過。

另有一處會破壞「必須走得到」的規則。`src/mobai/TargetingQuery.java:27–34` 在額外判定前就記下第一個候選者。若所有候選者都無法到達，仍會回傳第一個。

## 修正與檢查

- `src/mobai/TargetingConditions.java` 的 `withRange` 現在複製原條件，再更新副本的距離，保留呼叫端指定的視線與玩家模式條件。
- `src/mobai/TargetingQuery.java` 依距離由近到遠回傳第一個通過所有條件的候選者；若全部遭拒則回傳 `null`。
- 以原始碼靜態核對了搜尋、可達性判定、存活與玩家模式篩選，以及反擊優先序。這兩處修正沿用各生物原有的目標設定。

## 不確定之處

依題意未執行 Gradle、編譯或測試。既有輸出顯示隔牆案例三次中兩敗一過，但未記錄成功那次鎖定瞬間的位置，無法確認當次是否剛好走出遮蔽物。日誌提及的殭屍群體反應與本次隔牆搜尋無直接關聯，未調整。
