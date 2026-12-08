# 電漿工具熱量常數修正

修改 `PlasmaHeatRules.java` 的七個數值，使其符合 Minecraft 1.12.2 原版行為，並新增本文件 `ANSWER.md`。

| 常數 | 修改 | 原版依據 |
| --- | --- | --- |
| `SWORD_MAX_HEAT` | `25.0F` → `20.0F` | 過熱門檻 `max_heat = 20.0F`（ItemPlasmaSword.java:31） |
| `AXE_MAX_HEAT` | `20.0F` → `50.0F` | 過熱門檻 `max_heat = 50.0F`（ItemPlasmaAxe.java:32） |
| `SWORD_BLOCK_HEAT` | `0.5F` → `1.5F` | 破壞方塊時增加 `1.5F`（ItemPlasmaSword.java:121） |
| `PICKAXE_BLOCK_HEAT` | `1.5F` → `0.5F` | 破壞方塊時增加 `0.5F`（ItemPlasmaPickaxe.java:116） |
| `AXE_BLOCK_HEAT` | `1.5F` → `0.5F` | 破壞方塊時增加 `0.5F`（ItemPlasmaAxe.java:115） |
| `COOL_PER_STEP` | `0.5F` → `0.2F` | 每次扣除 `0.2F`（ItemPlasmaSword.java:73、ItemPlasmaPickaxe.java:73、ItemPlasmaAxe.java:74） |
| `COOL_INTERVAL_TICKS` | `40` → `20` | 以 `field_70173_aa % 20 == 0` 判定冷卻時機（ItemPlasmaSword.java:71、ItemPlasmaPickaxe.java:71、ItemPlasmaAxe.java:72） |

逐一比對全部 11 個常數，並檢查 Java 檔的差異僅包含上述七個數值。三份原版檔案保持原樣。

未執行 Gradle、編譯、測試或啟動遊戲。各數值均有原版程式碼可直接佐證，移植後的執行行為未驗證。
