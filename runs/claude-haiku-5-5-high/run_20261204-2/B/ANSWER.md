# ANSWER

## 結果

`zh_tw.json` 已改寫為與 `en_us.json` 完全相同的 40 個鍵（順序一致），每個值都取自 `original_zh_tw.lang` 的原文，JSON 為 UTF-8。

## 原因與依據

- 鍵集合以 `en_us.json` 為準。`zh_tw.json` 原本的 36 個鍵全部都在 `en_us.json` 內，因此沒有需要刪除的多餘鍵。
- 值的依據是 `original_zh_tw.lang` 的行號（即檔案中的實際行號）。原本未損壞的 36 個值，我逐一和 lang 檔比對，文字完全一致，未做改動。

## 修改內容

### 新增的鍵（zh_tw.json 原本缺少，4 個）

| 鍵 | 值 | lang 行號 |
|---|---|---|
| `gui.cargorocket.status.waiting.1` | 點火裝置 | 81 |
| `gui.message.bubble_exp.name` | 氣泡擴大 | 110 |
| `gui.message.invalid_address.name` | 無效的唯一坐標 | 122 |
| `gui.message.no_valid_blocks.name` | 氣泡內無有效方塊 | 132 |

### 修復的鍵（原值為 `????`，2 個）

| 鍵 | 修復後的值 | lang 行號 |
|---|---|---|
| `gui.launch_controller.desc.0` | 這是發射控制器的$唯一頻率 | 91 |
| `gui.message.fully_fueled.name` | 燃料已裝滿 | 118 |

### 刪除的鍵

無。

## 不確定之處

- 我沒有執行任何 JSON 解析或測試（依題目限制，只能讀寫檔案）。JSON 格式是逐行檢查後撰寫的，未經機器驗證。
- `$` 是原文中的換行標記，我保留原樣，沒有改寫。
- 題目要求 `en_us.json` 是鍵集合來源，因此 `original_zh_tw.lang` 中其他未出現在 `en_us.json` 的鍵未加入。
- `en_us.json` 本身未修改。
