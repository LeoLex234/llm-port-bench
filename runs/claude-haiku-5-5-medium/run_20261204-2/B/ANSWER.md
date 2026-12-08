# ANSWER

## 做法

以 `en_us.json`（40 個鍵）為鍵集合基準，逐一比對 `zh_tw.json`（修改前 36 個鍵）。
每個值以 `original_zh_tw.lang` 的同名 `key=value` 為準（行號為該檔的行號）。
修改前 `zh_tw.json` 的所有鍵都存在於 `en_us.json`，沒有多餘的鍵。

## 新增的鍵（4 個，原本缺少）

| 鍵 | 值 | 依據 |
|---|---|---|
| `gui.cargorocket.status.waiting.1` | 點火裝置 | `original_zh_tw.lang` 第 81 行 |
| `gui.message.bubble_exp.name` | 氣泡擴大 | `original_zh_tw.lang` 第 110 行 |
| `gui.message.invalid_address.name` | 無效的唯一坐標 | `original_zh_tw.lang` 第 122 行 |
| `gui.message.no_valid_blocks.name` | 氣泡內無有效方塊 | `original_zh_tw.lang` 第 132 行 |

## 修復的值（2 個，原本為 `????`）

| 鍵 | 修復後的值 | 依據 |
|---|---|---|
| `gui.launch_controller.desc.0` | 這是發射控制器的$唯一頻率 | `original_zh_tw.lang` 第 91 行 |
| `gui.message.fully_fueled.name` | 燃料已裝滿 | `original_zh_tw.lang` 第 118 行 |

## 修改內容

- 只修改了 `zh_tw.json`：補上 4 個缺少的鍵，修復 2 個 `????` 值。
- 其餘 34 個既有值與 `original_zh_tw.lang` 逐一比對為一致，未改動。
- 鍵的順序沿用原檔的順序，新增的鍵放在字母順序對應的位置。
- 保留了值中的 `$` 換行標記，與原檔相同。
- 輸出為 UTF-8 的合法 JSON。

## 驗證（僅以閱讀比對）

依指示，未執行任何指令或測試。驗證方式是人工讀檔比對：鍵集合與 `en_us.json` 的 40 個鍵一致，所有值與原檔一致。

## 不確定之處

- 無。所有修復與新增的值都能在 `original_zh_tw.lang` 中找到完全相同的文字。
- `en_us.json` 中的鍵 `gui.message.no_water.name` 等也都能在 `original_zh_tw.lang` 中找到，已逐一確認。
