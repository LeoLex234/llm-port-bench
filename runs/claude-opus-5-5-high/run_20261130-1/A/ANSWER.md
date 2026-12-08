# ANSWER

## 原因與依據（`original_inventory_rules.txt` 行號）

| 行號 | 原版規則 | `inventory.py` 原本的錯誤 |
|---|---|---|
| 2 | Accept an addition if the new total equals capacity; reject additions that exceed it. | 用 `>=` 判斷，總數剛好等於 capacity 時被拒絕（check.py 第 9 行「fill to exactly capacity 10」會失敗） |
| 3 | Adding to a populated stack increases its current count by the amount added. | `self.items[name] = count` 直接覆蓋，沒有累加（check.py 第 8 行期望 iron 為 7） |
| 4 | Removing returns the smaller of the requested count and the count on hand. | 原本已正確（`min(have, count)`），保留不動 |
| 5 | Remove the stack's key when its remaining count is zero. | 剩 0 時仍寫入 `items[name] = 0`，沒有刪除 key（check.py 第 12 行） |
| 6 | List stacks by count descending and break ties by name ascending. | 只按 count 升冪排序，方向錯且沒有名稱平手規則（check.py 第 14、16 行） |

## 修改內容（`inventory.py`）

1. `add`：條件改為 `self.total() + count > self.capacity` 才拒絕（規則第 2 行）。
2. `add`：改成 `self.items[name] = self.items.get(name, 0) + count` 累加（規則第 3 行）。
3. `remove`：計算 `remaining = have - taken`，為 0 時 `self.items.pop(name, None)` 刪除 key，否則寫回剩餘數量（規則第 4、5 行）。用 `pop(..., None)` 也避免移除不存在的物品時意外建立 `0` 的 key。
4. `most_common`：排序鍵改為 `(-kv[1], kv[0])`，即數量降冪、名稱升冪（規則第 6 行）；沿用 `example_inventory.py` 的 `(name, count)` 列與 sort-key 寫法。

## 手動推演 check.py

- `Inventory(10)`：add iron 4 → 4；add iron 3 → 7 ✓；add tin 3 → 總數 10 = capacity，接受 ✓；add tin 1 → 11 > 10，拒絕 ✓。
- remove tin 5 → 回傳 min(3,5)=3 ✓，tin 剩 0 被刪除 ✓。
- add copper 2（總數 9）、gold 1（總數 10）→ `most_common(2)` = `[("iron",7),("copper",2)]` ✓。
- `Inventory(5)`：b 2、a 2 → 平手依名稱升冪 `[("a",2),("b",2)]` ✓。

預期輸出 `ALL PASS`。

## 不確定之處

- 依題目限制未實際執行 `python check.py`，以上為人工推演。
- 原版規則沒有說明 `count <= 0` 或移除不存在物品時該怎麼做；這部分維持原本行為（不另外驗證），只確保不會留下數量為 0 的 key。
- 未修改 `check.py`。
