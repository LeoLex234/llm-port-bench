# ANSWER

## 結論

`inventory.py` 共有四處 bug（`add` 的容量邊界、`add` 的堆疊累加、`remove` 的歸零刪 key、`most_common` 的排序鍵），已全部修正；`check.py` 未更動。修正後依 `check.py` 逐行推演，11 個斷言全部成立，會印出 `ALL PASS`。

## 依據（原版規則引用）

本題的原版行為參考是 `original_inventory_rules.txt`，其 5 條編號規則如下（引用右欄規則編號，括號內為該規則在檔案中的行號）：

| 規則 | 原文 | 出處 |
| --- | --- | --- |
| 規則 1 | Accept an addition if the new total equals capacity; reject additions that exceed it. | `original_inventory_rules.txt:2` |
| 規則 2 | Adding to a populated stack increases its current count by the amount added. | `original_inventory_rules.txt:3` |
| 規則 3 | Removing returns the smaller of the requested count and the count on hand. | `original_inventory_rules.txt:4` |
| 規則 4 | Remove the stack's key when its remaining count is zero. | `original_inventory_rules.txt:5` |
| 規則 5 | List stacks by count descending and break ties by name ascending. | `original_inventory_rules.txt:6` |

名稱／API 對應依 `TASK.md` 的說明：原版契約的堆疊 key = Python dict 的 key，手持數量 = dict 的值，排名輸出 = Python `(name, count)` 對。

各規則與 bug 的對應：

- **規則 1 → `add` 的容量邊界寫錯。** 原本是 `if self.total() + count >= self.capacity: return False`，這把「新總數剛好等於容量」也一併拒絕。規則 1 明講「等於容量要接受，只有超過才拒絕」，且 `check.py:9` 要求 `add("tin", 3)` 在 iron 已有 7 個、容量 10 時必須成功。故條件改為 `>`，只在 `total() + count > capacity` 時拒絕（`check.py:10` 的 `add("tin", 1)` 因此仍正確失敗）。
- **規則 2 → `add` 覆蓋而非累加。** 原本是 `self.items[name] = count`，對已存在的堆疊會直接把數量蓋掉。規則 2 要求「加到已有堆疊要在目前數量上增加」。`check.py:6-8` 要求 `add("iron", 4)` 再 `add("iron", 3)` 之後是 7 而不是 3，故改為 `self.items[name] = self.items.get(name, 0) + count`（新名稱時 `get` 回傳 0，行為等價於新建堆疊）。
- **規則 3 → 原本正確，保留。** `taken = min(have, count)` 已符合「回傳請求數與手持數中較小者」，未修改。
- **規則 4 → `remove` 留下零數量空堆疊。** 原本是 `self.items[name] = have - taken`，扣到 0 時 key 仍然存在，`"tin" not in inv.items`（`check.py:12`）會失敗。規則 4 要求「剩餘為零時移除該 key」，故改為：剩餘為 0 時 `self.items.pop(name, None)`，否則才寫回新數量。回傳值仍是 `taken`（規則 3）。
- **規則 5 → `most_common` 排序方向與並列處理都錯。** 原本是 `key=lambda kv: kv[1]`：這是 count **升序**（取到的是最少而不是最多），而且沒有做同分並列的 name 升序。規則 5 要求 count 降序、同分時 name 升序，故排序鍵改為 `(-kv[1], kv[0])`。`check.py:14` 驗證降序（iron 7 > copper 2 > gold 1），`check.py:16` 驗證同分並列（a、b 都是 2，a 要排前面）。此寫法沿用 `example_inventory.py:5` 的 `sorted(items.items(), key=lambda ...)` 慣例，只是鍵由 `row[0]` 換成「count 降序 + name 升序」的組合鍵。

## 修改內容

只改 `inventory.py`，`check.py`、`example_inventory.py`、`original_inventory_rules.txt`、`TASK.md` 均未動。

