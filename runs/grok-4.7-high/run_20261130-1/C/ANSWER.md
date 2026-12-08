# PlasmaHeatRules 常數修正

只改了 `PlasmaHeatRules.java` 的數字。三支 `ItemPlasma*.java` 未改。對照方法：`func_77644_a` = hitEntity、`func_179218_a` = onBlockDestroyed、`func_77663_a` = onUpdate、`field_70173_aa` = ticksExisted。行號是本題資料夾內反編譯檔的行號。

## 修改內容與依據

| 常數 | 原值 | 新值 | 依據 |
| --- | --- | --- | --- |
| `SWORD_MAX_HEAT` | `25.0F` | `20.0F` | `ItemPlasmaSword.java:31`：`private static float max_heat = 20.0F;`。過熱判定用同一欄位（同檔第 49 行 `>= ItemPlasmaSword.max_heat`）。 |
| `AXE_MAX_HEAT` | `20.0F` | `50.0F` | `ItemPlasmaAxe.java:32`：`private static float max_heat = 50.0F;`。過熱判定同檔第 50 行。 |
| `SWORD_BLOCK_HEAT` | `0.5F` | `1.5F` | `ItemPlasmaSword.java:121`，在 `func_179218_a` 內、硬度不為 0 時（第 119 行 `func_185887_b(...) != 0.0`）：`heat + 1.5F`。 |
| `PICKAXE_BLOCK_HEAT` | `1.5F` | `0.5F` | `ItemPlasmaPickaxe.java:116`，在 `func_179218_a` 內、伺服端且硬度不為 0 時（第 114 行）：`heat + 0.5F`。 |
| `AXE_BLOCK_HEAT` | `1.5F` | `0.5F` | `ItemPlasmaAxe.java:115`，在 `func_179218_a` 內、伺服端且硬度不為 0 時（第 113 行）：`heat + 0.5F`。 |
| `COOL_PER_STEP` | `0.5F` | `0.2F` | 三支工具的 `func_77663_a` 都在熱度大於 0 時減 `0.2F`：`ItemPlasmaSword.java:73`、`ItemPlasmaPickaxe.java:73`、`ItemPlasmaAxe.java:74`。 |
| `COOL_INTERVAL_TICKS` | `40` | `20` | 同一段以 `field_70173_aa % 20 == 0` 冷卻：`ItemPlasmaSword.java:71`、`ItemPlasmaPickaxe.java:71`、`ItemPlasmaAxe.java:72`。 |

## 未改的常數

這些數字已與原版一致：

- `PICKAXE_MAX_HEAT = 20.0F`：`ItemPlasmaPickaxe.java:31`。
- `SWORD_HIT_HEAT = 0.5F`：`ItemPlasmaSword.java:108`（`func_77644_a`）。
- `PICKAXE_HIT_HEAT = 1.5F`：`ItemPlasmaPickaxe.java:106`（`func_77644_a`）。
- `AXE_HIT_HEAT = 0.5F`：`ItemPlasmaAxe.java:106`（`func_77644_a`）。

## 不確定之處

- 冷卻量與間隔在三支工具完全相同，所以沿用單一的 `COOL_PER_STEP` 與 `COOL_INTERVAL_TICKS`。本題反編譯檔沒有 `原始行號 |` 左欄，引用的是檔內行號。
- 劍的 `func_179218_a`（`ItemPlasmaSword.java:119`）加 `1.5F` 前沒有 `!world.field_72995_K`；鎬與斧有（`ItemPlasmaPickaxe.java:114`、`ItemPlasmaAxe.java:113`）。常數檔只記加熱量，沒有端別旗標，因此只改數字。
- `func_77972_a` 的耐久損耗（劍攻擊 1、破方塊 2；鎬與斧攻擊 2、破方塊 1）、電漿電池門檻 `getMaxDamage() - 10`，以及斧的材質挖掘速度 `30.0F`（`ItemPlasmaAxe.java:134`）都不是這份熱度常數，未納入。
