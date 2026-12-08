# 繁體中文語系修復

以 `en_us.json` 的 40 個鍵為準，從 `original_zh_tw.lang` 取用同名鍵在第一個 `=` 後的原文。補上 4 個缺漏鍵，將 2 個損壞的 `????` 值還原。其餘 34 個值與原版一致。

## 新增的鍵

| 鍵 | 原文 | `original_zh_tw.lang` 行號 |
| --- | --- | ---: |
| `gui.cargorocket.status.waiting.1` | 點火裝置 | 81 |
| `gui.message.bubble_exp.name` | 氣泡擴大 | 110 |
| `gui.message.invalid_address.name` | 無效的唯一坐標 | 122 |
| `gui.message.no_valid_blocks.name` | 氣泡內無有效方塊 | 132 |

## 修復的鍵

| 鍵 | 原文 | `original_zh_tw.lang` 行號 |
| --- | --- | ---: |
| `gui.launch_controller.desc.0` | 這是發射控制器的$唯一頻率 | 91 |
| `gui.message.fully_fueled.name` | 燃料已裝滿 | 118 |

## 修改檔案與檢查

- `zh_tw.json` 補齊缺漏鍵並還原損壞的譯文，以 UTF-8 儲存。
- `ANSWER.md` 記錄改動、原文及來源行號。
- 靜態檔案檢查確認 UTF-8 與 JSON 格式有效、鍵集合與 `en_us.json` 相同，且 40 個值逐字符合原版。
- 依要求未執行 Gradle、編譯、測試或啟動遊戲。語系檔比對沒有未解項目。