```diff
     def add(self, name, count=1):
         """Add items; total item count may not exceed capacity. Returns True if added."""
-        if self.total() + count >= self.capacity:
+        if self.total() + count > self.capacity:
             return False
-        self.items[name] = count
+        self.items[name] = self.items.get(name, 0) + count
         return True
 
     def remove(self, name, count=1):
         """Remove items; returns number actually removed. Removing to zero deletes the key."""
         have = self.items.get(name, 0)
         taken = min(have, count)
-        self.items[name] = have - taken
+        remaining = have - taken
+        if remaining == 0:
+            self.items.pop(name, None)
+        else:
+            self.items[name] = remaining
         return taken
 
     def total(self):
         return sum(self.items.values())
 
     def most_common(self, n):
         """Return the n (name, count) pairs with the largest counts, ties broken by name ascending."""
-        return sorted(self.items.items(), key=lambda kv: kv[1])[:n]
+        return sorted(self.items.items(), key=lambda kv: (-kv[1], kv[0]))[:n]
```

## 手工驗證（未執行任何指令或測試）

依題目限制沒有執行 `python check.py`，以下為逐行推演（`inv = Inventory(10)`）：

| `check.py` 行 | 動作 | 修後狀態／回傳 | 成立 |
| --- | --- | --- | --- |
| 6 | `add("iron", 4)` | 0+4=4 ≤ 10，`{"iron":4}` → `True` | 是 |
| 7 | `add("iron", 3)` | 規則 2：4+3=7，`{"iron":7}` → `True` | 是 |
| 8 | `items.get("iron") == 7` | 7 | 是 |
| 9 | `add("tin", 3)` | 規則 1：7+3=10 等於容量 → 接受，`{"iron":7,"tin":3}` → `True` | 是 |
| 10 | `not add("tin", 1)` | 規則 1：10+1=11 > 10 → `False`，`not False` 為真 | 是 |
| 11 | `remove("tin", 5) == 3` | 規則 3：`min(3,5)=3` | 是 |
| 12 | `"tin" not in items` | 規則 4：剩餘 0 → 已 `pop`，剩 `{"iron":7}` | 是 |
| 13 | `add("copper",2)`；`add("gold",1)` | 7+2=9 接受；9+1=10 等於容量，規則 1 接受 | 是 |
| 14 | `most_common(2)` | 鍵 `(-7,'iron'),(-1,'gold'),(-2,'copper')` → `[("iron",7),("copper",2),("gold",1)][:2]` | 是 |
| 15 | `Inventory(5)`；`add("b",2)`；`add("a",2)` | 0+2=2、2+2=4 皆 ≤ 5，`{"b":2,"a":2}` | 是 |
| 16 | `most_common(2)` | 同分 2，name 升序 → `[("a",2),("b",2)]` | 是 |

`fails` 為空，故 `check.py:17` 印出 `ALL PASS`。

## 不確定之處

1. **沒有真正的原版 Java 來源可引用。** `TASK.md` 的背景是 1.12.2 Galacticraft／GalaxySpace 移植到 1.20.1 Forge，但本資料夾內沒有任何原版原始碼，也沒有標有 `原始行號 |` 的摘錄檔（已用 `Select-String` 搜尋確認，`原始行號` 只出現在 `TASK.md:9` 的說明裡）。因此「原版檔名及行號」無從引用，本題只能以 `original_inventory_rules.txt` 的編號規則（第 2-6 行）為行為依據。若日後補上原版副本，需再核對規則 1 的邊界（`>` 還是 `>=`）與規則 5 的並列排序方向是否與原版一致。
2. **規則 4 未涵蓋「移除不存在的名稱」。** 目前採 no-op（`pop(name, None)`，不會建立 key、回傳 0），`check.py` 沒有測這個情況。若原版對未知名稱有其他行為（例如回傳 0 但留下空堆疊），需依原版調整。
3. **規則未定義非正數輸入。** `count <= 0` 的 `add`、負數 `count` 的 `remove`、`n` 大於堆疊數或小於 0 的 `most_common`，規則都沒寫。為避免自行加碼或放寬行為，我只保留 Python 既有語意（負 `count` 會讓 `min` 回傳負值；切片超出範圍不報錯），沒有額外防呆。
4. **規則 5 的並列排序是否穩定。** 使用 `(-count, name)` 組合鍵後，並列情況完全由 name 決定，不依賴 `sorted` 的穩定性；但若原版在同名不同堆疊（理論上不會發生，dict key 唯一）有其他排序依據，需再確認。