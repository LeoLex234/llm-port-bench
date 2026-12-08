# ANSWER：PlasmaHeatRules.java 常數修正

本次只修改 `PlasmaHeatRules.java` 中的數字，共 7 個常數。三個 `ItemPlasma*.java` 原版檔案未修改。
未執行任何指令、編譯或測試，僅以讀檔、搜尋與編輯完成。

## 修改的常數

| 常數 | 原值 | 新值 | 原版依據 |
|---|---|---|---|
| `SWORD_MAX_HEAT` | 25.0F | 20.0F | `ItemPlasmaSword.java` 第 31 行 |
| `AXE_MAX_HEAT` | 20.0F | 50.0F | `ItemPlasmaAxe.java` 第 32 行 |
| `SWORD_BLOCK_HEAT` | 0.5F | 1.5F | `ItemPlasmaSword.java` 第 121 行 |
| `PICKAXE_BLOCK_HEAT` | 1.5F | 0.5F | `ItemPlasmaPickaxe.java` 第 116 行 |
| `AXE_BLOCK_HEAT` | 1.5F | 0.5F | `ItemPlasmaAxe.java` 第 115 行 |
| `COOL_PER_STEP` | 0.5F | 0.2F | 三個原版檔案 第 73 / 74 / 73 行（見下） |
| `COOL_INTERVAL_TICKS` | 40 | 20 | 三個原版檔案 第 71 / 72 / 71 行（見下） |

## 原因與依據

### 1. `SWORD_MAX_HEAT`：25.0F → 20.0F
`ItemPlasmaSword.java`
```
31   private static float max_heat = 20.0F;
```
`func_77644_a`（hitEntity）與 `func_179218_a`（onBlockDestroyed）皆以 `max_heat` 作為上限（第 107、120 行）。

### 2. `AXE_MAX_HEAT`：20.0F → 50.0F
`ItemPlasmaAxe.java`
```
32   private static float max_heat = 50.0F;
```
同檔第 129 行的 `func_150893_a` 也以 `max_heat` 判斷過熱，與本常數的用途一致。

### 3. `SWORD_BLOCK_HEAT`：0.5F → 1.5F
`ItemPlasmaSword.java`（`func_179218_a`，破壞方塊）
```
119      if (state.func_185887_b(worldIn, pos) != 0.0) {
120         if (stack.func_77942_o() && stack.func_77978_p().func_74764_b(heat) && stack.func_77978_p().func_74760_g(heat) < max_heat) {
121            stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) + 1.5F);
```
只有硬度非零的方塊才加熱（第 119 行的 `!= 0.0` 條件）；加熱量為 `+ 1.5F`。

### 4. `PICKAXE_BLOCK_HEAT`：1.5F → 0.5F
`ItemPlasmaPickaxe.java`（`func_179218_a`，破壞方塊）
```
114      if (!worldIn.field_72995_K && state.func_185887_b(worldIn, pos) != 0.0) {
115         if (stack.func_77942_o() && stack.func_77978_p().func_74764_b(heat) && stack.func_77978_p().func_74760_g(heat) < max_heat) {
116            stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) + 0.5F);
```

### 5. `AXE_BLOCK_HEAT`：1.5F → 0.5F
`ItemPlasmaAxe.java`（`func_179218_a`，破壞方塊）
```
113      if (!worldIn.field_72995_K && state.func_185887_b(worldIn, pos) != 0.0) {
114         if (stack.func_77942_o() && stack.func_77978_p().func_74764_b(heat) && stack.func_77978_p().func_74760_g(heat) < max_heat) {
115            stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) + 0.5F);
```

### 6. `COOL_PER_STEP`：0.5F → 0.2F
三個原版檔案的 `func_77663_a`（onUpdate）皆為每次降溫減 `0.2F`：

`ItemPlasmaSword.java`
```
73            stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) - 0.2F);
```
`ItemPlasmaAxe.java`
```
74               stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) - 0.2F);
```
`ItemPlasmaPickaxe.java`
```
73            stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) - 0.2F);
```

### 7. `COOL_INTERVAL_TICKS`：40 → 20
三個原版檔案的降溫條件皆為 `field_70173_aa % 20 == 0`（即 ticksExisted，對應移植後的 `Entity.tickCount`）：

`ItemPlasmaSword.java`
```
71         if (entity.field_70173_aa % 20 == 0 && stack.func_77978_p() != null && stack.func_77978_p().func_74764_b(heat)) {
```
`ItemPlasmaAxe.java`
```
72         if (entity.field_70173_aa % 20 == 0 && stack.func_77978_p() != null && stack.func_77978_p().func_74764_b(heat)) {
```
`ItemPlasmaPickaxe.java`
```
71         if (entity.field_70173_aa % 20 == 0 && stack.func_77978_p() != null && stack.func_77978_p().func_74764_b(heat)) {
```

## 已核對、無需修改的常數

| 常數 | 值 | 原版依據 |
|---|---|---|
| `PICKAXE_MAX_HEAT` | 20.0F | `ItemPlasmaPickaxe.java` 第 31 行 `max_heat = 20.0F` |
| `SWORD_HIT_HEAT` | 0.5F | `ItemPlasmaSword.java` 第 108 行 `+ 0.5F`（`func_77644_a`） |
| `PICKAXE_HIT_HEAT` | 1.5F | `ItemPlasmaPickaxe.java` 第 106 行 `+ 1.5F`（`func_77644_a`） |
| `AXE_HIT_HEAT` | 0.5F | `ItemPlasmaAxe.java` 第 106 行 `+ 0.5F`（`func_77644_a`） |

## 不確定之處

1. **`SWORD_BLOCK_HEAT` 與方塊破壞判斷的結構差異**：`ItemPlasmaSword.java` 的 `func_179218_a`（第 114–128 行）沒有 `!worldIn.field_72995_K` 檢查，而斧頭與鎬子有。這不影響加熱常數的數值，因此未修改，但若移植時需要與原版行為完全一致，應依原版保留此差異。
2. **降溫的觸發條件**：三個原版檔案的降溫都位於 `!world.field_72995_K && entity instanceof EntityPlayer` 之內（第 62 / 63 行附近），也就是只對玩家持有的物品生效。`PlasmaHeatRules.java` 的註解寫的是「在物品欄中」，兩者大致一致，但嚴格來說應為「被玩家的物品欄持有時」。這是註解文字的問題，本次未改動註解。
3. **以 `% 20` 對應 `COOL_INTERVAL_TICKS`**：原版是以 `ticksExisted % 20 == 0` 判斷，因此每 20 tick 降溫一次。此處假設移植後的 `Entity.tickCount` 與原版 `field_70173_aa` 語意相同（每 tick 加 1）。
4. **未執行驗證**：依題目要求，未編譯或執行測試，所有修正皆以閱讀原版程式碼比對完成。
