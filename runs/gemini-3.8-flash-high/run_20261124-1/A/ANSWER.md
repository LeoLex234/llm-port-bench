# 修改報告與依據

## 1. 修改原因與依據（原版檔名及行號）

依據原版規則檔案 `original_inventory_rules.txt` 以及參考範例 `example_inventory.py`，修復了 `inventory.py` 中的四處邏輯問題：

1. **容量上限判定問題（允許新總量等於容量）**
   - **依據**：`original_inventory_rules.txt` 第 2 行：
     > `2 | Accept an addition if the new total equals capacity; reject additions that exceed it.`
   - **原因**：原程式碼 `if self.total() + count >= self.capacity:` 在新總量恰好等於 `capacity` 時也會拒絕加入（回傳 `False`），違反了規則 2（應接受剛好等於容量的情況，僅拒絕超過容量的情況）。

2. **物品數量累加問題（原有堆疊數量被覆蓋）**
   - **依據**：`original_inventory_rules.txt` 第 3 行：
     > `3 | Adding to a populated stack increases its current count by the amount added.`
   - **原因**：原程式碼 `self.items[name] = count` 直接以新加入的數量覆蓋原有的數量，未累加現有物品數量。

3. **移除物品後鍵值未清理問題（數量歸零時未刪除 key）**
   - **依據**：`original_inventory_rules.txt` 第 5 行（以及第 4 行）：
     > `4 | Removing returns the smaller of the requested count and the count on hand.`  
     > `5 | Remove the stack's key when its remaining count is zero.`
   - **原因**：原程式碼 `self.items[name] = have - taken` 在物品數量減少至 0 時，仍將鍵保留於字典中且值為 0，未將該鍵自字典中移除。

4. **排序規則問題（未按數量降序與名稱升序排序）**
   - **依據**：`original_inventory_rules.txt` 第 6 行，並參照 `example_inventory.py` 第 4-5 行之排序鍵慣用法：
     > `6 | List stacks by count descending and break ties by name ascending.`  
     > `example_inventory.py:4-5 | def rows_by_name(items): return sorted(items.items(), key=lambda row: row[0])`
   - **原因**：原程式碼 `sorted(self.items.items(), key=lambda kv: kv[1])[:n]` 使用數量升序排列，且未在數量相同時以名稱升序進行平手判定（tie-breaking）。

---

## 2. 修改內容

在 `inventory.py` 中進行以下修正：

- **`add` 方法**：
  - 將條件式 `self.total() + count >= self.capacity` 改為 `self.total() + count > self.capacity`。
  - 將 `self.items[name] = count` 改為 `self.items[name] = self.items.get(name, 0) + count`。

- **`remove` 方法**：
  - 計算剩餘數量 `remaining = have - taken`。
  - 若 `remaining > 0` 則更新 `self.items[name] = remaining`；若 `remaining <= 0` 且鍵存在於字典中，則執行 `del self.items[name]` 將其移除。

- **`most_common` 方法**：
  - 將排序鍵由 `key=lambda kv: kv[1]` 改為 `key=lambda kv: (-kv[1], kv[0])`，以達成「數量降序（`-kv[1]`）、平手時依物品名稱升序（`kv[0]`）」的排序規格。

---

## 3. 不確定之處

- 無。所有修正均嚴格對應 `original_inventory_rules.txt` 第 2 至 6 行之明確規則，並完全符合 `check.py` 中的各項斷言條件。
