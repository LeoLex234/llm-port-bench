# 修正說明

修改檔案：`inventory.py`、新增本說明 `ANSWER.md`。未修改 `check.py`。

## 原因、依據與修改

`original_inventory_rules.txt` 首行為標題，其後五行依序為規則 1–5；以下同時引用規則編號與實際檔案行號。

- 規則 1（`original_inventory_rules.txt:2`）：總數等於容量時應接受，超過才拒絕。`add` 的判斷由 `>=` 改為 `>`，拒絕時仍不修改庫存。
- 規則 2（`original_inventory_rules.txt:3`）：同名物品應累加。`add` 改為以既有數量（不存在時為零）加上本次數量，避免覆寫。
- 規則 3（`original_inventory_rules.txt:4`）：移除數量為要求量與現有量的較小值。保留 `min(have, count)` 與回傳值。
- 規則 4（`original_inventory_rules.txt:5`）：剩餘數量為零時刪除鍵。`remove` 改為在剩餘量為零時使用 `pop(name, None)`，其他情況才寫回剩餘數量；不存在的物品也不會留下零值鍵。
- 規則 5（`original_inventory_rules.txt:6`）：數量遞減，同數量按名稱遞增。`most_common` 改用 `(-kv[1], kv[0])` 排序鍵，保留前 `n` 筆切片。`example_inventory.py:5` 的範例確認名稱為配對的索引 0，並示範 Python 排序鍵用法。

## 檢查與靜態推演

僅閱讀與比對題目、原始契約、範例、實作及 `check.py`，未執行測試、Gradle、編譯或遊戲。

依 `check.py:6–18` 逐項推演：

1. 加入 iron 4 再加入 3，兩次成功，iron 累積為 7。
2. 加入 tin 3，總量恰好為 10，成功；再加入 tin 1 則失敗，庫存不變。
3. 要求移除 tin 5，實際移除並回傳 3，刪除 tin 鍵。
4. 加入 copper 2、gold 1 後，前兩名為 `[("iron", 7), ("copper", 2)]`。
5. 另一個庫存依序加入 b 2、a 2，同數量排序結果為 `[("a", 2), ("b", 2)]`。

上述推演符合所有斷言，預期執行 `python check.py` 時輸出 `ALL PASS`；此為靜態結論，並非實際測試結果。

## 尚未執行與不確定之處

依指示未執行 `python check.py` 或任何編譯、測試，因此尚無執行結果。原始契約與測試未定義負數數量、非整數輸入及負數 `n` 的行為，本次未額外新增驗證或規則。
