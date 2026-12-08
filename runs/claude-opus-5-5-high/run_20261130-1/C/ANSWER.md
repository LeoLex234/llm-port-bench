# ANSWER

## 原因
`PlasmaHeatRules.java` 中有 7 個常數與原版 1.12.2 反編譯類別（`ItemPlasmaSword.java`、`ItemPlasmaPickaxe.java`、`ItemPlasmaAxe.java`）不一致。依題目規定以原版為準，只修改數字；原版檔案未變動。

對照用的混淆名稱：`func_77644_a` = hitEntity → `hurtEnemy`，`func_179218_a` = onBlockDestroyed → `mineBlock`，`func_77663_a` = onUpdate → `inventoryTick`，`field_70173_aa` = ticksExisted → `Entity.tickCount`。

## 修改的常數（舊值 → 新值，附原版依據）

| 常數 | 舊值 | 新值 | 依據（原版檔名:行號） |
|---|---|---|---|
| `SWORD_MAX_HEAT` | 25.0F | **20.0F** | `ItemPlasmaSword.java:31` `private static float max_heat = 20.0F;` |
| `AXE_MAX_HEAT` | 20.0F | **50.0F** | `ItemPlasmaAxe.java:32` `private static float max_heat = 50.0F;` |
| `SWORD_BLOCK_HEAT` | 0.5F | **1.5F** | `ItemPlasmaSword.java:121`（位於 `func_179218_a` 內）`... func_74760_g(heat) + 1.5F` |
| `PICKAXE_BLOCK_HEAT` | 1.5F | **0.5F** | `ItemPlasmaPickaxe.java:116`（位於 `func_179218_a` 內）`... func_74760_g(heat) + 0.5F` |
| `AXE_BLOCK_HEAT` | 1.5F | **0.5F** | `ItemPlasmaAxe.java:115`（位於 `func_179218_a` 內）`... func_74760_g(heat) + 0.5F` |
| `COOL_PER_STEP` | 0.5F | **0.2F** | `ItemPlasmaSword.java:73`、`ItemPlasmaPickaxe.java:73`、`ItemPlasmaAxe.java:74`（位於 `func_77663_a` 內）`... func_74760_g(heat) - 0.2F` |
| `COOL_INTERVAL_TICKS` | 40 | **20** | `ItemPlasmaSword.java:71`、`ItemPlasmaPickaxe.java:71`、`ItemPlasmaAxe.java:72` `if (entity.field_70173_aa % 20 == 0 && ...)` |

## 檢查後確認正確、未修改的常數

| 常數 | 值 | 依據 |
|---|---|---|
| `PICKAXE_MAX_HEAT` | 20.0F | `ItemPlasmaPickaxe.java:31` `max_heat = 20.0F` |
| `SWORD_HIT_HEAT` | 0.5F | `ItemPlasmaSword.java:108`（位於 `func_77644_a` 內）`+ 0.5F` |
| `PICKAXE_HIT_HEAT` | 1.5F | `ItemPlasmaPickaxe.java:106`（位於 `func_77644_a` 內）`+ 1.5F` |
| `AXE_HIT_HEAT` | 0.5F | `ItemPlasmaAxe.java:106`（位於 `func_77644_a` 內）`+ 0.5F` |

## 不確定之處 / 備註
- 題目要求只改數字，所以只改了常數值。下列原版行為無法用這個常數檔表達，移植時要另外在程式邏輯中保留：
  - 加熱只在目前熱量 `< max_heat` 時發生（嚴格小於；例如 Sword:107/120），所以熱量可以超過上限一次（例如 19.9 + 1.5）。overheat 判斷用的是 `>= max_heat`（Sword:49、Pickaxe:49/129、Axe:50/129）。
  - 冷卻（Sword:72-78 等）：只在熱量 `> 0` 時減少 0.2，減完後若 `< 0` 就設為 0。冷卻只在伺服器端（`!world.field_72995_K`）、且持有者是 `EntityPlayer` 時進行（Sword:62）。這裡用的是持有者實體的 `ticksExisted`，不是物品本身的 tick。
  - 挖掘方塊：Sword 沒有檢查 `!worldIn.isRemote`（Sword:119），但 Pickaxe:114 和 Axe:113 有檢查。Sword 還有一個額外的提前返回條件 `damage == maxDamage - 1`（Sword:115）。
  - 原版的 `float` 減法 `- 0.2F` 會累積浮點誤差，移植時應同樣使用 `float` 運算才能一致。
- 依題目限制，沒有編譯或執行任何測試。
