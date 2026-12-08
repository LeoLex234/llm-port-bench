# ANSWER

`zh_tw.json` 現在與 `en_us.json` 擁有完全相同的 40 個 key（順序也相同），所有值皆取自 `original_zh_tw.lang` 的原文，檔案為有效 JSON（UTF-8、無 BOM）。

## 新增的 key（4 個）

原本 `zh_tw.json` 缺少這些 key，已依 `en_us.json` 的 key 補上，值取自 `original_zh_tw.lang`：

- `gui.cargorocket.status.waiting.1` = `點火裝置`（en: `ignition`）
- `gui.message.bubble_exp.name` = `氣泡擴大`（en: `Bubble Expanding`）
- `gui.message.invalid_address.name` = `無效的唯一坐標`（en: `Invalid Unique Address`）
- `gui.message.no_valid_blocks.name` = `氣泡內無有效方塊`（en: `No Valid Blocks in Bubble`）

## 修補的 key（2 個）

這些 key 的值原本被破壞成 `????`，已還原為 `original_zh_tw.lang` 的原文：

- `gui.launch_controller.desc.0`：`????` -> `這是發射控制器的$唯一頻率`
- `gui.message.fully_fueled.name`：`????` -> `燃料已裝滿`

## 其他檢查結果

- 其餘 34 個原有 key 的值與 `original_zh_tw.lang` 完全一致，未更動。
- `zh_tw.json` 沒有任何 `en_us.json` 裡不存在的多餘 key，因此沒有刪除項目。
- 檔案中已不存在 `????`；JSON 可正常解析，共 40 筆鍵值。

## Summary (English)

- Added keys: `gui.cargorocket.status.waiting.1`, `gui.message.bubble_exp.name`, `gui.message.invalid_address.name`, `gui.message.no_valid_blocks.name`.
- Repaired keys (`????` -> original text): `gui.launch_controller.desc.0` -> `這是發射控制器的$唯一頻率`, `gui.message.fully_fueled.name` -> `燃料已裝滿`.
- All 40 values now match `original_zh_tw.lang` exactly; key set and order match `en_us.json`.
