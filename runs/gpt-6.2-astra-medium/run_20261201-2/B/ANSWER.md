# 繁體中文語言檔修復紀錄

原有的 `zh_tw.json` 缺少 4 個鍵，另有 2 個鍵的譯文損毀為問號。依 `en_us.json` 的鍵集合補齊，並逐字採用 `original_zh_tw.lang` 中同名鍵的譯文。

| 修改 | 鍵 | 原版譯文 | 原版行號（original_zh_tw.lang） |
| --- | --- | --- | ---: |
| 新增 | `gui.cargorocket.status.waiting.1` | `點火裝置` | 81 |
| 新增 | `gui.message.bubble_exp.name` | `氣泡擴大` | 110 |
| 新增 | `gui.message.invalid_address.name` | `無效的唯一坐標` | 122 |
| 新增 | `gui.message.no_valid_blocks.name` | `氣泡內無有效方塊` | 132 |
| 修復 | `gui.launch_controller.desc.0` | `這是發射控制器的$唯一頻率` | 91 |
| 修復 | `gui.message.fully_fueled.name` | `燃料已裝滿` | 118 |

修改檔案為 `zh_tw.json` 與本紀錄 `ANSWER.md`。已用 UTF-8 讀回並解析 JSON，確認 40 個鍵與英文檔完全一致，全部譯文均符合原版。依要求未執行 Gradle、編譯、測試或啟動遊戲。無待確認的譯文。
