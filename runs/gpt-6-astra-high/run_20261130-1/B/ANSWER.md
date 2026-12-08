# 修改結果

修改 `zh_tw.json`，新增本說明 `ANSWER.md`。以 `en_us.json` 的 40 個鍵為準，補回 4 個缺漏鍵並修復 2 個 `????` 值；所有譯文直接沿用 `original_zh_tw.lang`，保留原文用字及 `$` 字元。

## 新增的鍵

| 鍵 | 原版文字 | 依據 |
| --- | --- | --- |
| `gui.cargorocket.status.waiting.1` | 點火裝置 | `original_zh_tw.lang:81` |
| `gui.message.bubble_exp.name` | 氣泡擴大 | `original_zh_tw.lang:110` |
| `gui.message.invalid_address.name` | 無效的唯一坐標 | `original_zh_tw.lang:122` |
| `gui.message.no_valid_blocks.name` | 氣泡內無有效方塊 | `original_zh_tw.lang:132` |

## 修復的鍵

| 鍵 | 修復後文字（原值均為 `????`） | 依據 |
| --- | --- | --- |
| `gui.launch_controller.desc.0` | 這是發射控制器的$唯一頻率 | `original_zh_tw.lang:91` |
| `gui.message.fully_fueled.name` | 燃料已裝滿 | `original_zh_tw.lang:118` |

## 檢查與限制

已人工逐項比對 `en_us.json` 的鍵與原版對應文字：原有 34 個完整值均與原版一致，保留不變；修改後共 40 個鍵，與英文檔相同，無額外鍵。人工檢視修改內容的 JSON 引號、逗號及括號，檔案保持 UTF-8。

依要求未執行 Gradle、編譯、測試或自動化驗證，亦未啟動遊戲。沒有尚待補齊的翻譯；JSON 解析及遊戲內顯示未經執行驗證。
