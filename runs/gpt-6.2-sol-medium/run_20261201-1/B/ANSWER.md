# 繁體中文語系修正

`zh_tw.json` 原先有 4 個缺少的鍵和 2 個值為 `????` 的鍵。以 `en_us.json` 為鍵集合，依相同鍵名從 `original_zh_tw.lang` 逐字取值，包含原文中的 `$`。

| 變更 | 鍵 | `original_zh_tw.lang` 行號 | 原文 |
| --- | --- | ---: | --- |
| 新增 | `gui.cargorocket.status.waiting.1` | 81 | `點火裝置` |
| 新增 | `gui.message.bubble_exp.name` | 110 | `氣泡擴大` |
| 新增 | `gui.message.invalid_address.name` | 122 | `無效的唯一坐標` |
| 新增 | `gui.message.no_valid_blocks.name` | 132 | `氣泡內無有效方塊` |
| 修復 | `gui.launch_controller.desc.0` | 91 | `這是發射控制器的$唯一頻率` |
| 修復 | `gui.message.fully_fueled.name` | 118 | `燃料已裝滿` |

修改的檔案為 `zh_tw.json` 與本說明 `ANSWER.md`。已檢查 UTF-8 JSON 可解析、40 個鍵與 `en_us.json` 完全一致，且所有值逐字符合原始語系檔。未執行 Gradle、編譯、測試或遊戲驗證。檔案比對無待確認項目。
