# ANSWER

## 結論速覽

`PlasmaHeatRules.java` 有 7 個常數與 1.12.2 原版反編譯檔案不符，已全部修正（只改數字，未動結構、註解或其他檔案）。
三個 `ItemPlasma*.java` 原始檔未做任何修改。

| 常數 | 原本（錯誤） | 修正後 | 依據 |
| --- | --- | --- | --- |
| `SWORD_MAX_HEAT` | `25.0F` | `20.0F` | `ItemPlasmaSword.java:31` |
| `AXE_MAX_HEAT` | `20.0F` | `50.0F` | `ItemPlasmaAxe.java:32` |
| `SWORD_BLOCK_HEAT` | `0.5F` | `1.5F` | `ItemPlasmaSword.java:121` |
| `PICKAXE_BLOCK_HEAT` | `1.5F` | `0.5F` | `ItemPlasmaPickaxe.java:116` |
| `AXE_BLOCK_HEAT` | `1.5F` | `0.5F` | `ItemPlasmaAxe.java:115` |
| `COOL_PER_STEP` | `0.5F` | `0.2F` | `ItemPlasmaSword.java:73` |
| `COOL_INTERVAL_TICKS` | `40` | `20` | `ItemPlasmaSword.java:71` |

經核對已與原版一致、因此未變動：`PICKAXE_MAX_HEAT = 20.0F`（`ItemPlasmaPickaxe.java:31`）、
`SWORD_HIT_HEAT = 0.5F`（`ItemPlasmaSword.java:108`）、`PICKAXE_HIT_HEAT = 1.5F`（`ItemPlasmaPickaxe.java:106`）、
`AXE_HIT_HEAT = 0.5F`（`ItemPlasmaAxe.java:106`）。

## 對照總表（原版事實）

| 工具 | max_heat（過熱上限） | 攻擊生物加熱 | 破壞方塊加熱 | 冷卻 |
| --- | --- | --- | --- | --- |
| Sword | 20.0F | +0.5F | +1.5F | 每 20 tick −0.2F |
| Pickaxe | 20.0F | +1.5F | +0.5F | 每 20 tick −0.2F |
| Axe | 50.0F | +0.5F | +0.5F | 每 20 tick −0.2F |

重點：Sword 與 Pickaxe 的「攻擊 / 挖掘」加熱值恰好互換，斧頭則兩者都是 0.5F；這是本次錯誤的主要來源。

## 逐項依據（原版檔名 + 行號）

行號為本資料夾內反編譯檔案在磁碟上的實際行號。對照表：`func_77644_a` = hitEntity、
`func_179218_a` = onBlockDestroyed、`func_77663_a` = onUpdate、`field_70173_aa` = ticksExisted、
`func_77978_p().func_74760_g(heat)` = 讀取 NBT 的 `plasma_heat`。

### 1. `SWORD_MAX_HEAT`：25.0F → 20.0F
`ItemPlasmaSword.java:31`
```java
private static float max_heat = 20.0F;
```
使用處同樣指向這個欄位：`ItemPlasmaSword.java:49`（`>= ItemPlasmaSword.max_heat`，判定過熱）、
`ItemPlasmaSword.java:107` 與 `:120`（`< max_heat`，加熱閥門）。
因此「過熱上限」是 20.0F，與題目已正確移植的 `PICKAXE_MAX_HEAT = 20.0F` 格式一致。
25.0F 在三個原版檔案中完全不存在（250 是 tooltip 的換行寬度 `GCCoreUtil.translate(...)` 參數，與熱量無關）。

### 2. `AXE_MAX_HEAT`：20.0F → 50.0F
`ItemPlasmaAxe.java:32`
```java
private static float max_heat = 50.0F;
```
使用處：`ItemPlasmaAxe.java:50`（`>= ItemPlasmaAxe.max_heat`）、`:105`、`:114`、`:129`。
斧頭的過熱上限明顯高於劍與鎬；20.0F 是把 Sword/Pickaxe 的值誤套到斧頭。

