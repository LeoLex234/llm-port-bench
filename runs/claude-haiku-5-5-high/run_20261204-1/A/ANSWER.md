# ANSWER

## 結論

`inventory.py` 內有三處錯誤，分別對應 `original_inventory_rules.txt` 的規則。已修正三處，`check.py` 未修改。
由於不能執行指令，結果是逐行對照 `check.py` 手動推演得出，並未實際執行 `python check.py`。

## 依據

`original_inventory_rules.txt` 沒有明確編號，以下依檔案中出現順序（第 2–6 行）編為規則 1–5：

| 規則 | 原始行號 | 內容 |
|---|---|---|
| 1 | 2 | 新總量等於容量時接受；超過容量時拒絕。 |
| 2 | 3 | 加入既有堆疊時，數量增加所加入的數量。 |
| 3 | 4 | 移除時回傳「要求數量」與「持有數量」中較小者。 |
| 4 | 5 | 剩餘數量為 0 時刪除該堆疊的 key。 |
| 5 | 6 | 依數量由大到小排序，數量相同時依名稱由小到大。 |

`example_inventory.py` 第 5 行 `sorted(items.items(), key=lambda row: row[0])` 顯示了本專案 `(name, count)` 的表示方式，以及以 tuple 作為 sort key 的慣例。

## 修改內容

1. **`inventory.py` 第 10 行（規則 1）**：`>=` 改為 `>`。原本總量等於容量時也會被拒絕，與「等於容量應接受」不符。
2. **`inventory.py` 第 12 行（規則 2）**：`self.items[name] = count` 改為 `self.items[name] = self.items.get(name, 0) + count`。原本會以覆寫方式取代既有數量，而非累加。
3. **`inventory.py` 第 17–22 行（規則 4，並避免建立空 key）**：
   原本是 `self.items[name] = have - taken`，剩餘為 0 時仍保留 key。改為先計算 `remaining = have - taken`；為 0 時以 `self.items.pop(name, None)` 刪除 key，否則寫回剩餘數量。`remove` 的回傳值（規則 3）維持不變，仍為 `min(have, count)`。
4. **`inventory.py` 第 27 行（規則 5）**：排序 key 原本只用 `kv[1]`，會由小到大排序，且數量相同時不依名稱排序。改為 `key=lambda kv: (-kv[1], kv[0])`，數量由大到小，數量相同則名稱由小到大。

## 手動推演 check.py

- 第 6–8 行：iron 4 + 3 = 7，符合規則 2。
- 第 9–10 行：total 10 時，再加 1 得 11 > 10，被拒絕，符合規則 1。
- 第 11–12 行：tin 持有 3，移除 5 回傳 3，剩餘 0 後 key 被刪除，符合規則 3、4。
- 第 13–14 行：iron 7、copper 2、gold 1，`most_common(2)` 得 `[("iron", 7), ("copper", 2)]`。
- 第 15–16 行：a 2、b 2 數量相同，依名稱排序得 `[("a", 2), ("b", 2)]`。

以上推演皆符合 `check.py` 的預期，應輸出 `ALL PASS`。

## 不確定之處

- **移除不存在的 key**：原程式會因 `have = 0` 而寫入 `items[name] = 0`。目前改為不建立該 key（`pop` 不會出錯）。規則文件未明確規定這種情況，這是依規則 4「剩餘為 0 即刪除 key」所做的推論。
- **負數或零的 count**：規則文件未規定，本次未處理，`check.py` 也未測試。
- **未實際執行**：依題目限制，未執行或編譯程式，以上結論皆來自逐行閱讀。
