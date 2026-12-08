# 完成內容

修改 `zh_tw.json`，補齊缺少的鍵，並以 `original_zh_tw.lang` 的原文修復兩個 `????` 值。

## 新增的鍵

- `gui.cargorocket.status.waiting.1`
- `gui.message.bubble_exp.name`
- `gui.message.invalid_address.name`
- `gui.message.no_valid_blocks.name`

## 修復的鍵

- `gui.launch_controller.desc.0`
- `gui.message.fully_fueled.name`

## 檢查

- 靜態解析 JSON 成功；`en_us.json` 與 `zh_tw.json` 各有 40 個鍵，無缺少或多餘的鍵。
- `zh_tw.json` 所有值均與 `original_zh_tw.lang` 的對應原文完全一致。
- 依題目要求，未執行 Gradle、編譯或測試。
