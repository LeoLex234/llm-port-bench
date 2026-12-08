# ANSWER

`PlasmaHeatRules.java` 中有 6 個常數與 1.12.2 原版（反編譯）不符，已修正。三個
`ItemPlasma*.java` 為來源依據，未修改。引用行號為各原始檔的行號。

## 修正的常數

### 1. SWORD_MAX_HEAT: 25.0F → 20.0F
- 依據：`ItemPlasmaSword.java` 第 31 行
  `private static float max_heat = 20.0F;`

### 2. AXE_MAX_HEAT: 20.0F → 50.0F
- 依據：`ItemPlasmaAxe.java` 第 32 行
  `private static float max_heat = 50.0F;`

### 3. SWORD_BLOCK_HEAT: 0.5F → 1.5F
- 依據：`ItemPlasmaSword.java` 第 121 行（`func_179218_a` = onBlockDestroyed 內）
  `stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) + 1.5F);`

### 4. PICKAXE_BLOCK_HEAT: 1.5F → 0.5F
- 依據：`ItemPlasmaPickaxe.java` 第 116 行（`func_179218_a` 內）
  `stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) + 0.5F);`

### 5. COOL_PER_STEP: 0.5F → 0.2F
- 依據：`ItemPlasmaSword.java` 第 73 行、`ItemPlasmaPickaxe.java` 第 73 行、
  `ItemPlasmaAxe.java` 第 74 行（`func_77663_a` = onUpdate 內，冷卻邏輯三者相同）
  `stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) - 0.2F);`

### 6. COOL_INTERVAL_TICKS: 40 → 20
- 依據：`ItemPlasmaSword.java` 第 71 行、`ItemPlasmaPickaxe.java` 第 71 行、
  `ItemPlasmaAxe.java` 第 72 行
  `if (entity.field_70173_aa % 20 == 0 && ...)`（`field_70173_aa` = ticksExisted，
  每 20 tick 冷卻一次）

## 未修改（已正確）的常數

- `PICKAXE_MAX_HEAT = 20.0F`：`ItemPlasmaPickaxe.java` 第 31 行 `max_heat = 20.0F;`
- `SWORD_HIT_HEAT = 0.5F`：`ItemPlasmaSword.java` 第 108 行（`func_77644_a` 內 `+ 0.5F`）
- `PICKAXE_HIT_HEAT = 1.5F`：`ItemPlasmaPickaxe.java` 第 106 行（`func_77644_a` 內 `+ 1.5F`）
- `AXE_HIT_HEAT = 0.5F`：`ItemPlasmaAxe.java` 第 106 行（`func_77644_a` 內 `+ 0.5F`）

## 不確定之處

- 無。三個原始檔的對應數值皆明確一致； sword/pickaxe 的 hit 與 block 增量恰好
  互換（sword 為 0.5 hit / 1.5 block，pickaxe 為 1.5 hit / 0.5 block），原檔案
  很可能是把兩者對調了，但修正方式不受此猜測影響。