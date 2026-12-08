# zh_tw.json 修補

## 原因與依據

`en_us.json` 有 40 個鍵，是完整鍵集合。修補前的 `zh_tw.json` 只有 36 個鍵，且 `gui.launch_controller.desc.0`、`gui.message.fully_fueled.name` 的值被損毀成 `????`。

依題目：鍵集合以 `en_us.json` 為準；每個值取自 `original_zh_tw.lang` 的原文（`key=value` 對應 JSON `"key": "value"`，鍵名相同）。既有且未損毀的條目已與原版逐字一致，因此保留。`$` 依原文字保留（既有條目如 `gui.launch_controller.desc.2` 也是如此，JSON 字串不需跳脫 `$`）。鍵順序與 `en_us.json` 相同。

## 新增的鍵（4）

| 鍵 | 值 | 依據 |
| --- | --- | --- |
| `gui.cargorocket.status.waiting.1` | 點火裝置 | `original_zh_tw.lang` 第 81 行 |
| `gui.message.bubble_exp.name` | 氣泡擴大 | `original_zh_tw.lang` 第 110 行 |
| `gui.message.invalid_address.name` | 無效的唯一坐標 | `original_zh_tw.lang` 第 122 行 |
| `gui.message.no_valid_blocks.name` | 氣泡內無有效方塊 | `original_zh_tw.lang` 第 132 行 |

這四個鍵在 `en_us.json` 分別位於第 5、14、23、32 行，修補前的 `zh_tw.json` 沒有它們。

## 修復的鍵（2）

| 鍵 | 修復前 | 修復後 | 依據 |
| --- | --- | --- | --- |
| `gui.launch_controller.desc.0` | `????` | 這是發射控制器的$唯一頻率 | `original_zh_tw.lang` 第 91 行 |
| `gui.message.fully_fueled.name` | `????` | 燃料已裝滿 | `original_zh_tw.lang` 第 118 行 |

## 未改動

其餘 34 個鍵的譯文已與 `original_zh_tw.lang` 第 78–80、90、92–96、99、111–114、117、120–121、123–125、127–131、133–141 行一致，未改寫。

## 不確定之處

- 原版 `.lang` 裡還有大量不在 `en_us.json` 的鍵。題目要求鍵集合與 `en_us.json` 完全相同，因此沒有把它們加進 `zh_tw.json`。
- 未執行 JSON 解析器、編譯或測試（題目禁止執行指令）。檔案以 UTF-8 原文寫入，格式沿用原 `zh_tw.json` 的兩空格縮排。
