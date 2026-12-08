# 繁體中文語系修復

依 en_us.json 的鍵集合比對，zh_tw.json 缺少 4 鍵，另有 2 個值損毀為 `????`。以下逐字採用同名原版譯文。

| 修改 | 鍵 | 還原值 | 依據 |
|---|---|---|---|
| 新增 | `gui.cargorocket.status.waiting.1` | `點火裝置` | `original_zh_tw.lang:81` |
| 新增 | `gui.message.bubble_exp.name` | `氣泡擴大` | `original_zh_tw.lang:110` |
| 新增 | `gui.message.invalid_address.name` | `無效的唯一坐標` | `original_zh_tw.lang:122` |
| 新增 | `gui.message.no_valid_blocks.name` | `氣泡內無有效方塊` | `original_zh_tw.lang:132` |
| 修復 | `gui.launch_controller.desc.0` | `這是發射控制器的$唯一頻率` | `original_zh_tw.lang:91` |
| 修復 | `gui.message.fully_fueled.name` | `燃料已裝滿` | `original_zh_tw.lang:118` |

所有異動皆有同名原文，無待確認譯文。未執行 Gradle、編譯或測試，未啟動遊戲。
