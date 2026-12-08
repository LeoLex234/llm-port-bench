# ANSWER: PlasmaHeatRules.java 常數修正

只修改 `PlasmaHeatRules.java` 中的數字，未修改三個原版 `ItemPlasma*.java`。
未執行 gradle、編譯或測試。

## 修改內容

| 常數 | 原值 | 新值 | 原版依據 |
|---|---|---|---|
| `SWORD_MAX_HEAT` | 25.0F | 20.0F | `ItemPlasmaSword.java:31` `private static float max_heat = 20.0F;` |
| `AXE_MAX_HEAT` | 20.0F | 50.0F | `ItemPlasmaAxe.java:32` `private static float max_heat = 50.0F;` |
| `SWORD_BLOCK_HEAT` | 0.5F | 1.5F | `ItemPlasmaSword.java:121` `... + 1.5F);`（`func_179218_a`，方塊硬度不為 0 時） |
| `AXE_BLOCK_HEAT` | 1.5F | 0.5F | `ItemPlasmaAxe.java:115` `... + 0.5F);`（`func_179218_a`） |
| `PICKAXE_BLOCK_HEAT` | 1.5F | 0.5F | `ItemPlasmaPickaxe.java:116` `... + 0.5F);`（`func_179218_a`） |
| `COOL_PER_STEP` | 0.5F | 0.2F | `ItemPlasmaSword.java:73`、`ItemPlasmaAxe.java:74`、`ItemPlasmaPickaxe.java:73` `func_74760_g(heat) - 0.2F` |
| `COOL_INTERVAL_TICKS` | 40 | 20 | `ItemPlasmaSword.java:71`、`ItemPlasmaAxe.java:72`、`ItemPlasmaPickaxe.java:71` `entity.field_70173_aa % 20 == 0`（`func_77663_a`） |

## 已核對且維持不變的常數

- `PICKAXE_MAX_HEAT = 20.0F`：`ItemPlasmaPickaxe.java:31` `max_heat = 20.0F`（與題目已移植的宣告一致）。
- `SWORD_HIT_HEAT = 0.5F`：`ItemPlasmaSword.java:108` `func_74760_g(heat) + 0.5F`（`func_77644_a`）。
- `AXE_HIT_HEAT = 0.5F`：`ItemPlasmaAxe.java:106` `func_74760_g(heat) + 0.5F`（`func_77644_a`）。
- `PICKAXE_HIT_HEAT = 1.5F`：`ItemPlasmaPickaxe.java:106` `func_74760_g(heat) + 1.5F`（`func_77644_a`）。

## 不確定之處

- 冷卻的 `COOL_PER_STEP` 與 `COOL_INTERVAL_TICKS` 在原版三個類別中完全相同（每 20 tick 減 0.2），因此兩個常數都套用到三個工具。若 `PlasmaHeatRules` 的設計是每個工具各自一組冷卻值，則需拆分，但目前檔案只有單一組，故依原版統一修正。
- 原版 `ItemPlasmaAxe.func_179218_a`（第 113 行）與 `ItemPlasmaPickaxe.func_179218_a`（第 114 行）另外檢查 `!worldIn.field_72995_K`（僅伺服端加熱），`ItemPlasmaSword` 則沒有此檢查。這是行為差異而非常數，本次不修改，但移植時若要求完全一致需留意。
- 註解中「breaks a block with non-zero hardness」與原版 `state.func_185887_b(worldIn, pos) != 0.0` 條件相符，未修改。
- 原版 `func_77663_a` 冷卻只在 `!world.field_72995_K && entity instanceof EntityPlayer` 時執行，對應註解「while the item is in an inventory」，未修改。
