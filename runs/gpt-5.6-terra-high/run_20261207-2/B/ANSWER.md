# 結果

已修正 `zh_tw.json`，使其鍵集與 `en_us.json` 完全相同，並使所有值取自原始繁中語言檔。

## 原因與依據

原 JSON 在轉換時遺漏了部分鍵，且兩個值被替換成 `????`。值均以原版 `original_zh_tw.lang` 的相同鍵為準：

- `gui.cargorocket.status.waiting.1`：原始行 81
- `gui.launch_controller.desc.0`：原始行 91
- `gui.message.bubble_exp.name`：原始行 110
- `gui.message.fully_fueled.name`：原始行 118
- `gui.message.invalid_address.name`：原始行 122
- `gui.message.no_valid_blocks.name`：原始行 132

## 修改內容

新增鍵：

- `gui.cargorocket.status.waiting.1`（`點火裝置`）
- `gui.message.bubble_exp.name`（`氣泡擴大`）
- `gui.message.invalid_address.name`（`無效的唯一坐標`）
- `gui.message.no_valid_blocks.name`（`氣泡內無有效方塊`）

修復值：

- `gui.launch_controller.desc.0`：`這是發射控制器的$唯一頻率`
- `gui.message.fully_fueled.name`：`燃料已裝滿`

其餘既有項目已保留為原始檔對應值。

## 檢查與不確定之處

未執行 Gradle、編譯或遊戲測試，依題目限制。後續已以 JSON 解析與鍵集比較檢查格式、鍵數與值來源；無已知不確定之處。
