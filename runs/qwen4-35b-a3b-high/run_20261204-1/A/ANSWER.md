# ANSWER

## 依據
規則出處為 `original_inventory_rules.txt`（摘錄無 `原始行號 |` 左欄，故直接引用其行號）：

- 規則第 2 行：「Accept an addition if the new total equals capacity; reject additions that exceed it.」
- 規則第 3 行：「Adding to a populated stack increases its current count by the amount added.」
- 規則第 4 行：「Removing returns the smaller of the requested count and the count on hand.」
- 規則第 5 行：「Remove the stack's key when its remaining count is zero.」
- 規則第 6 行：「List stacks by count descending and break ties by name ascending.」

排序鍵慣例（(name, count) 配對、以 `row[0]` 當 name 鍵）參考 `example_inventory.py` 第 5 行。

## 修改內容

### 1. `add`：容量比較條件錯誤
原寫 `if self.total() + count >= self.capacity: return False`，這會把「剛好等於容量」的合法新增也拒絕（check.py 第 9 行要求填到恰好 10 成功，第 10 行要求超過容量失敗）。
依規則第 2 行，等於容量應接受、超過才拒絕，改為 `> self.capacity` 時回傳 False。

### 2. `add`：未累加既有堆疊數量
原寫 `self.items[name] = count`，直接覆蓋舊數量。
依規則第 3 行，加入已存在的堆疊應在其現有數量上累加，改為 `self.items[name] = self.items.get(name, 0) + count`。
（check.py 第 7–8 行：iron 4 再 3 應得 7。）

### 3. `remove`：剩餘為零時未刪除鍵
原寫 `self.items[name] = have - taken`，剩餘 0 時仍保留鍵。
依規則第 5 行，剩餘為零必須刪除該鍵，改為 `left == 0` 時 `del self.items[name]`，否則更新數量。
（check.py 第 12 行：tin 移除後 `"tin" not in inv.items`。）
規則第 4 行的行為（回傳 min(have, count)）原寫法已正確，保留。

### 4. `most_common`：排序順序錯誤
原寫 `key=lambda kv: kv[1]` 只按數量由小到大排序，取前 n 個會是數量最少的。
依規則第 6 行，應按數量由大到小、同數量依名稱由小到大，改为 `key=lambda kv: (-kv[1], kv[0])`。
（check.py 第 14 行驗證排序；第 16 行驗證同數量時以名稱 a 在前。）

## 驗證（以 check.py 逐步推演）
- add("iron",4)→True；add("iron",3)→total 4+3=7 ≤10，iron=7 ✓（第 6–8 行）
- add("tin",3)→7+3=10 = capacity，接受，tin=3 ✓（第 9 行）
- add("tin",1)→10+1=11 > 10，拒絕 ✓（第 10 行）
- remove("tin",5)→min(3,5)=3，剩餘 0 刪鍵 ✓（第 11–12 行）
- add("copper",2)、add("gold",1) ✓（第 13 行）
- most_common(2)：排序後 [("iron",7),("copper",2),("gold",1)]，取前二 ✓（第 14 行）
- inv2：[("a",2),("b",2)] 平手依名稱 a 在前 ✓（第 16 行）

## 不確定之處
- `add` 對「總數超過容量時是否應部分放入」原契約未提及；規則第 2 行僅說 reject，故維持全部不放（全有全無）。
- `remove` 對不存在的名稱回傳 0 且不留鍵，原寫法已滿足規則第 4、5 行，未更動。