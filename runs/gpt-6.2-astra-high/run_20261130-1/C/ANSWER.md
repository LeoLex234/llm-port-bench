# 電漿工具熱量規則修正

依三份 1.12.2 原版程式碼，修正 `PlasmaHeatRules.java` 的七個數值。

| 常數 | 修正前 | 修正後 | 原版檔名與行號 | 依據 |
| --- | --- | --- | --- | --- |
| `SWORD_MAX_HEAT` | `25.0F` | `20.0F` | `ItemPlasmaSword.java:31` | 劍的 `max_heat` 為 `20.0F`。 |
| `AXE_MAX_HEAT` | `20.0F` | `50.0F` | `ItemPlasmaAxe.java:32` | 斧的 `max_heat` 為 `50.0F`。 |
| `SWORD_BLOCK_HEAT` | `0.5F` | `1.5F` | `ItemPlasmaSword.java:121` | 劍破壞方塊時加上 `1.5F`。 |
| `PICKAXE_BLOCK_HEAT` | `1.5F` | `0.5F` | `ItemPlasmaPickaxe.java:116` | 鎬破壞方塊時加上 `0.5F`。 |
| `AXE_BLOCK_HEAT` | `1.5F` | `0.5F` | `ItemPlasmaAxe.java:115` | 斧破壞方塊時加上 `0.5F`。 |
| `COOL_PER_STEP` | `0.5F` | `0.2F` | `ItemPlasmaSword.java:73`、`ItemPlasmaPickaxe.java:73`、`ItemPlasmaAxe.java:74` | 三種工具在熱量大於零時，每次扣除 `0.2F`。 |
| `COOL_INTERVAL_TICKS` | `40` | `20` | `ItemPlasmaSword.java:71`、`ItemPlasmaPickaxe.java:71`、`ItemPlasmaAxe.java:72` | 三者皆以 `field_70173_aa % 20 == 0` 觸發冷卻。 |

## 檢查與限制

已逐項比對全部 11 個常數。鎬的過熱門檻為 `20.0F`（`ItemPlasmaPickaxe.java:31`）。命中實體時，劍增加 `0.5F`、鎬增加 `1.5F`、斧增加 `0.5F`（`ItemPlasmaSword.java:108`、`ItemPlasmaPickaxe.java:106`、`ItemPlasmaAxe.java:106`）。這四項原已相符。

原版行號足以確認全部數值。依題意僅做靜態核對，未執行 Gradle、編譯或測試。
