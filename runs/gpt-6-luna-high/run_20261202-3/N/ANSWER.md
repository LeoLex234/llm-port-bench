# 作答

## 原因

修改前的 `src/mobai/TargetingConditions.java:45-47` 中，`withRange()` 以新的預設條件取代原條件，只設定了距離。骷髏王建立目標條件時呼叫 `ignoreLineOfSight()`，但 `TargetingQuery.nearest()` 又呼叫 `withRange()`；重設後 `mustSee` 回到 `true`，所以隔牆玩家在候選篩選時被排除。玩家只有在骷髏王偶然走到能看見玩家的位置時才會被選中，表現為「偶爾」鎖定。

另外，修改前 `src/mobai/TargetingQuery.java:22-34` 在所有候選都未通過 `accept`（包括尋路不可達）時，仍會回傳最近的基本合格候選。這與骷髏王必須走得到目標的規則不符。

## 修正

- `TargetingConditions.withRange()` 改為複製原條件再更新距離，保留視線與玩家模式設定。骷髏王因此可以隔牆搜尋，其他必須看見目標的生物仍保留各自的視線條件。
- `TargetingQuery.nearest()` 在沒有候選通過額外接受條件時回傳 `null`，不再選中不可達目標；可達性仍由目標 Goal 的 `canAttack()` 判定。

## 不確定之處

- 未執行編譯或測試，實際結果由評分腳本確認。
- `NearestAttackableTargetGoal` 仍按隨機間隔執行搜尋，因此首次取得目標的 tick 數可能不同；這不影響視線條件與可達性規則。
