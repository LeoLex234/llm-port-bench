# 修正摘要

## 新增的 keys

- `gui.cargorocket.status.waiting.1`
- `gui.message.bubble_exp.name`
- `gui.message.invalid_address.name`
- `gui.message.no_valid_blocks.name`

## 修復的 keys

- `gui.launch_controller.desc.0`
- `gui.message.fully_fueled.name`

## 完成內容

- 以 `en_us.json` 的完整 key 集合重建 `zh_tw.json`。
- 所有值均取自 `original_zh_tw.lang` 的對應文字。
- `zh_tw.json` 保持 UTF-8 且為合法 JSON。

## 檢查

- 已以 JSON 解析檢查 `zh_tw.json`。
- 已比對 key 數量、key 集合與原始檔值。
- 未執行 Gradle、編譯或測試（依任務要求）。
