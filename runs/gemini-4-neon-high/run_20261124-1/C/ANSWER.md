# PlasmaHeatRules 常數修正報告

## 修改內容與原版依據

依據目前資料夾內三個原版 1.12.2 反編譯檔案（`ItemPlasmaSword.java`、`ItemPlasmaPickaxe.java`、`ItemPlasmaAxe.java`），僅修正 `PlasmaHeatRules.java` 中與原版不符的 7 個數值常數，未改動其他程式碼或原版檔案。

| 常數名稱 | 原值 | 修正後 | 原版依據（檔名與行號） |
| --- | --- | --- | --- |
| `SWORD_MAX_HEAT` | `25.0F` | `20.0F` | `ItemPlasmaSword.java:31`：`private static float max_heat = 20.0F;` |
| `AXE_MAX_HEAT` | `20.0F` | `50.0F` | `ItemPlasmaAxe.java:32`：`private static float max_heat = 50.0F;` |
| `SWORD_BLOCK_HEAT` | `0.5F` | `1.5F` | `ItemPlasmaSword.java:121`（於 `func_179218_a` / `onBlockDestroyed`）：`stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) + 1.5F);` |
| `PICKAXE_BLOCK_HEAT` | `1.5F` | `0.5F` | `ItemPlasmaPickaxe.java:116`（於 `func_179218_a` / `onBlockDestroyed`）：`stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) + 0.5F);` |
| `AXE_BLOCK_HEAT` | `1.5F` | `0.5F` | `ItemPlasmaAxe.java:115`（於 `func_179218_a` / `onBlockDestroyed`）：`stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) + 0.5F);` |
| `COOL_PER_STEP` | `0.5F` | `0.2F` | 於 `func_77663_a` / `onUpdate`：`ItemPlasmaSword.java:73`、`ItemPlasmaPickaxe.java:73`、`ItemPlasmaAxe.java:74`，三者皆為 `stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) - 0.2F);` |
| `COOL_INTERVAL_TICKS` | `40` | `20` | 於 `func_77663_a` / `onUpdate`：`ItemPlasmaSword.java:71`、`ItemPlasmaPickaxe.java:71`、`ItemPlasmaAxe.java:72`，三者皆為 `if (entity.field_70173_aa % 20 == 0 && ...)` |

## 經確認無誤而未修改之常數

- `PICKAXE_MAX_HEAT = 20.0F`：符合 `ItemPlasmaPickaxe.java:31`（`private static float max_heat = 20.0F;`）。
- `SWORD_HIT_HEAT = 0.5F`：符合 `ItemPlasmaSword.java:108`（`func_77644_a` / `hitEntity` 中 `+ 0.5F`）。
- `PICKAXE_HIT_HEAT = 1.5F`：符合 `ItemPlasmaPickaxe.java:106`（`func_77644_a` / `hitEntity` 中 `+ 1.5F`）。
- `AXE_HIT_HEAT = 0.5F`：符合 `ItemPlasmaAxe.java:106`（`func_77644_a` / `hitEntity` 中 `+ 0.5F`）。

## 不確定之處

無。`PlasmaHeatRules.java` 中的所有 11 個數值常數皆在三份原版 1.12.2 反編譯檔案中有明確且唯一的對應常數，無歧義。
