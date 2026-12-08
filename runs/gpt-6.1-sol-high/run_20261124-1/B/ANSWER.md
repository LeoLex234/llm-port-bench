# 修改結果

修改檔案：`zh_tw.json`、`ANSWER.md`（本報告）。

依據 `TASK.md`，以 `en_us.json` 的 40 個鍵為完整集合，並逐字採用 `original_zh_tw.lang` 中同名鍵的值；保留原有用詞及 `$` 字元，不另行翻譯。

## 新增的鍵（4 個）

| 鍵 | 原版值 | 依據 |
| --- | --- | --- |
| `gui.cargorocket.status.waiting.1` | 點火裝置 | `original_zh_tw.lang:81` |
| `gui.message.bubble_exp.name` | 氣泡擴大 | `original_zh_tw.lang:110` |
| `gui.message.invalid_address.name` | 無效的唯一坐標 | `original_zh_tw.lang:122` |
| `gui.message.no_valid_blocks.name` | 氣泡內無有效方塊 | `original_zh_tw.lang:132` |

## 修復的鍵（2 個）

以下原值皆為 `????`，已還原成原版文字。

| 鍵 | 修復後的值 | 依據 |
| --- | --- | --- |
| `gui.launch_controller.desc.0` | 這是發射控制器的$唯一頻率 | `original_zh_tw.lang:91` |
| `gui.message.fully_fueled.name` | 燃料已裝滿 | `original_zh_tw.lang:118` |

## 檢查與限制

已人工比對鍵集合與原版文字：修改後應有 40 個鍵，與 `en_us.json` 相同；其餘 34 個既有值與原版一致，無須修改。已人工檢視 JSON 的引號、逗號及括號，修改以 UTF-8 寫入。

依要求未執行 Gradle、編譯、測試或程式化驗證。尚未以 JSON 解析器或遊戲執行驗證；文字對照未發現其他不確定之處。
