# Plasma heat constants

依照三個反編譯原始類別，修正 `PlasmaHeatRules.java` 中以下 7 個常數。證據欄保留原始程式碼行內容；`func_179218_a` 是破壞方塊，`func_77663_a` 是背包中每 tick 更新。

| 常數 | 原值 → 修正值 | 原始程式碼證據 |
| --- | --- | --- |
| `SWORD_MAX_HEAT` | `25.0F` → `20.0F` | `ItemPlasmaSword.java:31` — `private static float max_heat = 20.0F;` |
| `AXE_MAX_HEAT` | `20.0F` → `50.0F` | `ItemPlasmaAxe.java:32` — `private static float max_heat = 50.0F;` |
| `SWORD_BLOCK_HEAT` | `0.5F` → `1.5F` | `ItemPlasmaSword.java:121` — `stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) + 1.5F);` |
| `PICKAXE_BLOCK_HEAT` | `1.5F` → `0.5F` | `ItemPlasmaPickaxe.java:116` — `stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) + 0.5F);` |
| `AXE_BLOCK_HEAT` | `1.5F` → `0.5F` | `ItemPlasmaAxe.java:115` — `stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) + 0.5F);` |
| `COOL_PER_STEP` | `0.5F` → `0.2F` | `ItemPlasmaSword.java:73` — `stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) - 0.2F);` (Pickaxe:73、Axe:74 亦同) |
| `COOL_INTERVAL_TICKS` | `40` → `20` | `ItemPlasmaSword.java:71` — `if (entity.field_70173_aa % 20 == 0 && stack.func_77978_p() != null && stack.func_77978_p().func_74764_b(heat)) {` (Pickaxe:71、Axe:72 亦同) |

未修改三個 `ItemPlasma*.java` 原始檔。依任務限制，未執行 Gradle、編譯或測試。
