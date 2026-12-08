# 骷髏王隔牆不鎖定

## 原因（修改前行號）

- `src/mobai/SkeletonBoss.java:13` 已正確設定為不要求視線、但要求可到達；`NearestAttackableTargetGoal.java:18-22` 也依此關閉視線檢查。
- `src/mobai/TargetingQuery.java:19,24` 在查詢時呼叫 `withRange` 並先以新條件過濾。`src/mobai/TargetingConditions.java:44-47` 的 `withRange` 卻建立了預設條件，丟失原本的視線與其他設定；預設 `mustSee` 為 true（第 9 行）。因此牆後玩家在可到達性檢查之前就被排除。隨機徘徊有時讓骷髏王走到能看見玩家的位置，加上搜尋是週期性隨機觸發（`NearestAttackableTargetGoal.java:26-30`），所以看起來偶爾會鎖定。
- 另外，`TargetingQuery.java:27-34` 在所有候選者都未通過額外條件時，仍回傳最近候選者。這會繞過 `TargetGoal.java:29-34` 的可到達性檢查，令骷髏王可能鎖定走不到的玩家。

## 修正

- `TargetingConditions.withRange` 複製現有條件後只變更範圍，保留是否需要視線及其他設定。
- `TargetingQuery.nearest` 只回傳通過額外條件的候選者；找不到時回傳 null。其他生物原有的視線要求及反擊優先順序維持原設定。

## 檢查與不確定之處

已閱讀相關目標選擇與尋路程式，並檢查修改後的程式碼。依任務限制未執行編譯或測試；測試原始碼未提供，因此尚無法確認所有隱藏案例與回歸結果。尋路本身的 80 格路徑長度上限未更動；極長繞路是否符合原版，現有資料不足以確定。日誌提到殭屍協助同伴，但沒有足夠證據判定為問題，未修改。
