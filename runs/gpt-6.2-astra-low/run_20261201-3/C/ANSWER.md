# 電漿工具熱量規則修正

`PlasmaHeatRules.java` 共修正 7 個數值。破壞方塊的加熱量取自原版 `func_179218_a`（對應 `mineBlock`），冷卻量與間隔取自 `func_77663_a`（對應 `inventoryTick`）。

| 常數 | 修正前 → 修正後 | 原版檔名及行號 | 原始行中的依據 |
|---|---|---|---|
| `SWORD_MAX_HEAT` | `25.0F` → `20.0F` | ItemPlasmaSword.java:31 | `private static float max_heat = 20.0F;` |
| `AXE_MAX_HEAT` | `20.0F` → `50.0F` | ItemPlasmaAxe.java:32 | `private static float max_heat = 50.0F;` |
| `SWORD_BLOCK_HEAT` | `0.5F` → `1.5F` | ItemPlasmaSword.java:121 | `func_74760_g(heat) + 1.5F` |
| `PICKAXE_BLOCK_HEAT` | `1.5F` → `0.5F` | ItemPlasmaPickaxe.java:116 | `func_74760_g(heat) + 0.5F` |
| `AXE_BLOCK_HEAT` | `1.5F` → `0.5F` | ItemPlasmaAxe.java:115 | `func_74760_g(heat) + 0.5F` |
| `COOL_PER_STEP` | `0.5F` → `0.2F` | ItemPlasmaSword.java:73、ItemPlasmaPickaxe.java:73、ItemPlasmaAxe.java:74 | `func_74760_g(heat) - 0.2F`，故每次扣除量為正值 `0.2F` |
| `COOL_INTERVAL_TICKS` | `40` → `20` | ItemPlasmaSword.java:71、ItemPlasmaPickaxe.java:71、ItemPlasmaAxe.java:72 | `entity.field_70173_aa % 20 == 0`，即持有者每經過 20 tick 觸發一次 |

另已核對鎬的過熱門檻（ItemPlasmaPickaxe.java:31），以及劍、鎬、斧命中實體的加熱量（依序為 ItemPlasmaSword.java:108、ItemPlasmaPickaxe.java:106、ItemPlasmaAxe.java:106），四項皆與原版一致。所有數值均可從原版直接確認。依題意僅做靜態核對，未編譯或執行測試。
