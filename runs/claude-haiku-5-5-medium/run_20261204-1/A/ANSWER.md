# ANSWER

## 原版規則依據

`original_inventory_rules.txt` 沒有編號，以下依檔案行號對應並自訂編號 R1–R5：

- R1（第 2 行）：新總數等於 capacity 時接受；超過 capacity 才拒絕。
- R2（第 3 行）：對已有的堆疊加入數量時，數量會累加到目前數量上。
- R3（第 4 行）：移除時回傳「要求數量」與「持有數量」中較小者。
- R4（第 5 行）：剩餘數量為 0 時刪除該堆疊的 key。
- R5（第 6 行）：依數量由大到小排序，數量相同時依名稱由小到大排序。

`example_inventory.py` 第 5 行示範了 `(name, count)` 列的 Python 排序寫法（`sorted(items.items(), key=...)`），本次 `most_common` 沿用此表示法。

## 修改內容（`inventory.py`）

1. `add`（原第 10 行）：`>=` 改為 `>`，依 R1 讓總數恰等於 capacity 的新增可以成功（check.py 第 9 行「fill to exactly capacity 10」）。
2. `add`（原第 12 行）：`self.items[name] = count` 改為 `self.items[name] = self.items.get(name, 0) + count`，依 R2 累加既有數量（check.py 第 8 行）。
3. `remove`（原第 19 行）：先計算 `remaining = have - taken`；若為 0 則 `self.items.pop(name, None)` 刪除 key，否則寫回剩餘數量，依 R4（check.py 第 12 行「zero count must delete key」）。
   - `remove` 的回傳值 `taken = min(have, count)` 本來就符合 R3，未修改。
4. `most_common`（原第 27 行）：排序鍵由 `kv[1]` 改為 `(-kv[1], kv[0])`，依 R5 數量遞減、同數量名稱遞增（check.py 第 14、16 行）。

## 手動逐行驗證 check.py（未執行）

- 容量 10：iron 4 → 7（R2）；tin 3 使總數達 10 → 接受（R1）；tin 1 使總數變 11 → 拒絕。
- `remove("tin", 5)`：have=3，taken=3，回傳 3（R3），剩餘 0 → key 被刪除（R4）。
- copper 2、gold 1：總數 10，皆接受。
- `most_common(2)`：iron 7、copper 2 → `[("iron", 7), ("copper", 2)]`（R5）。
- inv2 容量 5：a 2、b 2 → 總數 4，皆接受；`most_common(2)` → `[("a", 2), ("b", 2)]`（同數量依名稱遞增，R5）。

以上皆為人工推導，未執行 `python check.py`（依題目限制）。

## 不確定之處

- 原版規則檔只描述行為，沒有原始程式碼行號可引用，因此以規則檔行號與自訂 R1–R5 編號作為依據。
- `add` 對 `count` 為負數或 0 的情況未在規則中說明，本次未特別處理，維持原有行為（僅改比較與累加）。
- `remove` 對不存在的名稱會回傳 0 且不建立 key（因為剩餘 0 時走 `pop`），這是依 R4 的推論，規則檔未明確寫出。
- check.py 未被修改。
