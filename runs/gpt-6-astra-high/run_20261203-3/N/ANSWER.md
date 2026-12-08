# 修正說明

## 原因（行號皆為修改前）

- `src/mobai/SkeletonBoss.java:9,12-13` 原本已正確設定搜尋範圍 20、反擊優先，以及一般搜尋 `mustSee=false, mustReach=true`，不必修改首領設定。
- `src/mobai/NearestAttackableTargetGoal.java:18-22` 已依 `mustSee=false` 關閉視線要求；但 `src/mobai/TargetingQuery.java:19,24` 先呼叫 `withRange()` 再篩選候選者，而 `src/mobai/TargetingConditions.java:44-47` 的 `withRange()` 用 `forCombat()` 重建預設條件，只設定範圍，丟失了原來的 `mustSee=false`（也丟失 `allowNonSurvival`）。新條件的 `mustSee` 預設為 true（第 9 行），因此牆後玩家在可達性檢查之前就被排除。
- 另一處違反「必須走得到」的問題在 `src/mobai/TargetingQuery.java:22,27-34`：尚未通過 `accept` 就記住 `best`，最後全部候選者都遭拒絕仍回傳它。`src/mobai/TargetGoal.java:30-34` 正是透過這個 predicate 檢查可達性，因此原本可能鎖定無路可走的玩家。修正視線後，這個漏洞也會影響隔牆但完全封閉的玩家。

「偶爾」成功不表示視線規則本身隨機失效：`src/mobai/RandomStrollGoal.java:18-29` 會隨機選擇可達位置，首領可能剛好遊走到能看見玩家的位置，此時錯誤的視線檢查仍可通過；一般搜尋也有隨機啟動間隔（`src/mobai/NearestAttackableTargetGoal.java:10,26-30`），使鎖定時機不同。這與玩家日誌描述吻合。既有輸出三次依序為 60/1、61/0、60/1（通過/失敗），只能證明症狀會變動，不能當作修正後驗證。

## 修改內容

- `src/mobai/TargetingConditions.java`：`withRange()` 改用 `copy()` 後更新範圍，保留視線與模式設定，也不改動原條件物件。
- `src/mobai/TargetingQuery.java`：移除未通過額外檢查的備選目標；依距離順序尋找同時通過條件與 `accept` 的第一個候選者，全數不合格時回傳 null。保留 `accept == null` 的既有語意。
- `ANSWER.md`：新增本說明。

## 檢查與保留行為

僅閱讀原始碼、比對呼叫流程及既有 evidence，並回讀修改內容；依要求沒有執行 Gradle、編譯、測試或其他程式驗證。

靜態檢視確認：骷髏王的 20 格範圍與可達性 predicate 仍保留；苦力怕王、蜘蛛女王、殭屍的 `true, false` 設定仍要求視線、不要求可達。一般搜尋仍排除死亡及創造模式玩家；保留 `allowNonSurvival` 選項不代表一般搜尋會啟用它。反擊 Goal 的優先序 1 高於一般搜尋的 2，且反擊自身也排除死亡及不可被鎖定模式的玩家，相關程式均未改動。

## 不確定之處／尚未驗證

- 沒有測試原始碼，也未執行測試，無法確認隱藏案例或宣稱全部通過。待評分腳本驗證隔牆可達、隔牆不可達、較近不可達而較遠可達、多候選者全不合格、模式與死亡過濾、視線型生物及反擊優先序。
- 日誌提到同一 JVM 的共用世界有其他玩家；這可能影響最近目標選擇，但不能單靠片段判定是否測試隔離失敗，亦不足以取代上述確定的程式原因，未改動世界或測試環境。
- 殭屍協同反擊已有 `HelpAlliesGoal` 的明確註冊（`src/mobai/Zombie.java:11`）；日誌的疑問不是足夠的缺陷依據，因此保留。
- 尋路既有 80 步上限（`src/mobai/Navigation.java:12,50`）；超長繞路是否應算可達，題目未提供足夠規格，未擴大修改尋路行為。
