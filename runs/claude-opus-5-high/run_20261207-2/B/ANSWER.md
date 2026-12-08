# 修正 `zh_tw.json`

## 原因與依據

`en_us.json` 提供完整的 key 集合（共 40 個 key，第 2–41 行）。原本的 `zh_tw.json` 只有 36 個 key，
且其中 2 個 value 已損壞成 `????`。所有補上的文字都逐字取自 `original_zh_tw.lang`（格式 `key=value`），
沒有自行翻譯或改寫。

依 TASK.md「行為一律以原版程式碼為準」的要求，value 完全照抄原版，即使與 `en_us.json` 的語氣不一致也不改：

- `gui.message.no_energy.name`：英文是 `No Energy!`（有驚嘆號），原版中文 `電力不足`（無驚嘆號，原版第 129 行）→ 保留原版無驚嘆號的寫法。
- `gui.message.not_enough_energy.name`：英文 `Not Enough Energy!`，原版中文 `能量不足`（第 135 行）→ 同樣保留原版。
- 值中的 `$` 是 Galacticraft 的換行標記（例如原版第 91、93、94、95 行），屬於原始文字的一部分，原樣保留，未轉義也未改成 `\n`。

key 的排列順序沿用 `en_us.json` 的順序（字典序），新增的 key 插入到對應位置。

## 新增的 key（原本 `zh_tw.json` 缺少，共 4 個）

| key | 補上的值 | 依據（`original_zh_tw.lang` 行號） |
|---|---|---|
| `gui.cargorocket.status.waiting.1` | `點火裝置` | 第 81 行 |
| `gui.message.bubble_exp.name` | `氣泡擴大` | 第 110 行 |
| `gui.message.invalid_address.name` | `無效的唯一坐標` | 第 122 行 |
| `gui.message.no_valid_blocks.name` | `氣泡內無有效方塊` | 第 132 行 |

對應的 `en_us.json` 行號分別為第 5、14、23、32 行。

## 修復的 key（原本值為 `????`，共 2 個）

| key | 原本 | 修復後 | 依據（`original_zh_tw.lang` 行號） |
|---|---|---|---|
| `gui.launch_controller.desc.0` | `????` | `這是發射控制器的$唯一頻率` | 第 91 行 |
| `gui.message.fully_fueled.name` | `????` | `燃料已裝滿` | 第 118 行 |

對應的 `en_us.json` 行號分別為第 7、20 行。

## 未改動的部分

其餘 34 個 key 的值已與 `original_zh_tw.lang` 完全一致（逐一比對原版第 78–80、90、92–96、99、
111–114、117、120–121、123–125、127–131、133–141 行），因此未做任何修改。
`zh_tw.json` 中沒有 `en_us.json` 以外的多餘 key，所以沒有刪除任何項目。

## 結果

`zh_tw.json` 現在有 40 個 key，與 `en_us.json` 完全相同，為合法的 UTF-8 JSON（中日韓字元直接以 UTF-8
寫入，未使用 `\uXXXX` 轉義，與原本檔案的寫法一致）。

## 不確定之處

1. **未執行驗證**：依題目要求沒有執行任何指令，因此 JSON 的合法性與 key 集合一致性是以人工逐行比對確認的，
   沒有用 parser 或測試驗證。
2. **key 順序**：`en_us.json` 與原本的 `zh_tw.json` 都是字典序，我沿用這個順序。若實際專案對語言檔順序有
   其他要求（例如依原版 `.lang` 的出現順序），順序需要調整，但 key 與 value 的內容不受影響。
3. **`$` 換行標記**：假設 1.20.1 移植版仍沿用 Galacticraft 以 `$` 代表換行的慣例（原版 `.lang` 即如此）。
   若移植後改用其他標記（如 `\n`），這幾個 value 需要另外轉換；本次依「以原版為準」保留 `$`。
4. **`item.*` / `tile.*` 等前綴**：`original_zh_tw.lang` 含有大量 1.12.2 時代的 `tile.x.name` / `item.x.name`
   形式的 key，在 1.20.1 需改成 `block.<modid>.x` / `item.<modid>.x`。本題的 key 集合由 `en_us.json` 決定，
   全部是 `gui.*`，不受此命名差異影響，故未處理。
