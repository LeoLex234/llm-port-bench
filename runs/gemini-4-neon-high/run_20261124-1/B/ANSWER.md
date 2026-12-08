# 修正說明

## 原因與依據

比對 `en_us.json`（共 40 個鍵，第 2–41 行）與 `zh_tw.json`（原共 36 個鍵，第 2–37 行）後，確認 `zh_tw.json` 缺少 4 個翻譯鍵，且有 2 個既有鍵的翻譯值損毀為 `????`。依據原版繁體中文語系檔 `original_zh_tw.lang`（格式為 `key=value`），逐一補齊缺漏鍵並還原損毀值，其餘 34 個既有鍵經核對皆與 `original_zh_tw.lang` 原文完全一致且無多餘鍵。

## 修改內容（`zh_tw.json`）

### 新增的鍵（Added Keys，共 4 個）

| 鍵名 | 填入值 | 原版依據 | `en_us.json` 位置 |
| --- | --- | --- | --- |
| `gui.cargorocket.status.waiting.1` | `點火裝置` | `original_zh_tw.lang` 第 81 行 | 第 5 行 |
| `gui.message.bubble_exp.name` | `氣泡擴大` | `original_zh_tw.lang` 第 110 行 | 第 14 行 |
| `gui.message.invalid_address.name` | `無效的唯一坐標` | `original_zh_tw.lang` 第 122 行 | 第 23 行 |
| `gui.message.no_valid_blocks.name` | `氣泡內無有效方塊` | `original_zh_tw.lang` 第 132 行 | 第 32 行 |

### 修復的鍵（Repaired Keys，共 2 個）

| 鍵名 | 原值 | 修復後值 | 原版依據 | `en_us.json` 位置 |
| --- | --- | --- | --- | --- |
| `gui.launch_controller.desc.0` | `????` | `這是發射控制器的$唯一頻率` | `original_zh_tw.lang` 第 91 行 | 第 7 行 |
| `gui.message.fully_fueled.name` | `????` | `燃料已裝滿` | `original_zh_tw.lang` 第 118 行 | 第 20 行 |

## 驗證摘要

- `zh_tw.json` 現為合法 UTF-8 JSON，包含 40 個鍵，鍵集合與排序均與 `en_us.json` 完全一致。
- 所有值均與 `original_zh_tw.lang` 原文逐字相符（包含 `$` 換行標記與原本用字）。

## 不確定之處

無。所有 40 個鍵在 `original_zh_tw.lang` 中均有唯一且明確的對應條目。
