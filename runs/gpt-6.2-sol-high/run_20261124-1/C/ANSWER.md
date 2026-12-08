# 電漿工具熱量常數修正

依三個 Minecraft 1.12.2 原版類別修正 `PlasmaHeatRules.java` 的七個數值。

| 常數 | 原值 → 修正值 | 原版行號與依據 |
| --- | --- | --- |
| `SWORD_MAX_HEAT` | `25.0F` → `20.0F` | `ItemPlasmaSword.java:31` 的 `max_heat = 20.0F`。 |
| `AXE_MAX_HEAT` | `20.0F` → `50.0F` | `ItemPlasmaAxe.java:32` 的 `max_heat = 50.0F`。 |
| `SWORD_BLOCK_HEAT` | `0.5F` → `1.5F` | `ItemPlasmaSword.java:121` 在 `func_179218_a` 將目前熱量加上 `1.5F`。 |
| `PICKAXE_BLOCK_HEAT` | `1.5F` → `0.5F` | `ItemPlasmaPickaxe.java:116` 在 `func_179218_a` 將目前熱量加上 `0.5F`。 |
| `AXE_BLOCK_HEAT` | `1.5F` → `0.5F` | `ItemPlasmaAxe.java:115` 在 `func_179218_a` 將目前熱量加上 `0.5F`。 |
| `COOL_PER_STEP` | `0.5F` → `0.2F` | `ItemPlasmaSword.java:73`、`ItemPlasmaPickaxe.java:73`、`ItemPlasmaAxe.java:74` 均在熱量大於零時減去 `0.2F`。 |
| `COOL_INTERVAL_TICKS` | `40` → `20` | `ItemPlasmaSword.java:71`、`ItemPlasmaPickaxe.java:71`、`ItemPlasmaAxe.java:72` 均在 `func_77663_a` 以 `entity.field_70173_aa % 20 == 0` 判斷冷卻時機。 |

已靜態比對全部 11 個常數，並確認 Java 檔案只更動表列數值。原版副本未修改。依任務要求，未執行 Gradle、編譯或測試，執行期行為未驗證。
