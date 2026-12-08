# 修改報告

## 做法
`en_us.json` 提供 41 個鍵的完整鍵集；`zh_tw.json` 原有 36 個鍵，其中 2 個值被破壞為 `????`、5 個鍵缺失。
所有新增值均逐字取自 `original_zh_tw.lang`（格式 `key=value` → JSON `"key": "value"`），未改動任何既有完好條目。

## 新增的鍵（5 個）
| 鍵 | 值 | 來源行 |
|---|---|---|
| `gui.cargorocket.status.waiting.1` | 點火裝置 | original_zh_tw.lang:81 |
| `gui.message.bubble_exp.name` | 氣泡擴大 | original_zh_tw.lang:110 |
| `gui.message.invalid_address.name` | 無效的唯一坐標 | original_zh_tw.lang:122 |
| `gui.message.no_valid_blocks.name` | 氣泡內無有效方塊 | original_zh_tw.lang:132 |
| `gui.message.fully_fueled.name` | （見下方修復項） | — |

## 修復的鍵（`????` → 原文，2 個）
| 鍵 | 修復後值 | 來源行 |
|---|---|---|
| `gui.launch_controller.desc.0` | 這是發射控制器的$唯一頻率 | original_zh_tw.lang:91 |
| `gui.message.fully_fueled.name` | 燃料已裝滿 | original_zh_tw.lang:118 |

## 依據
- 原版文本一律以 `original_zh_tw.lang` 的右欄文字為準（任務指定）。
- 鍵集合完全比照 `en_us.json`（任務指定），因此 `original_zh_tw.lang` 中不屬於該鍵集的條目（如 `gui.message.enable_grass.name`、`gui.message.trees.name` 等）未被加入。
- `$` 符號為原版換行標記，保留原樣（例如 `gui.launch_controller.desc.0`）。

## 不確定之處
- `gui.message.dest_frequency.name` 在 `en_us.json` 為 "Target"，而原中文版為「目標頻率」；依任務指示保留原中文版文字，未更動既有完好條目。
- `gui.message.address.name` 原中文版為「坐標」，`en_us.json` 為 "Address"；同樣依任務保留原文。