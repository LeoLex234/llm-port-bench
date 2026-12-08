# 修改與依據

僅修改 `inventory.py`，未修改 `check.py`；新增本說明檔 `ANSWER.md`。

- 容量判斷由 `>=` 改成 `>`，允許總數恰好等於容量，超過容量才拒絕。依據：`original_inventory_rules.txt` 第 2 行規則。
- 新增同名物品時累加現有數量，不再覆寫原數量。依據：`original_inventory_rules.txt` 第 3 行規則。
- 移除數量仍取需求量與持有量的較小值；剩餘為零時刪除鍵。使用 `pop(name, None)`，不存在的鍵也不會產生空堆疊或拋出例外。依據：`original_inventory_rules.txt` 第 4、5 行規則。
- 排序鍵改成 `(-count, name)`，依數量遞減、同數量依名稱遞增，最後取前 `n` 筆。依據：`original_inventory_rules.txt` 第 6 行規則；`example_inventory.py` 第 5 行確認名稱位於配對索引 0，並使用 Python 排序鍵。

# 靜態檢查

逐項推導 `check.py` 的斷言：

- iron 新增 4 後再新增 3，累加為 7。
- tin 新增 3，總數恰好為 10，成功；再新增 1，總數將為 11，因此失敗且不改動庫存。
- tin 要求移除 5，實際移除 3，並刪除 tin 鍵。
- 加入 copper 2、gold 1 後，前兩筆為 `[("iron", 7), ("copper", 2)]`。
- b、a 各有 2 時，排序為 `[("a", 2), ("b", 2)]`。

上述推導符合全部斷言，預期執行時會印出 `ALL PASS`。

# 未執行與不確定之處

依任務要求，未執行 Python、Gradle、編譯、測試或遊戲；未實際觀察 `ALL PASS` 輸出。僅閱讀指定檔案、靜態核對規則與斷言，並檢視修改後內容。負數數量、負數 `n` 等輸入未由規則或測試定義，本次未另增處理。
