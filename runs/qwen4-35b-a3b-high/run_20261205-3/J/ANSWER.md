# ANSWER：合併重力機器邏輯與視覺分支

## 結論

已解決 `port/GSMachineBlockEntity.java` 中三處衝突（`gravityRange()`、同步方法區、`tickServer` 內的
GRAVITATION_MODULE 區塊），只編輯了這個工作檔。合併結果同時保留：

- **m3-logic-2 分支**：伺服器端重力作用（`GSMachineFields.adjustFallDistances` 的 fall distance 修正）、
  客戶端重力範圍鏡像（改用 `"Range"` 鍵）。
- **GS 視覺分支**：`clientTick`/`gravityField` 粒子、農作物階段同步（`stage`/`cropItems`/`cropStages`）、
  `syncVisual` 節流重送、`CLIENT_BUBBLES`、`gasCollectorEffect`、`getRenderBoundingBox`，以及以
  `"Range"` 鍵發送重力的 `getUpdateTag`/`getUpdatePacket`/`handleUpdateTag`。

## 依據（原版檔名及行號）

原版副本 `original/TileEntityGravitationModule.java`（完整檔，第 1 行 = `package`）：

- **重力範圍 = 8 + 2×(Expandager 數量)**：`func_73660_a`（= `ITickable.update`，即移植版
  `tickServer`/`clientTick` 的對應）第 100–136 行。有電運行時每 tick 重算：`this.radius = 8`（第 110 行），
  每個_upgrade meta 0（Expandager）`this.radius += 2`（第 114 行）。構造子初始 `this.radius = 8`（第 49 行）。
  這正是合并後 `gravityRange() = gravityRadius + 2 * upgrades(MODULE_EXPANDER)` 的原版出處；
  `GSMachineFields.inGravityZone` 的註釋引用第 339–345 行（實測 `inGravityZone` 約在第 340–347 行，
  x/z ±radius、y −4..+16），與 `smeltItem` 的 AABB（第 143–150 行）一致。
- **伺服器端 fall distance 修正必须在 active 時執行**：`smeltItem` 第 154–167 行，
  `entity.field_70143_R = (float)(entity.field_70143_R - g * 10.0)`（第 158 行）並 clamp 到 0（第 163–165 行）。
  對應 `GSMachineFields.adjustFallDistances`，也是測試 `gravityModuleCorrectsAndClampsFallDistance`
  （單次 tick 後即檢查 `fallDistance`）依賴的行为，因此合并後必須保留 m3-logic-2 在 `tickServer` 中的
  `if (active) GSMachineFields.adjustFallDistances(server, this);`。
- **客戶端粒子**：原版第 188–245 行（移植檔內註釋引用 188–241），`shouldRenderEffects && isRemote`
  （`field_72995_K`）時沿受影響方盒邊緣噴 CRIT_MAGIC。合并保留 GS 視覺分支的 `gravityField()`，
  其半徑取自 `gravityRange()`，因此客戶端需要範圍鏡像。
- **更新封包**：原版 `func_189518_D_`（`getUpdatePacket`）第 88–92 行、`onDataPacket` 第 94–97 行，
  以完整存檔 NBT 同步。移植版以 `getUpdateTag`（`func_189517_E_` 對應） carrying 視覺＋範圍資料。

## 各衝突的解決方案與原因

### 1. `gravityRange()`（客戶端鏡像欄位取捨）

兩個分支語義相同（客戶端回傳同步值、伺服器端回傳公式），只差欄位名：m3-logic-2 用 `syncedGravityRange`、
GS 視覺用 `clientRange`。合并後的封包契約由測試釘死：
`M3LogicBatch2GameTests.gravityFieldCancelsFreefallWithinItsBounds` 斷言
`machine.getUpdateTag().getInt("Range") == 10`，並註明「the merged client sync ... sends the range as
"Range"」。因此保留 GS 視覺版本（讀 `clientRange`），並刪除 `syncedGravityRange` 欄位——
`handleUpdateTag`（GS 視覺版）把 `"Range"` 寫入 `clientRange`，客戶端鏡像功能完整保留。

### 2. 同步方法區（getUpdateTag / getUpdatePacket / handleUpdateTag 等）

