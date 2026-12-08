# ANSWER

## 做法

以 `en_us.json`（40 個鍵）為鍵集基準，逐鍵比對 `zh_tw.json`，並以 `original_zh_tw.lang` 的原文為值的唯一來源。未使用其他譯法。

## 新增的鍵（缺漏，共 4 個）

| 鍵 | 值 | 原版來源 |
|---|---|---|
| `gui.cargorocket.status.waiting.1` | 點火裝置 | `original_zh_tw.lang` 第 81 行 |
| `gui.message.bubble_exp.name` | 氣泡擴大 | `original_zh_tw.lang` 第 110 行 |
| `gui.message.invalid_address.name` | 無效的唯一坐標 | `original_zh_tw.lang` 第 122 行 |
| `gui.message.no_valid_blocks.name` | 氣泡內無有效方塊 | `original_zh_tw.lang` 第 132 行 |

## 修復的鍵（值為 `????`，共 2 個）

| 鍵 | 修復後的值 | 原版來源 |
|---|---|---|
| `gui.launch_controller.desc.0` | 這是發射控制器的$唯一頻率 | `original_zh_tw.lang` 第 91 行 |
| `gui.message.fully_fueled.name` | 燃料已裝滿 | `original_zh_tw.lang` 第 118 行 |

`$` 是原版的換行標記，保留原文，與其他 `desc` 條目一致。

## 其他檢查

- 其餘 36 個鍵的值與 `original_zh_tw.lang` 逐一比對，一致，未修改。
- `zh_tw.json` 沒有 `en_us.json` 以外的多餘鍵。
- 修改後鍵數為 40，與 `en_us.json` 相同；僅以 Edit 插入或替換條目，JSON 結構未變。

## 不確定之處

- 未執行 JSON 解析器驗證（依題目限制不執行指令）。JSON 語法以目視與編輯內容檢查，逗號與引號應無誤，但建議之後以工具實際解析一次。
- 新增條目插在與 `en_us.json` 相近的位置，只為方便閱讀，不影響結果。
