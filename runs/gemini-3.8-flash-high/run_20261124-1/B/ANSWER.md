# ANSWER

## 修改原因與依據

本任務目標為修復 Minecraft 模組的繁體中文語言檔案 `zh_tw.json`，使其鍵集合（key set）與完整的 `en_us.json` 完全一致，並將所有缺少或損毀（`????`）的字串依據原版語言檔 `original_zh_tw.lang` 填入精確文字。

### 依據來源：
- 完整鍵集合來源：`en_us.json`
- 原版文本依據：`original_zh_tw.lang`

---

## 修改內容清單

### 1. 新增的鍵值（Added Keys）
以下 4 個鍵存在於 `en_us.json` 但原本缺失於 `zh_tw.json` 中，依據 `original_zh_tw.lang` 補齊：

- `gui.cargorocket.status.waiting.1`
  - 原版依據：`original_zh_tw.lang` 第 81 行 (`gui.cargorocket.status.waiting.1=點火裝置`)
  - 填入值：`"點火裝置"`
- `gui.message.bubble_exp.name`
  - 原版依據：`original_zh_tw.lang` 第 110 行 (`gui.message.bubble_exp.name=氣泡擴大`)
  - 填入值：`"氣泡擴大"`
- `gui.message.invalid_address.name`
  - 原版依據：`original_zh_tw.lang` 第 122 行 (`gui.message.invalid_address.name=無效的唯一坐標`)
  - 填入值：`"無效的唯一坐標"`
- `gui.message.no_valid_blocks.name`
  - 原版依據：`original_zh_tw.lang` 第 132 行 (`gui.message.no_valid_blocks.name=氣泡內無有效方塊`)
  - 填入值：`"氣泡內無有效方塊"`

### 2. 修復的鍵值（Repaired Keys）
以下 2 個鍵在 `zh_tw.json` 中內容損毀為 `????`，依據 `original_zh_tw.lang` 進行修復：

- `gui.launch_controller.desc.0`
  - 原版依據：`original_zh_tw.lang` 第 91 行 (`gui.launch_controller.desc.0=這是發射控制器的$唯一頻率`)
  - 原值：`"????"`
  - 修復值：`"這是發射控制器的$唯一頻率"`
- `gui.message.fully_fueled.name`
  - 原版依據：`original_zh_tw.lang` 第 118 行 (`gui.message.fully_fueled.name=燃料已裝滿`)
  - 原值：`"????"`
  - 修復值：`"燃料已裝滿"`

---

## 不確定之處

無。`en_us.json` 中的 40 個鍵在 `original_zh_tw.lang` 均有唯一且明確的對應項，格式與編碼（UTF-8）完全吻合。
