# ANSWER

## 原因與依據

依據原版規格檔案 `original_inventory_rules.txt`、對照範例 `example_inventory.py` 與測試規格 `check.py`，`inventory.py` 原先存在四處問題：

1. **容量上限判斷錯誤（`Inventory.add`）**
   - **依據**：`original_inventory_rules.txt` 第 2 行（`Accept an addition if the new total equals capacity; reject additions that exceed it.`）與 `check.py` 第 9–10 行。
   - **原因**：原程式碼使用 `self.total() + count >= self.capacity`，導致新總數恰等於 `capacity` 時也被拒絕。應改為 `>`，僅在超過容量時拒絕。

2. **既有堆疊未累加數量（`Inventory.add`）**
   - **依據**：`original_inventory_rules.txt` 第 3 行（`Adding to a populated stack increases its current count by the amount added.`）與 `check.py` 第 6–8 行。
   - **原因**：原程式碼 `self.items[name] = count` 直接覆寫原有數量，未把原本的數量加上新加入的 `count`。

3. **數量歸零時未刪除字典鍵（`Inventory.remove`）**
   - **依據**：`original_inventory_rules.txt` 第 4–5 行（`Removing returns the smaller of the requested count and the count on hand.` / `Remove the stack's key when its remaining count is zero.`）與 `check.py` 第 11–12 行。
   - **原因**：原程式碼直接執行 `self.items[name] = have - taken`，當剩餘數量為 `0` 時會保留值為 `0` 的鍵（甚至原本不存在該鍵時也會寫入 `0`）。應在剩餘數量為 `0` 時移除該鍵。

4. **排序方向與平手順序錯誤（`Inventory.most_common`）**
   - **依據**：`original_inventory_rules.txt` 第 6 行（`List stacks by count descending and break ties by name ascending.`）、`example_inventory.py` 第 4–5 行（`sorted(items.items(), key=lambda row: row[0])` 的 `(name, count)` 排序鍵寫法）與 `check.py` 第 14–16 行。
   - **原因**：原程式碼 `key=lambda kv: kv[1]` 依數量遞增排序且未指定平手時依名稱遞增。應改為 `key=lambda row: (-row[1], row[0])`。

## 修改內容

修改 `inventory.py`：

- `Inventory.add`（第 10–12 行）：
  - 將 `if self.total() + count >= self.capacity:` 改為 `if self.total() + count > self.capacity:`。
  - 將 `self.items[name] = count` 改為 `self.items[name] = self.items.get(name, 0) + count`。
- `Inventory.remove`（第 19–24 行）：
  - 計算 `remaining = have - taken`，若 `remaining == 0` 則呼叫 `self.items.pop(name, None)` 移除該鍵，否則更新 `self.items[name] = remaining`。
- `Inventory.most_common`（第 31 行）：
  - 將 `sorted(self.items.items(), key=lambda kv: kv[1])[:n]` 改為 `sorted(self.items.items(), key=lambda row: (-row[1], row[0]))[:n]`。

未修改 `check.py` 或任何其他檔案。

## 不確定之處

- 因本題規定禁止執行指令與測試，尚未實際執行 `python check.py`；以上結果係依程式碼逐行推導確認。
- 原版規則（`original_inventory_rules.txt`）未規範負數或 `0` 數量傳入 `add`/`remove`、或負數 `n` 傳入 `most_common` 的邊界行為；本次修改僅針對規格及 `check.py` 所涵蓋的行為，未額外增設未定義的驗證。
