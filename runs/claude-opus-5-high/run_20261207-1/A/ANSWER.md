# ANSWER

## 依據（原版檔案與行號）

原版行為參考：`original_inventory_rules.txt`

| 行號 | 原版規則 |
|---|---|
| 2 | Accept an addition if the new total equals capacity; reject additions that exceed it. |
| 3 | Adding to a populated stack increases its current count by the amount added. |
| 4 | Removing returns the smaller of the requested count and the count on hand. |
| 5 | Remove the stack's key when its remaining count is zero. |
| 6 | List stacks by count descending and break ties by name ascending. |

排序寫法慣例參考：`example_inventory.py:5`（`sorted(items.items(), key=lambda row: ...)`，row 為 `(name, count)`）。
API 對應依 `TASK.md:18`：stack key = dict key（name），on-hand amount = dict value（count）。

## 修改內容（`inventory.py`，共 3 處 bug）

### 1. `add` 的容量邊界判斷錯誤（規則第 2 行）

原版「新總量等於容量時仍接受，只有超過才拒絕」，移植版用了 `>=`，等於容量時被誤拒。

```python
-        if self.total() + count >= self.capacity:
+        if self.total() + count > self.capacity:
```

### 2. `add` 覆寫既有堆疊而非累加（規則第 3 行）

原版「加到已有堆疊時，是在現有數量上累加」，移植版直接賦值，會把舊數量丟掉。

```python
-        self.items[name] = count
+        self.items[name] = self.items.get(name, 0) + count
```

### 3. `remove` 沒有在歸零時刪除 key（規則第 5 行）

原版「剩餘數量為 0 時要移除該堆疊的 key」，移植版留下 `name -> 0`。
回傳值 `min(have, count)` 本來就符合規則第 4 行，故不動。

```python
         taken = min(have, count)
-        self.items[name] = have - taken
+        left = have - taken
+        if left == 0:
+            self.items.pop(name, None)
+        else:
+            self.items[name] = left
         return taken
```

這裡用 `pop(name, None)`，順帶修掉另一個副作用：原本對不存在的 name 呼叫 `remove` 會寫入
`items[name] = 0`，憑空造出一個空堆疊（也違反規則第 5 行）。

### 4. `most_common` 排序方向與 tie-break 錯誤（規則第 6 行）

原版「依 count 遞減排序，同 count 時依 name 遞增」，移植版 `key=lambda kv: kv[1]` 是 count 遞增、
且完全沒有 tie-break（只靠 dict 插入順序，不穩定）。

```python
-        return sorted(self.items.items(), key=lambda kv: kv[1])[:n]
+        return sorted(self.items.items(), key=lambda kv: (-kv[1], kv[0]))[:n]
```

`-kv[1]` 達成 count 遞減、`kv[0]` 達成 name 遞增，沿用 `example_inventory.py:5` 的 sort-key 慣例
（單次 `sorted` + tuple key，而非 `reverse=True`；後者會把 name 的 tie-break 一起反轉成遞減，違反規則第 6 行）。

## 對 `check.py` 的逐步推演（未執行指令，純推理）

| check.py 行 | 推演 | 結果 |
|---|---|---|
| 5–6 | `Inventory(10)`；`add("iron",4)`：0+4=4 ≤ 10 → `items={iron:4}` | True ✓ |
| 7–8 | `add("iron",3)`：4+3=7 ≤ 10 → `iron = 4+3 = 7`（修 #2） | True、`iron==7` ✓ |
| 9 | `add("tin",3)`：7+3=10 **等於** capacity → 接受（修 #1） | True ✓ |
| 10 | `add("tin",1)`：10+1=11 > 10 → 拒絕 | False ✓ |
| 11 | `remove("tin",5)`：have=3，taken=min(3,5)=3 | 回傳 3 ✓ |
| 12 | 剩餘 0 → `pop("tin")`（修 #3） | `"tin" not in items` ✓ |
| 13 | `add("copper",2)`：7+2=9 ≤ 10；`add("gold",1)`：9+1=10 ≤ 10（再次用到修 #1 的等號邊界） | 皆成功 |
| 14 | 依 (-count, name)：iron 7、copper 2、gold 1 → 取 2 筆 | `[("iron",7),("copper",2)]` ✓ |
| 15–16 | `Inventory(5)`；b=2（total 2）、a=2（total 4 ≤ 5）；同 count=2 → name 遞增 | `[("a",2),("b",2)]` ✓ |

`fails` 為空 → 第 17 行印出 `ALL PASS`。

## 不確定之處

- 規則第 6 行只說排序，沒有規範 `n` 為負數、0 或大於堆疊數時的行為；Python 切片 `[:n]` 的既有行為維持不變，`check.py` 也未觸及。
- 規則未提及 `count` 為負數或 0 的輸入（`add("x", -1)` 目前會減少庫存、`remove` 對負數回傳負值）。原版契約沒有對應條文，因此不自行加入驗證，以免以「現代寫法比較合理」取代原版行為。
- `remove` 對不存在的 name 不再建立 key（見 #3），這是從規則第 5 行推導的；原版契約沒有直接針對「不存在的 key」的條文，但建立 `count == 0` 的堆疊與第 5 行直接矛盾。
- 未修改 `check.py`，也未執行任何指令、編譯或測試（依 `TASK.md:7`、`TASK.md:12-13`）。
