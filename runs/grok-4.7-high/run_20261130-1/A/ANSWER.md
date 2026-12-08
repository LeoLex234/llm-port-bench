# ANSWER

## 原因與依據

對照 `original_inventory_rules.txt` 與 `check.py`。字典鍵是堆疊名稱，值是手上數量；排名列是 Python `(name, count)`。`example_inventory.py` 第 5 行以 `sorted(..., key=lambda row: row[0])` 表示排序鍵寫法。

### 規則 1（`original_inventory_rules.txt` 第 2 行）

Accept an addition if the new total equals capacity; reject additions that exceed it.

原 `add` 在 `self.total() + count >= self.capacity` 時直接拒絕，因此新總量剛好等於容量也會失敗。`check.py` 第 6–8 行加入 iron 共 7 個之後，第 9 行 `inv.add("tin", 3)` 必須成功，使總量等於容量 10。第 10 行才要求超出容量的 `add("tin", 1)` 失敗。

### 規則 2（`original_inventory_rules.txt` 第 3 行）

Adding to a populated stack increases its current count by the amount added.

原 `add` 執行 `self.items[name] = count`，第二次加入同一名稱會覆寫數量。`check.py` 第 6–8 行先 `add("iron", 4)` 再 `add("iron", 3)`，`items["iron"]` 必須是 7。

### 規則 3（`original_inventory_rules.txt` 第 4 行）

Removing returns the smaller of the requested count and the count on hand.

`remove` 原本已用 `min(have, count)` 當作回傳值。`check.py` 第 11 行在 tin 只有 3 個時 `remove("tin", 5)` 必須回傳 3。這一段計算保留。

### 規則 4（`original_inventory_rules.txt` 第 5 行）

Remove the stack's key when its remaining count is zero.

原 `remove` 把剩餘量寫回 `self.items[name]`。剩餘為 0 時鍵仍在。`check.py` 第 12 行要求上述移除之後 `"tin" not in inv.items`。

### 規則 5（`original_inventory_rules.txt` 第 6 行）

List stacks by count descending and break ties by name ascending.

原 `most_common` 只用 `key=lambda kv: kv[1]`，數量由小到大，而且沒有用名稱打破平手。

`check.py` 第 13–14 行在 iron 7、copper 2、gold 1 時，`most_common(2)` 必須是 `[("iron", 7), ("copper", 2)]`。第 15–16 行 a 與 b 數量都是 2 時，必須是 `[("a", 2), ("b", 2)]`。

## 修改內容

只改 `inventory.py`，沒有改 `check.py`。

1. `add`：容量判斷改為 `self.total() + count > self.capacity` 才拒絕。成功時寫入 `self.items[name] = self.items.get(name, 0) + count`。
2. `remove`：仍回傳 `min(have, count)`。剩餘為 0 時 `self.items.pop(name, None)`，否則把剩餘量寫回該鍵。
3. `most_common`：改為 `sorted(self.items.items(), key=lambda kv: (-kv[1], kv[0]))[:n]`。第一鍵是數量由大到小，第二鍵是名稱由小到大。

依 `check.py` 的呼叫順序，修正後的狀態是：

- 容量 10：iron 4 再加 3 成為 7；tin 3 使總量剛好 10；再加 tin 1 被拒絕。
- 移除 tin 5 實際移除 3，tin 鍵刪除。接著 copper 2、gold 1。前兩名是 iron 7、copper 2。
- 另一個容量 5 的庫存中 b 與 a 都是 2，排序為 a 再 b。

預期 `python check.py` 印出 `ALL PASS`。本題禁止執行指令，所以沒有實際跑 `check.py`。

## 不確定之處

- 規則沒有規定 `count` 為 0 或負數。實作沒有另外拒絕這兩種輸入，只沿用總量比較與 `min`。`check.py` 沒有覆蓋這兩種呼叫。
- 規則 2 只寫已有堆疊要累加。新名稱用「目前數量 0 再加上本次數量」，和新鍵直接指派本次數量的結果相同。
- 移除一個本來不存在的名稱時，剩餘為 0，會 `pop` 且不建立零數量鍵。`check.py` 沒有這條斷言；這樣才不會留下規則 4 要刪掉的零數量鍵。
- 同數量的排序用 `(-count, name)` 單一排序鍵。先依名稱升序、再依數量做穩定降序，在整數數量下結果相同。`example_inventory.py` 只示範單一 `key`。
