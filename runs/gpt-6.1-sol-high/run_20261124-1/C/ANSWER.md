# 修改結果

修改檔案：`PlasmaHeatRules.java`、新增 `ANSWER.md`。Java 檔僅變更以下 7 個常數的數字，保留原有型別、浮點數格式及其他內容；三份原版檔案未修改。

依據原版行為修正：`func_179218_a` 對應破壞方塊；`func_77663_a` 中的 `field_70173_aa % 20` 表示每 20 tick 冷卻一次。

| 常數 | 修改前 → 修改後 | 原版檔案與行號 | 原版該行證據 |
| --- | --- | --- | --- |
| SWORD_MAX_HEAT | 25.0F → 20.0F | ItemPlasmaSword.java:31 | `private static float max_heat = 20.0F;` |
| AXE_MAX_HEAT | 20.0F → 50.0F | ItemPlasmaAxe.java:32 | `private static float max_heat = 50.0F;` |
| SWORD_BLOCK_HEAT | 0.5F → 1.5F | ItemPlasmaSword.java:121 | `stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) + 1.5F);` |
| PICKAXE_BLOCK_HEAT | 1.5F → 0.5F | ItemPlasmaPickaxe.java:116 | `stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) + 0.5F);` |
| AXE_BLOCK_HEAT | 1.5F → 0.5F | ItemPlasmaAxe.java:115 | `stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) + 0.5F);` |
| COOL_PER_STEP | 0.5F → 0.2F | ItemPlasmaSword.java:73；ItemPlasmaPickaxe.java:73；ItemPlasmaAxe.java:74 | 三份皆為 `stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) - 0.2F);` |
| COOL_INTERVAL_TICKS | 40 → 20 | ItemPlasmaSword.java:71；ItemPlasmaPickaxe.java:71；ItemPlasmaAxe.java:72 | 三份皆為 `if (entity.field_70173_aa % 20 == 0 && stack.func_77978_p() != null && stack.func_77978_p().func_74764_b(heat)) {` |

已核對其餘常數：PICKAXE_MAX_HEAT = 20.0F（ItemPlasmaPickaxe.java:31）；命中實體增熱量依序為劍 0.5F、鎬 1.5F、斧 0.5F（ItemPlasmaSword.java:108、ItemPlasmaPickaxe.java:106、ItemPlasmaAxe.java:106），均保持原值。

檢查：靜態比對所有熱量常數與原版依據，並檢查 Java 檔案差異僅為上述 7 處數字、三份原版內容未變。

未執行：依本次要求，未執行 Gradle、編譯、測試或啟動遊戲。常數對照無未決疑義；編譯與執行結果未驗證。
