# ANSWER

## 原因
`en_us.json` 有 40 個 key，修改前的 `zh_tw.json` 只有 36 個，少了 4 個。另外有 2 個值被破壞成 `????`。
所有值都照抄 `original_zh_tw.lang`，沒有自己重新翻譯。

## 新增的 key（4 個）
| key | 值 | 依據 `original_zh_tw.lang` 行號 |
|---|---|---|
| `gui.cargorocket.status.waiting.1` | 點火裝置 | 81 |
| `gui.message.bubble_exp.name` | 氣泡擴大 | 110 |
| `gui.message.invalid_address.name` | 無效的唯一坐標 | 122 |
| `gui.message.no_valid_blocks.name` | 氣泡內無有效方塊 | 132 |

## 修復的 key（原本是 `????`，2 個）
| key | 值 | 依據 `original_zh_tw.lang` 行號 |
|---|---|---|
| `gui.launch_controller.desc.0` | 這是發射控制器的$唯一頻率 | 91 |
| `gui.message.fully_fueled.name` | 燃料已裝滿 | 118 |

## 修改內容
- 重寫了 `zh_tw.json`：key 的順序和集合都跟 `en_us.json` 一致，共 40 個 key，沒有多也沒有少。檔案是合法的 UTF-8 JSON。
- 其餘 34 個原本就完好的值，我逐一跟原版核對過（`original_zh_tw.lang` 第 78–80、90、92–96、99、111–114、117、120–121、123–125、127–131、133–141 行），都一致，所以保留不動。
- `$` 是原版的換行標記，照原樣保留，例如 desc.0。

## 不確定之處
- 依規定沒有執行任何程式，所以 JSON 格式和字元是否完全一致，是逐行用眼睛比對的，沒有用工具驗證。
- 原版 `.lang` 裡還有很多 key 不在 `en_us.json` 裡。題目要求 key 集合跟 `en_us.json` 完全相同，所以這些 key 沒有加進去。