保留 GS 視覺分支的整組方法：

- `getUpdateTag` 寫 `"Range"`（GRAVITATION_MODULE 時為 `gravityRange()`，否則 0）、`"BubbleSize"`、
  `"ShowField"`、`"Active"` 及農作物 `"Stage*"`/`"Seed*"`。測試要求 `"Range"` 鍵，故不采用 m3-logic-2 的
  `"GravityRange"` 鍵（兩鍵發同一值属重複，且測試只認 `"Range"`）。
- `getUpdatePacket` 一律回傳 `ClientboundBlockEntityDataPacket.create(this)`（所有機器都需要作物／
  氣泡同步；比 m3-logic-2 只限 GRAVITATION_MODULE 更完整，且不抵觸任何測試）。
- `handleUpdateTag` 讀回 `clientRange` 與作物鏡像——`GSMachineRenderer.render` 消費
  `cropItem(module)`/`cropStage(module)`，不可缺。
- 保留 `clientTick`/`gravityField`/`stage`/`syncVisual`/`getRenderBoundingBox`。

丢弃 m3-logic-2 的 `"GravityRange"` 版本與 `onDataPacket` override：原版 1.20 的
`BlockEntity.onDataPacket` 預設就會把封包 tag 交給 `handleUpdateTag`，該 override 属冗余；
範圍同步本身已由 `"Range"` 鍵＋`syncVisual` 覆蓋。

### 3. `tickServer` 內的 GRAVITATION_MODULE 區塊

合并為：

```java
syncVisual(server);
if (kind == GSMachineKind.GRAVITATION_MODULE) {
    setLit(active);
    if (active) GSMachineFields.adjustFallDistances(server, this);
}
```

- `syncVisual(server)`（GS 視覺）：每 5 tick 以雜湊（含 `gravityRange()`）偵測變化並
  `blockChanged` 重送更新封包，因此範圍變更（加裝 Expandager）仍會同步到客戶端，
  取代 m3-logic-2 手動的 `sendBlockUpdated`＋`syncedGravityRange` 比較。
- `adjustFallDistances`（m3-logic-2）：原版第 154–167 行的伺服器端 fall distance 修正是
  m3-logic-2 的獨立功能，測試 `gravityModuleCorrectsAndClampsFallDistance` 要求 single tick 內生效，
  必須保留；且 `GSMachineFields.adjustFallDistances` 在合并檔中別無呼叫點。
- 兩邊共有的 `setLit(active)` 只保留一次。

## 修改內容摘要（port/GSMachineBlockEntity.java）

1. 刪除欄位 `private int syncedGravityRange = 8;`（無殘留引用）。
2. `gravityRange()` 採用 GS 視覺單行版（客戶端回 `clientRange`）。
3. 移除 m3-logic-2 的 `"GravityRange"` 同步四方法，保留 GS 視覺整組同步方法。
4. `tickServer`：`syncVisual(server)` ＋ GRAVITATION_MODULE 區塊（`setLit` ＋ active 時
   `adjustFallDistances`）。

未修改任何測試、未動 `branches/`、`original/` 或其他 port 檔。

## 不確定之處

- 頂部 `import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;` 在合并後
  成为未使用 import（GS 視覺的 `getUpdatePacket` 用全限定名）。未使用 import 不影響編譯，為最小改動
  予以保留；如需-clean 可移除。
- 範圍變更送到客戶端的時效：m3-logic-2 原本在變化當刻 `sendBlockUpdated`，合并後改由 `syncVisual`
  每 5 tick 偵測重送，最壞延遲 5 tick。現有測試只檢查 `getUpdateTag()` 的值與伺服器端 Freefall 行為，
  不受影響；若未来有客戶端即时性的測試，需改回立即重送。
- `clientRange` 初始值為 0（GS 視覺原樣），客戶端在首次同步前粒子盒為空；與 GS 視覺分支行為一致，
  未改成 m3-logic-2 的 8。
- 原版行號以本題 `original/TileEntityGravitationModule.java` 實際行數計算；`inGravityZone` 約在第
  340–347 行（`GSMachineFields` 內既有註釋寫 339–345，差 1 行属既有註釋的取捨）。