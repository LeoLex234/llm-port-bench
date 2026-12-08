# 電漿工具熱量常數修正

依照三個 Minecraft 1.12.2 反編譯原版類別，修正 `PlasmaHeatRules.java` 的七個數值。

| 常數 | 修正前 → 修正後 | 原版依據 |
| --- | --- | --- |
| `SWORD_MAX_HEAT` | `25.0F` → `20.0F` | 過熱門檻為 `20.0F`。[ItemPlasmaSword.java 第 31 行](ItemPlasmaSword.java#L31) |
| `AXE_MAX_HEAT` | `20.0F` → `50.0F` | 過熱門檻為 `50.0F`。[ItemPlasmaAxe.java 第 32 行](ItemPlasmaAxe.java#L32) |
| `SWORD_BLOCK_HEAT` | `0.5F` → `1.5F` | `func_179218_a` 增加 `1.5F`。[ItemPlasmaSword.java 第 121 行](ItemPlasmaSword.java#L121) |
| `PICKAXE_BLOCK_HEAT` | `1.5F` → `0.5F` | `func_179218_a` 增加 `0.5F`。[ItemPlasmaPickaxe.java 第 116 行](ItemPlasmaPickaxe.java#L116) |
| `AXE_BLOCK_HEAT` | `1.5F` → `0.5F` | `func_179218_a` 增加 `0.5F`。[ItemPlasmaAxe.java 第 115 行](ItemPlasmaAxe.java#L115) |
| `COOL_PER_STEP` | `0.5F` → `0.2F` | `func_77663_a` 將正熱量減去 `0.2F`。[ItemPlasmaSword.java 第 73 行](ItemPlasmaSword.java#L73)、[ItemPlasmaPickaxe.java 第 73 行](ItemPlasmaPickaxe.java#L73)、[ItemPlasmaAxe.java 第 74 行](ItemPlasmaAxe.java#L74) |
| `COOL_INTERVAL_TICKS` | `40` → `20` | `func_77663_a` 以 `field_70173_aa % 20 == 0` 判斷冷卻時機。[ItemPlasmaSword.java 第 71 行](ItemPlasmaSword.java#L71)、[ItemPlasmaPickaxe.java 第 71 行](ItemPlasmaPickaxe.java#L71)、[ItemPlasmaAxe.java 第 72 行](ItemPlasmaAxe.java#L72) |

已逐一對照全部 11 個常數，並核對 Java 檔只改了上述七個數值、三份原版檔案維持原樣。未執行 Gradle、編譯、測試或啟動遊戲，執行期行為未驗證。
