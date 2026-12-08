# 電漿工具熱量常數修正

`PlasmaHeatRules.java` 共修正 7 個數值。破壞方塊的增溫值取自原版 `func_179218_a`（對應 `mineBlock`）中方塊硬度非零時寫回熱量的那一行。三種工具的 `func_77663_a`（對應 `inventoryTick`）都在玩家的 tick 計數為 20 的倍數時，將正熱量減去 0.2，最低降至 0。

| 常數 | 修改前 → 修改後 | 原版檔名與行號 | 該行的關鍵片段 |
|---|---|---|---|
| `SWORD_MAX_HEAT` | `25.0F` → `20.0F` | `ItemPlasmaSword.java:31` | `private static float max_heat = 20.0F;` |
| `AXE_MAX_HEAT` | `20.0F` → `50.0F` | `ItemPlasmaAxe.java:32` | `private static float max_heat = 50.0F;` |
| `SWORD_BLOCK_HEAT` | `0.5F` → `1.5F` | `ItemPlasmaSword.java:121` | `func_74760_g(heat) + 1.5F` |
| `PICKAXE_BLOCK_HEAT` | `1.5F` → `0.5F` | `ItemPlasmaPickaxe.java:116` | `func_74760_g(heat) + 0.5F` |
| `AXE_BLOCK_HEAT` | `1.5F` → `0.5F` | `ItemPlasmaAxe.java:115` | `func_74760_g(heat) + 0.5F` |
| `COOL_PER_STEP` | `0.5F` → `0.2F` | `ItemPlasmaSword.java:73`、`ItemPlasmaPickaxe.java:73`、`ItemPlasmaAxe.java:74` | `func_74760_g(heat) - 0.2F` |
| `COOL_INTERVAL_TICKS` | `40` → `20` | `ItemPlasmaSword.java:71`、`ItemPlasmaPickaxe.java:71`、`ItemPlasmaAxe.java:72` | `entity.field_70173_aa % 20 == 0` |

已靜態核對全部 11 個常數。鎬的過熱門檻與三種工具命中實體的增溫值原已符合原版。所有數值均可由原版直接確認。依題意未執行 Gradle、編譯或測試。
