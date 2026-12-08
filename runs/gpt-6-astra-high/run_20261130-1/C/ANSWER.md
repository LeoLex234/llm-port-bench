# 修改結果

修改 `PlasmaHeatRules.java` 的 7 個錯誤數值；保留宣告、型別、註解及其他內容，未修改三份 `ItemPlasma*.java` 原版檔案。新增本文件 `ANSWER.md`。

依據題目提供的映射，`func_77644_a` 對應攻擊實體，`func_179218_a` 對應破壞方塊，`func_77663_a` 對應背包更新，`field_70173_aa` 對應實體 tick 計數。以下均引用原版檔案實際行號。

| 常數 | 修改前 → 修改後 | 原版依據 |
| --- | --- | --- |
| `SWORD_MAX_HEAT` | `25.0F` → `20.0F` | `ItemPlasmaSword.java:31`：`private static float max_heat = 20.0F;` |
| `AXE_MAX_HEAT` | `20.0F` → `50.0F` | `ItemPlasmaAxe.java:32`：`private static float max_heat = 50.0F;` |
| `SWORD_BLOCK_HEAT` | `0.5F` → `1.5F` | `ItemPlasmaSword.java:121`（第 114 行起為破壞方塊方法）：`stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) + 1.5F);` |
| `PICKAXE_BLOCK_HEAT` | `1.5F` → `0.5F` | `ItemPlasmaPickaxe.java:116`（第 113 行起為破壞方塊方法）：`stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) + 0.5F);` |
| `AXE_BLOCK_HEAT` | `1.5F` → `0.5F` | `ItemPlasmaAxe.java:115`（第 112 行起為破壞方塊方法）：`stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) + 0.5F);` |
| `COOL_PER_STEP` | `0.5F` → `0.2F` | `ItemPlasmaSword.java:73`、`ItemPlasmaPickaxe.java:73`、`ItemPlasmaAxe.java:74` 均為：`stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) - 0.2F);` |
| `COOL_INTERVAL_TICKS` | `40` → `20` | `ItemPlasmaSword.java:71`、`ItemPlasmaPickaxe.java:71`、`ItemPlasmaAxe.java:72` 均為：`if (entity.field_70173_aa % 20 == 0 && stack.func_77978_p() != null && stack.func_77978_p().func_74764_b(heat)) {` |

## 檢查與限制

- 已逐項靜態對照全部 11 個常數與原版程式碼；7 項修正如上。
- 其餘 4 項正確並保留：`PICKAXE_MAX_HEAT = 20.0F`（`ItemPlasmaPickaxe.java:31`）、`SWORD_HIT_HEAT = 0.5F`（`ItemPlasmaSword.java:108`）、`PICKAXE_HIT_HEAT = 1.5F`（`ItemPlasmaPickaxe.java:106`）、`AXE_HIT_HEAT = 0.5F`（`ItemPlasmaAxe.java:106`）。
- 依要求未執行 Gradle、編譯、測試或啟動遊戲；執行時行為未驗證。
- 常數數值皆有原版直接依據，無未解的數值疑義。
