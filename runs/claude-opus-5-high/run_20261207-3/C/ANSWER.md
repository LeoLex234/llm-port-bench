# ANSWER

## 做法

逐一把 `PlasmaHeatRules.java` 的每個常數對照三份原版反編譯檔（`ItemPlasmaSword.java`、
`ItemPlasmaPickaxe.java`、`ItemPlasmaAxe.java`）。對照用的混淆名稱：

| 混淆名稱 | 1.12.2 | 1.20.1 |
|---|---|---|
| `func_77644_a` | hitEntity | `hurtEnemy` |
| `func_179218_a` | onBlockDestroyed | `mineBlock` |
| `func_77663_a` | onUpdate | `inventoryTick` |
| `field_70173_aa` | ticksExisted | `Entity.tickCount` |

只改 `PlasmaHeatRules.java` 裡的數字，沒有動原版檔案，也沒有改變數名稱、型別或註解。

## 11 個常數的對照結果（7 個錯誤已修正）

| 常數 | 原本（錯） | 修正後 | 原版依據 |
|---|---|---|---|
| `SWORD_MAX_HEAT` | 25.0F | **20.0F** | ItemPlasmaSword.java:31 |
| `PICKAXE_MAX_HEAT` | 20.0F | 20.0F（本來就對） | ItemPlasmaPickaxe.java:31 |
| `AXE_MAX_HEAT` | 20.0F | **50.0F** | ItemPlasmaAxe.java:32 |
| `SWORD_HIT_HEAT` | 0.5F | 0.5F（本來就對） | ItemPlasmaSword.java:108 |
| `PICKAXE_HIT_HEAT` | 1.5F | 1.5F（本來就對） | ItemPlasmaPickaxe.java:106 |
| `AXE_HIT_HEAT` | 0.5F | 0.5F（本來就對） | ItemPlasmaAxe.java:106 |
| `SWORD_BLOCK_HEAT` | 0.5F | **1.5F** | ItemPlasmaSword.java:121 |
| `PICKAXE_BLOCK_HEAT` | 1.5F | **0.5F** | ItemPlasmaPickaxe.java:116 |
| `AXE_BLOCK_HEAT` | 1.5F | **0.5F** | ItemPlasmaAxe.java:115 |
| `COOL_PER_STEP` | 0.5F | **0.2F** | ItemPlasmaSword.java:73 / Pickaxe:73 / Axe:74 |
| `COOL_INTERVAL_TICKS` | 40 | **20** | ItemPlasmaSword.java:71 / Pickaxe:71 / Axe:72 |

## 逐項依據（原版行）

### 1. `SWORD_MAX_HEAT` 25.0F → 20.0F

`ItemPlasmaSword.java:31`

```
31 |    private static float max_heat = 20.0F;
```

劍的過熱門檻是 20.0F，不是 25.0F。該欄位即 `heat >= max_heat` 判定過熱的值
（同檔 49 行的 property getter、107/120 行的 `< max_heat` 都引用它）。

### 2. `PICKAXE_MAX_HEAT` 20.0F（不需修改）

`ItemPlasmaPickaxe.java:31`

```
31 |    private static float max_heat = 20.0F;
```

與題目所述「鎬的過熱上限已經移植好、可當數值格式範例」一致，故保持不動。

### 3. `AXE_MAX_HEAT` 20.0F → 50.0F

`ItemPlasmaAxe.java:32`

```
32 |    private static float max_heat = 50.0F;
```

斧的門檻明顯高於劍與鎬（50.0F）。這不是「三把工具應該一致比較合理」可以覆蓋的，
原版就是不一致的值。

### 4. `SWORD_HIT_HEAT` 0.5F（不需修改）

`ItemPlasmaSword.java:101`（`func_77644_a` = hitEntity）起的方法內：

```
108 |          stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) + 0.5F);
```

### 5. `PICKAXE_HIT_HEAT` 1.5F（不需修改）

`ItemPlasmaPickaxe.java:99`（hitEntity）起的方法內：

```
106 |          stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) + 1.5F);
```

### 6. `AXE_HIT_HEAT` 0.5F（不需修改）

`ItemPlasmaAxe.java:99`（hitEntity）起的方法內：

```
106 |          stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) + 0.5F);
```

### 7. `SWORD_BLOCK_HEAT` 0.5F → 1.5F

`ItemPlasmaSword.java:114`（`func_179218_a` = onBlockDestroyed）起的方法內：

```
114 |    public boolean func_179218_a(ItemStack stack, World worldIn, IBlockState state, BlockPos pos, EntityLivingBase entityLiving) {
119 |       if (state.func_185887_b(worldIn, pos) != 0.0) {
121 |             stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) + 1.5F);
```

### 8. `PICKAXE_BLOCK_HEAT` 1.5F → 0.5F

`ItemPlasmaPickaxe.java:113`（onBlockDestroyed）起的方法內：

```
113 |    public boolean func_179218_a(ItemStack stack, World worldIn, IBlockState state, BlockPos pos, EntityLivingBase entityLiving) {
114 |       if (!worldIn.field_72995_K && state.func_185887_b(worldIn, pos) != 0.0) {
116 |             stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) + 0.5F);
```