### 3. `SWORD_BLOCK_HEAT`：0.5F → 1.5F
位於 `ItemPlasmaSword.java:114` 的 `func_179218_a`（onBlockDestroyed）內、硬度非零分支中，`ItemPlasmaSword.java:121`：
```java
stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) + 1.5F);
```
上一行 `ItemPlasmaSword.java:119` 是 `if (state.func_185887_b(worldIn, pos) != 0.0)`，
正好對應 `*_BLOCK_HEAT` 註解所說的「硬度非零的方塊」。
0.5F 是 Sword「攻擊生物」的值（`ItemPlasmaSword.java:108`），被誤放到挖掘欄位。

### 4. `PICKAXE_BLOCK_HEAT`：1.5F → 0.5F
位於 `ItemPlasmaPickaxe.java:113` 的 `func_179218_a` 內，`ItemPlasmaPickaxe.java:116`：
```java
stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) + 0.5F);
```
1.5F 是 Pickaxe「攻擊生物」的值（`ItemPlasmaPickaxe.java:106`）。

### 5. `AXE_BLOCK_HEAT`：1.5F → 0.5F
位於 `ItemPlasmaAxe.java:112` 的 `func_179218_a` 內，`ItemPlasmaAxe.java:115`：
```java
stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) + 0.5F);
```
斧頭攻擊與挖掘都是 0.5F；1.5F 在 `ItemPlasmaAxe.java` 中根本沒有出現。

### 6. `COOL_PER_STEP`：0.5F → 0.2F
`ItemPlasmaSword.java:73`（`func_77663_a` 內）：
```java
stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) - 0.2F);
```
三件套完全相同：`ItemPlasmaPickaxe.java:73`、`ItemPlasmaAxe.java:74` 皆為 `- 0.2F`，
因此 `PlasmaHeatRules` 用單一常數表達在數值上是成立的。

### 7. `COOL_INTERVAL_TICKS`：40 → 20
`ItemPlasmaSword.java:71`（`func_77663_a` 內）：
```java
if (entity.field_70173_aa % 20 == 0 && stack.func_77978_p() != null && stack.func_77978_p().func_74764_b(heat)) {
```
`ticksExisted % 20 == 0` 代表每 20 tick 冷卻一次；`ItemPlasmaPickaxe.java:71`、`ItemPlasmaAxe.java:72` 同為 `% 20`。
40 在三個原版檔案中沒有對應。

## 修改內容

- 只修改 `PlasmaHeatRules.java` 上表 7 個常數的數值；維持既有格式（`float` 帶 `F` 後綴、`int` 不帶後綴），
  與題目已移植的 `PICKAXE_MAX_HEAT = 20.0F` 一致。
- 未改動 `ItemPlasmaSword.java`、`ItemPlasmaPickaxe.java`、`ItemPlasmaAxe.java`。
- 未改動 `PlasmaHeatRules.java` 的類別結構、可見性與註解。
- 未編譯、未執行 Gradle／Java／測試或遊戲（依題目限制）。

## 不確定之處

1. `COOL_PER_STEP` / `COOL_INTERVAL_TICKS` 在 `PlasmaHeatRules` 中是分開的共用常數，但原版是三個類別各自的實作。
   三者數值恰好相同，故就「值」而言沒有問題；若將來只調整其中一把工具的冷卻速率，這個共用表達方式會不夠，
   需要拆成 per-tool 常數（本題只允許改數字，故未動結構）。
2. 原版的 `max_heat` 是 `private static`（非 `final`）欄位，理論上可被其他程式碼改寫；此處 `public static final`
   表達的是反編譯當下的初始值。若移植目標需要執行期可變，修飾詞需另行決定。
3. `ItemPlasmaAxe.java:129`–`:134` 對不符合 `Material.field_151575_d` / `field_151585_k` / `field_151582_l`
   的材料回傳固定挖掘速度 `30.0F`；`PlasmaHeatRules` 沒有對應常數，不屬於本題「錯誤常數」範圍，未處理。
4. Sword 的 `func_179218_a` 多了一道耐久檢查（`ItemPlasmaSword.java:115`：`func_77952_i() == func_77958_k() - 1`），
   Pickaxe/Axe 沒有；屬行為差異而非熱量常數，`PlasmaHeatRules` 也無對應欄位，未處理。
5. 本題提供的反編譯檔案沒有「原始行號 |」的左欄格式，因此直接引用檔案在磁碟上的行號。