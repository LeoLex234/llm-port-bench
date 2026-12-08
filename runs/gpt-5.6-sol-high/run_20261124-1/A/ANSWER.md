# 修正說明

## 原因與依據

`inventory.py` 有四個與原始行為不符的問題：

1. `add` 使用 `>= capacity` 判定失敗，導致總數恰好等於容量時也被拒絕。依據 `original_inventory_rules.txt` 第 2 行，等於容量應接受，只有超過容量才拒絕。
2. `add` 直接以新增數量覆蓋既有值。依據 `original_inventory_rules.txt` 第 3 行，已有同名堆疊時應把新增數量累加到現有數量。
3. `remove` 在剩餘數量為零時仍保留字典鍵。依據 `original_inventory_rules.txt` 第 4 行，實際移除量為請求量與持有量的較小者；第 5 行要求剩餘量為零時刪除該鍵。
4. `most_common` 原先按數量遞增排序。依據 `original_inventory_rules.txt` 第 6 行，必須按數量遞減排序，數量相同時再按名稱遞增排序。`example_inventory.py` 第 5 行也示範了 Python 以名稱作為排序鍵的慣例。

## 修改內容

- 將容量判斷改為僅在新總數 `> capacity` 時拒絕。
- 新增物品時以目前數量加上新增數量，不再覆蓋同名堆疊。
- 移除後若剩餘數量為零，使用安全刪除方式移除字典鍵；否則寫回剩餘數量。
- 將排名鍵改為 `(-count, name)`，實現數量遞減、名稱遞增，之後取前 `n` 筆。

## 不確定之處

無。修改直接對應 `original_inventory_rules.txt` 第 2–6 行及 `check.py` 所檢查的行為；未修改 `check.py`。