第 7、8 項是關鍵：移植檔把劍與鎬的「破壞方塊」熱量**對調**了。原版的模式是劍打怪便宜
（0.5）、挖方塊貴（1.5）；鎬剛好相反，打怪貴（1.5）、挖方塊便宜（0.5）。這和兩者的耐久
消耗方向一致（劍 hitEntity 扣 1 / onBlockDestroyed 扣 2，見 Sword:106、Sword:124；鎬
hitEntity 扣 2 / onBlockDestroyed 扣 1，見 Pickaxe:104、Pickaxe:119），可以互相佐證。

### 9. `AXE_BLOCK_HEAT` 1.5F → 0.5F

`ItemPlasmaAxe.java:112`（onBlockDestroyed）起的方法內：

```
112 |    public boolean func_179218_a(ItemStack stack, World worldIn, IBlockState state, BlockPos pos, EntityLivingBase entityLiving) {
113 |       if (!worldIn.field_72995_K && state.func_185887_b(worldIn, pos) != 0.0) {
115 |             stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) + 0.5F);
```

### 10. `COOL_PER_STEP` 0.5F → 0.2F

三份原版的 `func_77663_a`（onUpdate）完全相同，每次降溫減 0.2F：

`ItemPlasmaSword.java`

```
 72 |             if (stack.func_77978_p().func_74760_g(heat) > 0.0F) {
 73 |                stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) - 0.2F);
 74 |             }
```

同樣的 `- 0.2F` 在 `ItemPlasmaPickaxe.java:73` 與 `ItemPlasmaAxe.java:74`。

### 11. `COOL_INTERVAL_TICKS` 40 → 20

降溫的週期是 `ticksExisted % 20 == 0`，即每 20 tick 一次，不是 40：

`ItemPlasmaSword.java`

```
 71 |          if (entity.field_70173_aa % 20 == 0 && stack.func_77978_p() != null && stack.func_77978_p().func_74764_b(heat)) {
```

同樣的 `% 20 == 0` 在 `ItemPlasmaPickaxe.java:71` 與 `ItemPlasmaAxe.java:72`。
1.20.1 對應為 `inventoryTick` 內的 `entity.tickCount % 20 == 0`。

## 修改內容

只有 `PlasmaHeatRules.java` 被修改，且只改數字字面值（7 處）：

```java
public static final float SWORD_MAX_HEAT = 20.0F;      // was 25.0F
public static final float PICKAXE_MAX_HEAT = 20.0F;    // unchanged
public static final float AXE_MAX_HEAT = 50.0F;        // was 20.0F

public static final float SWORD_HIT_HEAT = 0.5F;       // unchanged
public static final float PICKAXE_HIT_HEAT = 1.5F;     // unchanged
public static final float AXE_HIT_HEAT = 0.5F;         // unchanged

public static final float SWORD_BLOCK_HEAT = 1.5F;     // was 0.5F
public static final float PICKAXE_BLOCK_HEAT = 0.5F;   // was 1.5F
public static final float AXE_BLOCK_HEAT = 0.5F;       // was 1.5F

public static final float COOL_PER_STEP = 0.2F;        // was 0.5F
public static final int COOL_INTERVAL_TICKS = 20;      // was 40
```

三份原版檔案未被修改。沒有執行任何指令、沒有編譯、沒有跑測試。

## 不確定之處

1. **註解措辭與原版行為的落差（未改，因為題目限定只改數字）**

   - 第 17 行註解寫「breaks a block with non-zero hardness」。鎬與斧的原版條件是
     `!worldIn.isRemote && hardness != 0`（Pickaxe:114、Axe:113），劍卻**沒有**
     `!isRemote` 檢查（Sword:119），只檢查硬度。也就是劍在 client side 也會加熱。
     這是三者真正的差異，但不是數字，所以我沒有動。若之後移植要完全對齊原版，
     `mineBlock` 的 side 檢查必須照各工具分別處理，不能統一。
   - 第 22 行註解說「Heat removed every COOL_INTERVAL_TICKS while the item is in an
     inventory」。原版的條件還包含 `!world.isRemote && entity instanceof EntityPlayer`
     （三檔皆為 onUpdate 第 62/62/63 行），且降溫後有 clamp 到 0（Sword:76-78）。
     註解沒有涵蓋，但同樣不是數字。

2. **`COOL_PER_STEP` / `COOL_INTERVAL_TICKS` 是三把工具共用的單一常數。** 三份原版的
   onUpdate 數值恰好一致（0.2F / 20 tick），所以用單一常數表示沒有資訊損失。若日後某把
   工具的原版數值改變，這兩個常數就得拆成三組。

3. **`max_heat` 在原版是 `private static float`（非 final）**，理論上可被其他程式碼改寫；
   我在三份檔案裡搜尋過，只有建構子的 property getter 與 hitEntity / onBlockDestroyed /
   `func_150893_a` 讀取它，沒有任何寫入點。但這三份是摘錄副本，不排除完整 repo 裡有別處
   （例如設定檔載入）會覆寫，那時 `static final` 的移植就不等價。

4. **「every wrong constant」的判定範圍**：我只比對了 `PlasmaHeatRules.java` 現有的 11 個
   常數。原版還有其他數字未被這份檔案涵蓋（耐久消耗 1/2、`func_77952_i() >= func_77958_k() - 10`
   的補充電池門檻、斧對木/草/葉的 30.0F 挖掘速度、tooltip 的 250 寬度）。題目說「只改數字」
   而非「補齊常數」，所以我沒有新增欄位。
