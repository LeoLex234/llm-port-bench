# ANSWER.md

## 修改總覽

在 `PlasmaHeatRules.java` 中，共有 7 個數值常數與 1.12.2 原版反編譯代碼不符，已全數修正；其餘 4 個常數數值原本即正確無誤。

| 常數名稱 | 修改前 | 修改後 | 原版檔名及行號依據 | 說明 |
| :--- | :--- | :--- | :--- | :--- |
| `SWORD_MAX_HEAT` | `25.0F` | `20.0F` | `ItemPlasmaSword.java:31` | `private static float max_heat = 20.0F;` |
| `AXE_MAX_HEAT` | `20.0F` | `50.0F` | `ItemPlasmaAxe.java:32` | `private static float max_heat = 50.0F;` |
| `SWORD_BLOCK_HEAT` | `0.5F` | `1.5F` | `ItemPlasmaSword.java:121` | `stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) + 1.5F);` |
| `PICKAXE_BLOCK_HEAT` | `1.5F` | `0.5F` | `ItemPlasmaPickaxe.java:116` | `stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) + 0.5F);` |
| `AXE_BLOCK_HEAT` | `1.5F` | `0.5F` | `ItemPlasmaAxe.java:115` | `stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) + 0.5F);` |
| `COOL_PER_STEP` | `0.5F` | `0.2F` | `ItemPlasmaSword.java:73`<br>`ItemPlasmaPickaxe.java:73`<br>`ItemPlasmaAxe.java:74` | 各工具背包更新時每次降溫 `0.2F`：`- 0.2F` |
| `COOL_INTERVAL_TICKS` | `40` | `20` | `ItemPlasmaSword.java:71`<br>`ItemPlasmaPickaxe.java:71`<br>`ItemPlasmaAxe.java:72` | 降溫冷卻間隔為每 20 ticks（`entity.field_70173_aa % 20 == 0`） |

---

## 原因與依據（原版檔名及行號）

### 1. 過熱上限 (Max Heat)
- **`SWORD_MAX_HEAT`**:
  - 原版檔案：`ItemPlasmaSword.java` 第 31 行
  - 依據程式碼：`private static float max_heat = 20.0F;`
  - 說明：原本寫為 `25.0F`，原版為 `20.0F`。
- **`PICKAXE_MAX_HEAT`**:
  - 原版檔案：`ItemPlasmaPickaxe.java` 第 31 行
  - 依據程式碼：`private static float max_heat = 20.0F;`
  - 說明：原本即為 `20.0F`，維持不變。
- **`AXE_MAX_HEAT`**:
  - 原版檔案：`ItemPlasmaAxe.java` 第 32 行
  - 依據程式碼：`private static float max_heat = 50.0F;`
  - 說明：原本誤寫為 `20.0F`，原版為 `50.0F`。

### 2. 攻擊實體產熱 (Hit Heat, `func_77644_a`)
- **`SWORD_HIT_HEAT`**:
  - 原版檔案：`ItemPlasmaSword.java` 第 108 行
  - 依據程式碼：`stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) + 0.5F);`
  - 說明：原本即為 `0.5F`，維持不變。
- **`PICKAXE_HIT_HEAT`**:
  - 原版檔案：`ItemPlasmaPickaxe.java` 第 106 行
  - 依據程式碼：`stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) + 1.5F);`
  - 說明：原本即為 `1.5F`，維持不變。
- **`AXE_HIT_HEAT`**:
  - 原版檔案：`ItemPlasmaAxe.java` 第 107 行
  - 依據程式碼：`stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) + 0.5F);`
  - 說明：原本即為 `0.5F`，維持不變。

### 3. 破壞方塊產熱 (Block Heat, `func_179218_a`)
- **`SWORD_BLOCK_HEAT`**:
  - 原版檔案：`ItemPlasmaSword.java` 第 121 行
  - 依據程式碼：`stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) + 1.5F);`
  - 說明：原版當方塊硬度不為 0 時增加 `1.5F`，原本誤設為 `0.5F`，修正為 `1.5F`。
