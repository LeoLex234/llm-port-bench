# ANSWER

已修改 `inventory.py`（未修改 `check.py`）。未執行任何指令或測試，以下結論皆由逐行推演 `check.py` 得出。

## 原因與依據

依據 `original_inventory_rules.txt`（原版行為參考）的編號規則：

| 規則 | 原文摘要 | 原本的錯誤 |
|---|---|---|
| 第 2 行（規則 2） | 總數等於容量應接受，超過才拒絕 | `add` 使用 `>=`，會錯誤拒絕剛好等於容量的新增 |
| 第 3 行（規則 3） | 對已有的堆疊，數量增加所加的量 | `add` 使用 `self.items[name] = count`，覆寫而非累加 |
| 第 4 行（規則 4） | 移除時回傳請求量與持有量的較小值 | 原本即正確，未修改 |
| 第 5 行（規則 5） | 剩餘數量為零時刪除該 key | `remove` 把值設為 `0` 而沒有刪除 key |
| 第 6 行（規則 6） | 依數量遞減排序，同數量依名稱遞增 | `most_common` 只依數量遞增排序，方向與次要鍵都錯 |

`example_inventory.py` 顯示本移植使用 `(name, count)` 的 pair 與 `sorted(..., key=...)` 的寫法，因此排序鍵採用 `(-count, name)`。

## 修改內容

1. `add`：`if self.total() + count >= self.capacity` 改為 `> self.capacity`（規則 2）。
2. `add`：`self.items[name] = count` 改為 `self.items[name] = self.items.get(name, 0) + count`（規則 3）。
3. `remove`：當剩餘數量為 0 時以 `self.items.pop(name, None)` 刪除 key，否則才寫回數量（規則 5）。
4. `most_common`：排序鍵由 `kv[1]` 改為 `(-kv[1], kv[0])`，即數量遞減、名稱遞增（規則 6）。

## 逐項推演 check.py

- `add iron 4`、`add iron 3`：total 4 → 7，`iron == 7` ✓
- `add tin 3`：total 7+3=10，`10 > 10` 為假，接受 ✓
- `add tin 1`：total 10+1=11 > 10，拒絕 ✓
- `remove tin 5`：持有 3，回傳 3；剩 0 故刪除 key ✓
- `copper 2`、`gold 1`：total 10，皆接受（gold 未被斷言）
- `most_common(2)`：排序為 iron 7、copper 2、gold 1，取前二 `[("iron",7),("copper",2)]` ✓
- `Inventory(5)`，`b 2`、`a 2`：同數量依名稱遞增得 `[("a",2),("b",2)]` ✓

## 不確定之處

- `add` 的 `count` 若為 0 或負數，本次未作額外處理；check.py 未測試此情況，原始規則也未規定。
- `remove` 的 `count` 若為負數，行為未定義；同樣未在規則或 check.py 中說明。
- 規則檔只有摘要，沒有原版程式碼行號，因此本答案引用的是規則檔的行號，而非原版 Java 原始碼行號。
