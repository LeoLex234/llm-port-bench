# 修正清單與原版依據

- `inventory.py` 的 `add()` 原先會拒絕剛好填滿容量的新增，也會覆蓋同名堆疊。現在只在新增後總量超過容量時拒絕，並把新增數量加到現有數量上。依據為 `original_inventory_rules.txt` 第 1、2 條（第 2、3 行）。
- `inventory.py` 的 `remove()` 保留以請求量與庫存量的較小值作為實際移除量，並在剩餘量為零時刪除堆疊鍵。移除不存在的品項會回傳 0，庫存維持原狀。依據為 `original_inventory_rules.txt` 第 3、4 條（第 4、5 行）。
- `inventory.py` 的 `most_common()` 原先以數量遞增排序，且缺少同量時的名稱排序。現在以 `(-count, name)` 為排序鍵，取排序後的前 `n` 個 `(name, count)` 配對。依據為 `original_inventory_rules.txt` 第 5 條（第 6 行），寫法參照 `example_inventory.py` 第 4、5 行。
- 新增 `ANSWER.md` 記錄修正、依據與檢查結果。

## 靜態檢查

逐條核對 `check.py` 的斷言。兩次新增後鐵為 7，加入 3 個錫後總量為 10，再加 1 個會被拒絕。請求移除 5 個錫會回傳 3 並刪除錫的鍵。接著加入 2 個銅和 1 個金後，前兩名依序為鐵 7、銅 2。同量案例中，即使先加入 `b`，排序後仍是 `a`、`b`。

## 尚未驗證

依題目限制，未執行 `python check.py`、Gradle 或編譯。依靜態推演，所有斷言應通過，預期輸出為 `ALL PASS`。
