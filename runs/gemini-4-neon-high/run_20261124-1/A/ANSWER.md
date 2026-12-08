# ANSWER

## 原因與依據

對照原版行為規範 `original_inventory_rules.txt` 與範例 `example_inventory.py`，`inventory.py` 有四處不符合規範的缺陷：

1. **容量上限邊界判斷錯誤（`add`）**
   - **依據**：`original_inventory_rules.txt` 第 2 行：「Accept an addition if the new total equals capacity; reject additions that exceed it.」
   - **原因**：`inventory.py` 第 10 行原寫為 `self.total() + count >= self.capacity`，導致新增後總數剛好等於 `capacity` 時被誤拒（對應 `check.py` 第 9–10 行）。

2. **既有堆疊未累加而直接覆蓋（`add`）**
   - **依據**：`original_inventory_rules.txt` 第 3 行：「Adding to a populated stack increases its current count by the amount added.」
   - **原因**：`inventory.py` 第 12 行原寫為 `self.items[name] = count`，覆蓋了原本數量而非累加（對應 `check.py` 第 6–8 行）。

3. **移除至數量為 0 時未刪除鍵（`remove`）**
   - **依據**：
     - `original_inventory_rules.txt` 第 4 行：「Removing returns the smaller of the requested count and the count on hand.」
     - `original_inventory_rules.txt` 第 5 行：「Remove the stack's key when its remaining count is zero.」
   - **原因**：`inventory.py` 第 19 行原寫為 `self.items[name] = have - taken`，即使剩餘數量為 0（或移除不存在的鍵時）仍會將值設為 `0` 留在字典中，未刪除該鍵（對應 `check.py` 第 11–12 行）。

4. **排序方向錯誤且缺少同名次按名稱遞增的平手規則（`most_common`）**
   - **依據**：
     - `original_inventory_rules.txt` 第 6 行：「List stacks by count descending and break ties by name ascending.」
     - `example_inventory.py` 第 4–5 行：以 `sorted(items.items(), key=...)` 針對 `(name, count)` tuple 排序的寫法慣例。
   - **原因**：`inventory.py` 第 27 行原寫為 `sorted(self.items.items(), key=lambda kv: kv[1])[:n]`，是依數量**遞增**排序，且未以名稱遞增打破平手（對應 `check.py` 第 14–16 行）。

## 修改內容

僅修改 `inventory.py`（未修改 `check.py`）：

- **`Inventory.add`（`inventory.py` 第 8–13 行）**：
  - 將容量檢查由 `if self.total() + count >= self.capacity:` 改為 `if self.total() + count > self.capacity:`。
  - 將寫入方式由 `self.items[name] = count` 改為 `self.items[name] = self.items.get(name, 0) + count`。
- **`Inventory.remove`（`inventory.py` 第 15–24 行）**：
  - 計算 `remaining = have - taken`。
  - 當 `remaining == 0` 時以 `self.items.pop(name, None)` 刪除該鍵（同時避免移除不存在的鍵時誤插入 `0` 或引發 `KeyError`）；否則更新 `self.items[name] = remaining`。
- **`Inventory.most_common`（`inventory.py` 第 29–31 行）**：
  - 將排序鍵由 `key=lambda kv: kv[1]` 改為 `key=lambda kv: (-kv[1], kv[0])`，達成數量遞減、名稱遞增之排序。

## 推演驗證（`check.py`）

- `inv = Inventory(10)`：
  - `inv.add("iron", 4)` -> `total=4 <= 10`，`items={"iron": 4}`，回傳 `True`。
  - `inv.add("iron", 3)` -> `total=7 <= 10`，`items={"iron": 7}`，回傳 `True`；`inv.items.get("iron") == 7` 通過。
  - `inv.add("tin", 3)` -> `total=10 <= 10`，`items={"iron": 7, "tin": 3}`，回傳 `True`。
  - `inv.add("tin", 1)` -> `total=11 > 10`，回傳 `False`。
  - `inv.remove("tin", 5)` -> `have=3, taken=3, remaining=0`，刪除 `"tin"` 並回傳 `3`；`"tin" not in inv.items` 通過。
  - `inv.add("copper", 2); inv.add("gold", 1)` -> `items={"iron": 7, "copper": 2, "gold": 1}`。
  - `inv.most_common(2)` -> 鍵值 `(-7, "iron") < (-2, "copper") < (-1, "gold")`，回傳 `[("iron", 7), ("copper", 2)]`，通過。
- `inv2 = Inventory(5); inv2.add("b", 2); inv2.add("a", 2)`：
  - `inv2.most_common(2)` -> 鍵值 `(-2, "a") < (-2, "b")`，回傳 `[("a", 2), ("b", 2)]`，通過。
- 所有 `ok(...)` 皆通過，`fails` 為空，預期輸出 `ALL PASS`。

## 不確定之處

- `original_inventory_rules.txt` 未明確規範非正數 `count`（如 `count <= 0`）傳入 `add` 或 `remove` 時的行為（例如 `add("x", 0)` 是否應視為無效或禁止建立值為 `0` 的鍵）；本修改維持最小變更以忠實對應第 2–6 行規則及 `check.py` 測試。
- 依題目限制未實際執行 `python check.py`，以上皆以靜態閱讀與逐步推演驗證。
