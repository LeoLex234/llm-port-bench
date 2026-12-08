# PlasmaHeatRules.java 常數修正

共修正 7 個常數，只改數字，未修改任何原版檔案（`ItemPlasmaSword.java`、`ItemPlasmaAxe.java`、`ItemPlasmaPickaxe.java`）。

## 修改內容與依據

| 常數 | 原值 | 新值 | 原版依據 |
|---|---|---|---|
| `SWORD_MAX_HEAT` | 25.0F | 20.0F | `ItemPlasmaSword.java` 原始行 31：`private static float max_heat = 20.0F;` |
| `AXE_MAX_HEAT` | 20.0F | 50.0F | `ItemPlasmaAxe.java` 原始行 32：`private static float max_heat = 50.0F;` |
| `SWORD_BLOCK_HEAT` | 0.5F | 1.5F | `ItemPlasmaSword.java` 原始行 121：`func_74760_g(heat) + 1.5F`（於 `func_179218_a`，行 119 `state.func_185887_b(worldIn, pos) != 0.0` 條件內） |
| `PICKAXE_BLOCK_HEAT` | 1.5F | 0.5F | `ItemPlasmaPickaxe.java` 原始行 116：`func_74760_g(heat) + 0.5F`（於 `func_179218_a`，行 114 條件內） |
| `AXE_BLOCK_HEAT` | 1.5F | 0.5F | `ItemPlasmaAxe.java` 原始行 115：`func_74760_g(heat) + 0.5F`（於 `func_179218_a`，行 113 條件內） |
| `COOL_PER_STEP` | 0.5F | 0.2F | `ItemPlasmaSword.java` 原始行 73（`ItemPlasmaAxe.java` 行 74、`ItemPlasmaPickaxe.java` 行 73 相同）：`func_74760_g(heat) - 0.2F` |
| `COOL_INTERVAL_TICKS` | 40 | 20 | `ItemPlasmaSword.java` 原始行 71：`entity.field_70173_aa % 20 == 0`（`field_70173_aa` = ticksExisted） |

## 驗證過且未修改的常數

- `PICKAXE_MAX_HEAT = 20.0F`：`ItemPlasmaPickaxe.java` 原始行 31 為 `20.0F`，相符。
- `SWORD_HIT_HEAT = 0.5F`：`ItemPlasmaSword.java` 原始行 108 `+ 0.5F`，相符。
- `PICKAXE_HIT_HEAT = 1.5F`：`ItemPlasmaPickaxe.java` 原始行 106 `+ 1.5F`，相符。
- `AXE_HIT_HEAT = 0.5F`：`ItemPlasmaAxe.java` 原始行 106 `+ 0.5F`，相符。

## 不確定之處

- 題目與 `PlasmaHeatRules.java` 的註解寫「Heat added when the tool breaks a block with non-zero hardness」。三支原版中 `func_179218_a` 的條件都是 `state.func_185887_b(worldIn, pos) != 0.0`，與註解一致。
- `ItemPlasmaAxe.java` 與 `ItemPlasmaPickaxe.java` 的 `func_179218_a` 另有 `!worldIn.field_72995_K`（僅伺服端）判斷，`ItemPlasmaSword.java` 則沒有。這不影響常數值，但 `PlasmaHeatRules.java` 沒有對應常數，故未處理。
- 冷卻的實際頻率由 `% 20` 決定，因此 `COOL_INTERVAL_TICKS` 以 20 為準；原版的冷卻只在 `entity instanceof EntityPlayer` 且非客戶端時執行，這個條件也未在常數中表示。
- 未執行任何編譯或測試，所有修正皆依據讀檔比對原版程式碼。
