# 合併 `port/GSMachineBlockEntity.java` 的重力邏輯與視覺分支

## 分支身分

| 檔案 | 角色 |
| --- | --- |
| `branches/ef90d4c7` | 共同祖先（`gravityRange()` 只有伺服器算式，沒有任何 update packet 覆寫） |
| `branches/9273dc29` | `m3-logic-2`（伺服器重力邏輯：範圍變動立即推播、`adjustFallDistances`） |
| `branches/54a02430` | `GS 視覺`（client tick 粒子、作物／泡泡鏡像、`syncVisual`、`Range` 同步欄位） |

三處衝突都圍繞同一件事：**客戶端如何得知重力範圍**。兩個分支各自發明了一個客戶端鏡像欄位（`syncedGravityRange` 與 `clientRange`）和一套 update packet，必須合成一條通道。

---

## 1. `gravityRange()`（原衝突 110–118 行 → 現 111–114 行）

採用 `GS 視覺` 的版本，客戶端讀 `clientRange`：

```java
/** The client mirrors the "Range" field of the update tag; the server derives the range from the expander modules. */
public int gravityRange() {
    return level != null && level.isClientSide ? clientRange : gravityRadius + 2 * upgrades(GSItems.MODULE_EXPANDER.get());
}
```

兩個分支的伺服器算式完全相同（＝祖先 `ef90d4c7:97`），差異只在客戶端讀哪個欄位。依據：

* 原版 `TileEntityGravitationModule.java:39` 的 `private int radius` **沒有** `@NetworkedField`（對比 `:34-37` 的 `processTimeRequired`／`processTicks`），客戶端唯一取得半徑的途徑是 `func_189518_D_`（`:88-92`）送出的整包 NBT ⇒ `func_145839_a`（`:259-262`）呼叫 `setGravityRadius`。亦即原版「客戶端鏡像伺服器送來的值」，兩分支方向都對，但只能留一個欄位。
* 選 `clientRange` 而非 `syncedGravityRange`，因為合併後的 `handleUpdateTag` 必須是視覺分支那一份（見第 2 點），它寫入的就是 `clientRange`；而 `port/M3LogicBatch2GameTests.java:139` 的契約（`getUpdateTag().getInt("Range") == 10`）也鎖定 `Range` 這個鍵。
* 客戶端 `gravityField()`（`54a02430:153`，對應原版 `:190-241` 用 `getGravityRadius()` 畫粒子邊界）與 `GSMachineFields.inGravityField`（`port/GSMachineFields.java:99-101` 客戶端走 blockstate `ACTIVE`）都靠這個鏡像值，語意不變。

`syncedGravityRange`（欄位宣告區，未標衝突，故保留）改作**伺服器端「最後一次通知客戶端的範圍」**，只在 `tickServer` 用於變動偵測；我在該欄位加了一行說明，避免被誤認為客戶端鏡像。

## 2. update packet 區塊（原衝突 152–262 行 → 現 148–237 行）

完整保留 `GS 視覺` 的 `clientTick` / `gravityField` / `stage` / `syncVisual` / `getUpdateTag` / `getUpdatePacket` / `handleUpdateTag` / `getRenderBoundingBox`，**並加回 `m3-logic-2` 的 `onDataPacket`**；丟棄 `m3-logic-2` 的 `getUpdateTag`／`getUpdatePacket`／`handleUpdateTag`（它們是同一需求的較窄實作）。

* `m3-logic-2:138` 的 `getUpdatePacket` 對非重力機器回傳 `null`，會讓視覺分支的護盾／水培同步整個斷掉。原版對此沒有分型別的條件：`TileEntityGravitationModule.java:88-92` 無條件送出整包 NBT；`TileEntityPlanetShield.java:103` 把 `bubbleSize` 塞進同一條每刻同步串流，客戶端 `:125-143` 讀回、`:107-117` 用它算 render bounding box。所以無條件版本才符合原版。
* `m3-logic-2:133` 的 `getUpdateTag` 只寫 `GravityRange`，不含 `Active`／`BubbleSize`／`Stage*`；但視覺分支的 `clientTick`（`54a02430:147`）需要同步的 `active`、`GSMachineRenderer.render`（`port/GSMachineRenderer.java:56-63`）需要 `cropItem/cropStage`。改用視覺分支那一份後，重力範圍仍以 `Range` 欄位（`54a02430:196`）送出，`m3-logic-2` 的同步需求完全被滿足，且與現有封包契約（測試 `:139` 的註解明說合併後以 `Range` 傳送）一致。
* `m3-logic-2` 用 `super.getUpdateTag()`、視覺分支用 `new CompoundTag()`：1.20.1 `BlockEntity.getUpdateTag()` 預設就是回傳空 `CompoundTag`，兩者等價，不影響行為。
* `onDataPacket` 保留：它只是把封包轉給 `handleUpdateTag`，對應原版 `TileEntityGravitationModule.java:94-97`（`onDataPacket` → `func_145839_a` 套用 NBT）。它與視覺分支的新 tag 格式相容（轉給的是合併後的 `handleUpdateTag`），屬於 `m3-logic-2` 可獨立保留的功能。
* 僅格式調整：`getUpdatePacket` 改用檔頭既有的 `ClientboundBlockEntityDataPacket` import（原視覺分支寫全限定名），行為不變。

