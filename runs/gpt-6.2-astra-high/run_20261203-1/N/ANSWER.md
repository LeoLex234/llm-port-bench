# 骷髏王隔牆鎖定修正

## 原因（行號以修改前為準）

- `src/mobai/SkeletonBoss.java:9–13` 已將搜尋範圍設為 20 格，並指定 `mustSee=false`、`mustReach=true`。`src/mobai/NearestAttackableTargetGoal.java:18–22` 也正確關閉了視線檢查。問題出在 `src/mobai/TargetingConditions.java:44–47` 的 `withRange`：它用 `forCombat()` 建立新條件，只填入距離，使 `mustSee` 回到第 9 行的預設值 `true`。`src/mobai/TargetingQuery.java:19–25` 用這份條件先篩選候選，牆後的玩家因此在尋路檢查之前就被排除。
- 偶爾能鎖定，是因為骷髏王閒置時會隨機走動（`src/mobai/RandomStrollGoal.java:18–29、38–39`），而一般搜尋預設每次只有十分之一的機會執行（`src/mobai/NearestAttackableTargetGoal.java:9–10、26–31`）。若牠剛好繞到看得見玩家的位置，並在視線暢通時搜尋，就能鎖定玩家。
- 另有一處會破壞「必須走得到」的規則。`src/mobai/TargetingQuery.java:27–34` 在執行額外的 `accept` 判斷前就記住第一個候選。當所有候選都被 `TargetGoal.canAttack` 的可達性檢查拒絕時（`src/mobai/TargetGoal.java:30–34`），舊程式仍會回傳那個候選。

## 修改與檢查

- `src/mobai/TargetingConditions.java` 的 `withRange` 改用 `copy().range(newRange)`。新條件沿用呼叫端的視線與玩家模式設定，原條件保有原本的距離。
- `src/mobai/TargetingQuery.java` 的 `nearest` 依距離由近到遠檢查所有候選，只回傳第一個通過全部條件的目標。若最近的玩家走不到，骷髏王會繼續檢查下一位。若全部被排除，便回傳 `null`。
- 靜態核對了搜尋與反擊流程。骷髏王搜尋 20 格內可達的玩家。苦力怕王、蜘蛛女王與一般殭屍仍要求視線，且不要求可達。這四種生物都將反擊排在一般搜尋之前，兩種目標選擇流程都會排除創造模式及已死亡的玩家。

## 不確定之處

既有紀錄中，隔牆案例三次有兩次失敗、一次通過。紀錄未列出通過那次鎖定當下的位置與視線，因此無法確認當次的行走路線或共用世界中其他玩家的影響。殭屍已註冊 `HelpAlliesGoal`，日誌提到的群體反應未納入修改。依任務限制，本次僅做靜態核對，未執行 Gradle、編譯或測試。
