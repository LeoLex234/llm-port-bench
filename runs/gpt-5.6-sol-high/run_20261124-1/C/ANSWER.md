# 修改結果

僅修改了 `PlasmaHeatRules.java` 中錯誤的數字，未修改三個原版檔案。

- `SWORD_MAX_HEAT`: `25.0F` → `20.0F`。依據：`ItemPlasmaSword.java` 第 31 行宣告 `max_heat = 20.0F`。
- `AXE_MAX_HEAT`: `20.0F` → `50.0F`。依據：`ItemPlasmaAxe.java` 第 32 行宣告 `max_heat = 50.0F`。
- `SWORD_BLOCK_HEAT`: `0.5F` → `1.5F`。依據：`ItemPlasmaSword.java` 第 114 行的 `func_179218_a` 是破壞方塊邏輯，而第 121 行將熱量增加 `1.5F`。
- `PICKAXE_BLOCK_HEAT`: `1.5F` → `0.5F`。依據：`ItemPlasmaPickaxe.java` 第 113 行的 `func_179218_a` 是破壞方塊邏輯，而第 116 行將熱量增加 `0.5F`。
- `AXE_BLOCK_HEAT`: `1.5F` → `0.5F`。依據：`ItemPlasmaAxe.java` 第 112 行的 `func_179218_a` 是破壞方塊邏輯，而第 115 行將熱量增加 `0.5F`。
- `COOL_PER_STEP`: `0.5F` → `0.2F`。依據：三個原版皆在 `func_77663_a` 中減少 `0.2F`：`ItemPlasmaSword.java` 第 73 行、`ItemPlasmaPickaxe.java` 第 73 行、`ItemPlasmaAxe.java` 第 74 行。
- `COOL_INTERVAL_TICKS`: `40` → `20`。依據：三個原版皆以 `ticksExisted % 20 == 0` 觸發冷卻：`ItemPlasmaSword.java` 第 71 行、`ItemPlasmaPickaxe.java` 第 71 行、`ItemPlasmaAxe.java` 第 72 行。

其餘常數均與原版相符，因此未更動。不確定之處：無。