- **`PICKAXE_BLOCK_HEAT`**:
  - 原版檔案：`ItemPlasmaPickaxe.java` 第 116 行
  - 依據程式碼：`stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) + 0.5F);`
  - 說明：原版當方塊硬度不為 0 時增加 `0.5F`，原本誤設為 `1.5F`，修正為 `0.5F`。
- **`AXE_BLOCK_HEAT`**:
  - 原版檔案：`ItemPlasmaAxe.java` 第 115 行
  - 依據程式碼：`stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) + 0.5F);`
  - 說明：原版當方塊硬度不為 0 時增加 `0.5F`，原本誤設為 `1.5F`，修正為 `0.5F`。

### 4. 背包冷卻 (Cooling, `func_77663_a`)
- **`COOL_PER_STEP`**:
  - 原版檔案：
    - `ItemPlasmaSword.java` 第 73 行：`stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) - 0.2F);`
    - `ItemPlasmaPickaxe.java` 第 73 行：`stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) - 0.2F);`
    - `ItemPlasmaAxe.java` 第 74 行：`stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) - 0.2F);`
  - 說明：所有三個工具在降溫步進時皆減少 `0.2F`，原本誤設為 `0.5F`，修正為 `0.2F`。
- **`COOL_INTERVAL_TICKS`**:
  - 原版檔案：
    - `ItemPlasmaSword.java` 第 71 行：`if (entity.field_70173_aa % 20 == 0 && ...)`
    - `ItemPlasmaPickaxe.java` 第 71 行：`if (entity.field_70173_aa % 20 == 0 && ...)`
    - `ItemPlasmaAxe.java` 第 72 行：`if (entity.field_70173_aa % 20 == 0 && ...)`
  - 說明：`field_70173_aa` 為 `ticksExisted`，每 20 ticks 觸發一次降溫（`% 20 == 0`）。原本誤設為 `40`，修正為 `20`。

---

## 修改內容

在 `PlasmaHeatRules.java` 中僅變更數值，未修改結構與註解：

```diff
--- a/PlasmaHeatRules.java
+++ b/PlasmaHeatRules.java
@@ -5,21 +5,21 @@
     private PlasmaHeatRules() { }
 
     // Heat at which each tool counts as overheated.
-    public static final float SWORD_MAX_HEAT = 25.0F;
+    public static final float SWORD_MAX_HEAT = 20.0F;
     public static final float PICKAXE_MAX_HEAT = 20.0F;
-    public static final float AXE_MAX_HEAT = 20.0F;
+    public static final float AXE_MAX_HEAT = 50.0F;
 
     // Heat added when the tool hits an entity.
     public static final float SWORD_HIT_HEAT = 0.5F;
     public static final float PICKAXE_HIT_HEAT = 1.5F;
     public static final float AXE_HIT_HEAT = 0.5F;
 
     // Heat added when the tool breaks a block with non-zero hardness.
-    public static final float SWORD_BLOCK_HEAT = 0.5F;
-    public static final float PICKAXE_BLOCK_HEAT = 1.5F;
-    public static final float AXE_BLOCK_HEAT = 1.5F;
+    public static final float SWORD_BLOCK_HEAT = 1.5F;
+    public static final float PICKAXE_BLOCK_HEAT = 0.5F;
+    public static final float AXE_BLOCK_HEAT = 0.5F;
 
     // Heat removed every COOL_INTERVAL_TICKS while the item is in an inventory.
-    public static final float COOL_PER_STEP = 0.5F;
-    public static final int COOL_INTERVAL_TICKS = 40;
+    public static final float COOL_PER_STEP = 0.2F;
+    public static final int COOL_INTERVAL_TICKS = 20;
 }
```

---

## 不確定之處

無不確定之處。所有 11 個常數在原版 1.12.2 反編譯程式碼（`ItemPlasmaSword.java`、`ItemPlasmaPickaxe.java`、`ItemPlasmaAxe.java`）中皆有明確且具體的對應數值與行號。
