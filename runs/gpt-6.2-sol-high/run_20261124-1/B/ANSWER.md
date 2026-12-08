# 繁體中文語言檔修復

修改 `zh_tw.json`，補上 4 個缺少的鍵，並將 2 個損毀為 `????` 的值恢復為原文。以 `en_us.json` 的 40 個鍵為準，將 `original_zh_tw.lang` 中相同鍵的第一個等號後的文字原樣存入 JSON。下列行號是題目提供的原版語言檔行號。

## 新增的鍵

- `gui.cargorocket.status.waiting.1`（`original_zh_tw.lang` 第 81 行）
- `gui.message.bubble_exp.name`（`original_zh_tw.lang` 第 110 行）
- `gui.message.invalid_address.name`（`original_zh_tw.lang` 第 122 行）
- `gui.message.no_valid_blocks.name`（`original_zh_tw.lang` 第 132 行）

## 修復的鍵

- `gui.launch_controller.desc.0`（`original_zh_tw.lang` 第 91 行）
- `gui.message.fully_fueled.name`（`original_zh_tw.lang` 第 118 行）

## 檢查與未執行項目

- 重新讀取並嚴格解碼 `zh_tw.json`，確認 UTF-8 與 JSON 格式有效。逐鍵確認 40 個鍵與 `en_us.json` 完全一致，所有值均與 `original_zh_tw.lang` 原文相符。原有的 34 個正確值保持原樣。
- 初始檔案定位使用了 PowerShell 讀取題目與列舉檔名。未執行 Gradle、編譯、測試或啟動遊戲。檔案比對無待確認項目。
