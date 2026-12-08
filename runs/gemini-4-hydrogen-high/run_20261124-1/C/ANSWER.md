# PlasmaHeatRules 修正說明

## 原因與依據

比對 1.12.2 原版反編譯檔案 `ItemPlasmaSword.java`、`ItemPlasmaPickaxe.java` 與 `ItemPlasmaAxe.java` 後，發現 `PlasmaHeatRules.java` 中有多個過熱上限、破壞方塊增熱與冷卻數值常數與原版不一致。已僅修改對應常數數值，並保留原版檔案不動。

## 修改內容與原版依據

| 常數名稱 (`PlasmaHeatRules.java`) | 修改前 | 修改後 | 原因與原版依據（檔名、行號及原版程式碼） |
| --- | --- | --- | --- |
| `SWORD_MAX_HEAT` (第 8 行) | `25.0F` | `20.0F` | `ItemPlasmaSword.java` 第 31 行：`private static float max_heat = 20.0F;` |
| `AXE_MAX_HEAT` (第 10 行) | `20.0F` | `50.0F` | `ItemPlasmaAxe.java` 第 32 行：`private static float max_heat = 50.0F;` |
| `SWORD_BLOCK_HEAT` (第 18 行) | `0.5F` | `1.5F` | `ItemPlasmaSword.java` 第 121 行（`func_179218_a` / `onBlockDestroyed`）：`stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) + 1.5F);` |
| `PICKAXE_BLOCK_HEAT` (第 19 行) | `1.5F` | `0.5F` | `ItemPlasmaPickaxe.java` 第 116 行（`func_179218_a` / `onBlockDestroyed`）：`stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) + 0.5F);` |
| `AXE_BLOCK_HEAT` (第 20 行) | `1.5F` | `0.5F` | `ItemPlasmaAxe.java` 第 115 行（`func_179218_a` / `onBlockDestroyed`）：`stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) + 0.5F);` |
| `COOL_PER_STEP` (第 23 行) | `0.5F` | `0.2F` | 三個原版工具於 `func_77663_a` (`onUpdate`) 中每次冷卻皆扣除 `0.2F`：<br>- `ItemPlasmaPickaxe.java` 第 73 行：`stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) - 0.2F);`<br>- `ItemPlasmaAxe.java` 第 74 行：`stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) - 0.2F);`<br>- `ItemPlasmaSword.java` 第 73 行：`stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) - 0.2F);` |
| `COOL_INTERVAL_TICKS` (第 24 行) | `40` | `20` | 三個原版工具於 `func_77663_a` (`onUpdate`) 中皆為每 `20` tick 冷卻一次：<br>- `ItemPlasmaPickaxe.java` 第 71 行：`if (entity.field_70173_aa % 20 == 0 && ...)`<br>- `ItemPlasmaAxe.java` 第 72 行：`if (entity.field_70173_aa % 20 == 0 && ...)`<br>- `ItemPlasmaSword.java` 第 71 行：`if (entity.field_70173_aa % 20 == 0 && ...)` |

### 確認無誤未修改的常數

- `PICKAXE_MAX_HEAT` (`20.0F`)：`ItemPlasmaPickaxe.java` 第 31 行（`private static float max_heat = 20.0F;`）
- `SWORD_HIT_HEAT` (`0.5F`)：`ItemPlasmaSword.java` 第 108 行（`func_77644_a` 中 `+ 0.5F`）
- `PICKAXE_HIT_HEAT` (`1.5F`)：`ItemPlasmaPickaxe.java` 第 106 行（`func_77644_a` 中 `+ 1.5F`）
- `AXE_HIT_HEAT` (`0.5F`)：`ItemPlasmaAxe.java` 第 106 行（`func_77644_a` 中 `+ 0.5F`）

## 不確定之處

無。所有 `PlasmaHeatRules.java` 中的常數皆可在三個原版 `ItemPlasma*.java` 檔案中直接找到明確對應；依題目要求未執行編譯或測試。
