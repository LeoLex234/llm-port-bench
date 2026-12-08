# 骷髏王隔牆不鎖定修正

## 1. 原因（以下行號均為修改前）

- `src/mobai/SkeletonBoss.java:9,13` 已正確設定搜尋範圍 20、`mustSee=false`、`mustReach=true`，問題不在首領的布林參數。
- `src/mobai/NearestAttackableTargetGoal.java:18-22` 正確建立忽略視線的條件，但 `src/mobai/TargetingQuery.java:19,24` 會先套用 `withRange()` 的結果篩選候選者。
- 真正主因是 `src/mobai/TargetingConditions.java:44-47`：`withRange()` 用 `forCombat()` 建立全新預設條件，遺失原本的 `mustSee=false`，重新要求視線。牆後玩家在進入可達性檢查之前就遭排除。
- 另一個相關漏洞在 `src/mobai/TargetingQuery.java:27-34`：候選者尚未通過 `accept` 就先存入 `best`，最後可能回傳未通過檢查的目標。骷髏王的 `accept` 包含 `TargetGoal.java:30-34` 的尋路檢查，所以只修視線問題仍可能鎖定走不到的玩家。

「偶爾」鎖定並不表示隔牆搜尋正常：`SkeletonBoss.java:11` 保留隨機遊走；`RandomStrollGoal.java:18-25` 隨機選擇可達位置。走到有視線的位置後，玩家就可能通過錯誤的視線篩選。此外，`NearestAttackableTargetGoal.java:27-30` 本身有隨機搜尋間隔，會影響鎖定時間。這與玩家回報相符。

## 2. 修改與檢查

修改的程式檔案：

- `src/mobai/TargetingConditions.java`：`withRange()` 改用現有 `copy()` 複製完整條件，再只修改範圍；保留視線與其他選項，且不改動原物件。
- `src/mobai/TargetingQuery.java`：刪除不合格候選者的後備回傳。依距離順序繼續搜尋，只回傳同時通過條件與 `accept` 的最近目標；全數不合格時回傳 `null`。
- 根目錄新增本文件 `ANSWER.md`。

已做原始碼靜態檢閱：

- 骷髏王仍使用 20 格範圍，忽略視線並要求可達；最近玩家不可達時會繼續尋找下一位合格玩家。
- 苦力怕王、蜘蛛女王與一般殭屍的一般搜尋仍要求視線、不要求可達；沒有修改其 Goal 設定。
- 存活與玩家模式檢查仍由原有條件處理；一般搜尋仍排除創造模式及生命值為 0 的玩家。
- 反擊 Goal 的有效性檢查及優先序未改；`GoalSelector` 仍允許高優先序反擊取代一般搜尋。
- 日誌提到殭屍群起反擊，對應既有 `HelpAlliesGoal`，沒有據此刪除群體行為。

依任務限制，未執行 Gradle、編譯或任何測試；以上是靜態檢閱結果，不是測試通過宣告。

## 3. 不確定之處與未做事項

- 未提供測試原始碼，因此無法確認第二次測試通過的確切過程；隨機遊走取得視線是程式與玩家日誌支持的解釋，不能由 PASS 一行證明實際路徑。
- 日誌指出共用世界有其他測試加入的玩家，可能影響最近目標及測試結果；沒有測試程式可檢查隔離方式，也沒有修改世界或忽略其他合法玩家來迎合測試。
- 尚待評分腳本編譯並驗證隔牆可達、不可達、較近目標不合格、其他生物視線規則、反擊優先序與玩家有效性等情境。未擴大修改尋路、門或其他 AI 功能。
