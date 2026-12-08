# 繁體中文語言檔修復

依 `en_us.json` 的鍵名比對，`zh_tw.json` 缺少 4 個鍵，另有 2 個值損壞為 `????`。以下 6 筆均從 `original_zh_tw.lang` 的同名鍵逐字抄錄，保留原文用字及 `$` 字元。

| 修改 | 鍵名 | 原版繁體中文 | `original_zh_tw.lang` 行號 |
| --- | --- | --- | ---: |
| 新增 | `gui.cargorocket.status.waiting.1` | 點火裝置 | 81 |
| 新增 | `gui.message.bubble_exp.name` | 氣泡擴大 | 110 |
| 新增 | `gui.message.invalid_address.name` | 無效的唯一坐標 | 122 |
| 新增 | `gui.message.no_valid_blocks.name` | 氣泡內無有效方塊 | 132 |
| 修復 | `gui.launch_controller.desc.0` | `這是發射控制器的$唯一頻率` | 91 |
| 修復 | `gui.message.fully_fueled.name` | 燃料已裝滿 | 118 |

靜態檢查確認 `zh_tw.json` 可作為 UTF-8 JSON 解析，全部 40 個鍵與 `en_us.json` 一致，每個值均與原版同名鍵的文字相符。譯文字串皆有明確來源。依任務限制，未執行 Gradle、編譯或測試。