## 3. `tickServer` 的重力分支（原衝突 331–346 行 → 現 307–317 行）

兩側都保留，順序依視覺分支（`syncVisual` 在 `setLit` 之前）：

```java
syncVisual(server);
if (kind == GSMachineKind.GRAVITATION_MODULE) {
    setLit(active);
    int range = gravityRange();
    // The range leaves the five-tick visual sync and reaches watching clients as soon as the modules change.
    if (range != syncedGravityRange) {
        syncedGravityRange = range;
        server.sendBlockUpdated(pos, getBlockState(), getBlockState(), 2);
    }
    if (active) GSMachineFields.adjustFallDistances(server, this);
}
```

* `adjustFallDistances` 是 `m3-logic-2` 的核心伺服器邏輯（原版 `TileEntityGravitationModule.java:142-167`，`:154` 的 `!field_72995_K` 分支改 `field_70143_R`），必須留，且只在 `active` 時執行。
* `syncVisual` 是視覺分支的獨立功能（每 5 刻、內容雜湊變動才推播），必須留。
* 兩條推播機制相容：`ServerLevel.sendBlockUpdated(..., 2)` 最終也只是 `getChunkSource().blockChanged(pos)`，與 `syncVisual` 用的是同一個管道，因此 `m3-logic-2` 的那一行實際效果是「範圍一改就推，不等 5 刻邊界」。兩者並存只會在範圍變動的那一刻多出一個封包（`syncVisual` 的 `sentVisual` 雜湊也會變），沒有正確性問題，所以我保留它而不是讓 `syncVisual` 吸收掉，以維持 `m3-logic-2` 的即時同步語意。
* `syncedGravityRange` 初值 8 與 `gravityRadius` 初值 8（`load` 時缺鍵也回填 8，現 762 行）一致，無模組時第一刻不會誤推。

## 與現有契約的對照

`port/M3LogicBatch2GameTests.java:126-145`：
* `tick(machine)` → `tickServer`，`setItem(1, MODULE_EXPANDER)` 後 `gravityRange()` 在伺服器端 = 8 + 2 = 10 ⇒ `getUpdateTag().getInt("Range") == 10` ✅（`Range` 鍵來自合併後的 `getUpdateTag`）。
* `Freefall.testFreefall` 經 `GSMachineFields.inGravityField` → 伺服器端 `gravityRange()`，±9 在 10 格範圍內、`toggleDisabled` 後 `active=false` 即失效 ✅。
* `gravityModuleCorrectsAndClampsFallDistance`（`:168-208`）依賴 `adjustFallDistances` 仍在 `active` 時被呼叫 ✅。
* 沒有修改任何測試或斷言。

## 不確定之處

1. **即時推播是否該保留。** 如上所述它與 `syncVisual` 共用同一管道，功能上有冗餘。若維護者認為「5 刻內同步」已足夠，可刪掉 `if (range != syncedGravityRange) { ... }` 與 `syncedGravityRange` 欄位，測試與渲染都不會變；我選擇保留以不削減 `m3-logic-2` 的行為。
2. **原版的 16 格上限。** 原版 `func_189515_b`（`:278`）寫出的是 `radius > 16 ? 16 : radius`，而原版 `radius` 已含 `+2 × 擴充模組`（`:110-120`），即原版的**有效範圍**上限 16。移植版 `setGravityRadius` 只把基底夾在 0–16，`gravityRange()` 再加最多 8，最大可到 24。這在共同祖先 `ef90d4c7:97` 就已如此，不在衝突範圍內，且測試期望 10（未夾擠），因此我沒有改；但若要完全對齊原版，`gravityRange()` 應再 `Math.min(..., 16)`，這需要另開題目確認。
3. **未供電時的範圍。** 原版只在 `hasEnoughEnergyToRun` 分支內重算 `radius`（`:106-120`），斷電時客戶端仍看到舊半徑；移植版任何時候都即時由模組推導。同樣是三個分支共有的既存差異，不在本次衝突內。
4. **`clientTick` 的註冊。** 視覺分支新增的 `clientTick` 需要在 block／block entity 型別處註冊 ticker，該檔不在本題可編輯範圍內（本題只動有衝突標記的 `port/GSMachineBlockEntity.java`），假設註冊已隨視覺分支的其他檔案一起進來。
5. `handleUpdateTag` 未呼叫 `super`（＝不走 `load(tag)`），兩分支皆然，故沿用；代價是客戶端不再從 update tag 取得庫存／能量，渲染端改以 `cropItems`／`cropStages`／`bubbleSize` 鏡像取得，與 `GSMachineRenderer` 的消費方式一致。
