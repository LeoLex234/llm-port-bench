# ANSWER：合併重力機器邏輯與視覺分支

## 結論

`port/GSMachineBlockEntity.java` 的三處衝突已全部解決，衝突標記已清除，檔案其餘部分未動。
合併結果＝「GS 視覺」分支的完整內容 ＋「m3-logic-2」分支的兩項獨立功能：
`GSMachineFields.adjustFallDistances(...)` 的伺服器端墜落距離修正，以及 `meteorRecovery()` → `hasStabiliser()` 的更名（`GSMachineFields.java:101、182` 都在呼叫 `hasStabiliser()`）。

## 分支判讀

用 `git diff --no-index` 比對 `branches/` 三份檔案後確認：

- `branches/ef90d4c7/GSMachineBlockEntity.java`＝共同祖先（644 行，對兩邊差異都最小）。
- `branches/9273dc29/GSMachineBlockEntity.java`＝`m3-logic-2`（重力機器邏輯）。
- `branches/54a02430/GSMachineBlockEntity.java`＝`GS 視覺`。

`m3-logic-2` 相對祖先只改了：新增 `syncedGravityRange` 欄位、讓 `gravityRange()` 在客戶端讀它、新增
`getUpdateTag`/`getUpdatePacket`/`handleUpdateTag`/`onDataPacket`（鍵名 `"GravityRange"`）、在 `tickServer`
比對範圍後呼叫 `server.sendBlockUpdated(...)` 並在 active 時呼叫 `GSMachineFields.adjustFallDistances`、
把 `meteorRecovery()` 更名為 `hasStabiliser()`。

`GS 視覺` 相對祖先只改了：新增客戶端視覺欄位（`cropItems`/`cropStages`/`sentVisual`/`clientRange`）與
`CLIENT_BUBBLES`/`gasCollectorEffect`、`clientTick`/`gravityField` 粒子、`stage`/`syncVisual` 週期推送、
視覺用 `getUpdateTag`/`getUpdatePacket`/`handleUpdateTag`（鍵名 `"Range"` → `clientRange`）、
`getRenderBoundingBox`，以及 `gravityRange()` 在客戶端讀 `clientRange`。

也就是說，「重力範圍的客戶端同步」是兩邊重疊、必須擇一的部分；「伺服器端墜落距離修正」與
「客戶端視覺」才是各自獨立、必須都保留的功能。

## 衝突 1：`gravityRange()`

決定（`port/GSMachineBlockEntity.java:108`）：

    public int gravityRange() { return level != null && level.isClientSide ? clientRange : gravityRadius + 2 * upgrades(GSItems.MODULE_EXPANDER.get()); }

並一併刪除已沒有任何讀寫點的 `private int syncedGravityRange = 8;`。

依據：

- 整合契約 `port/M3LogicBatch2GameTests.java:139` 斷言 `machine.getUpdateTag().getInt("Range") == 10`，
  同列註解明說合併後的 `getUpdateTag` 用 `"Range"` 這個鍵。既有 `handleUpdateTag`（:212）把 `"Range"`
  讀進 `clientRange`（:216），所以客戶端必須讀 `clientRange` 才拿得到值。若沿用 `syncedGravityRange`，
  它唯一的寫入端（`m3-logic-2` 的 `handleUpdateTag`）已被取代，客戶端會永遠停在初始值 8。
- 客戶端半徑直接影響視覺與場域判斷：`gravityField()` 用 `gravityRange()` 畫粒子盒（:152-170），
  對應原版 `TileEntityGravitationModule.java:188-244`（原版在 :190、:217 用 `getGravityRadius()`）；
  `GSMachineFields.inGravityField` 也用 `field.gravityRange()`（`port/GSMachineFields.java:100`）。
  半徑錯成 8 就會與伺服器不一致。
- 伺服器端公式維持 `gravityRadius + 2 * upgrades(MODULE_EXPANDER)`，對應原版
  `TileEntityGravitationModule.java:110-120`：每次 tick 把 `radius` 重設為 8（:110），插槽 1-4 中每個
  meta 0 的升級模組 `+2`（:113-115）；:308-310 的 `getGravityRadius()` 直接回傳 `radius`。
  測試期望的 8 + 2×1 = 10 也對得上。

## 衝突 2：同步／封包方法區

決定：保留 `GS 視覺` 的整塊（`clientTick`、`gravityField`、`stage`、`syncVisual`、`getUpdateTag`、
`getUpdatePacket`、`handleUpdateTag`、`getRenderBoundingBox`），捨棄 `m3-logic-2` 的四個方法。

依據：

- 兩邊都定義了同名的 `getUpdateTag`/`getUpdatePacket`/`handleUpdateTag`，Java 不允許並存，只能留一個實作。
- 留視覺分支的理由：它的 `getUpdateTag`（:191-206）是視覺需求的超集（`BubbleSize`、`ShowField`、`Active`、
  `Range`、每個模組的 `Stage*`/`Seed*`），而 `Range` 正是契約要的鍵；`m3-logic-2` 只額外送一個
  `"GravityRange"`，鍵名與既有客戶端更新封包不相容。
- 原版本來就是「整份 tile 資料」而非單一金鑰：`TileEntityGravitationModule.java:88-92` 的
  `func_189518_D_`（`getUpdatePacket`）用 `func_189515_b` 寫完整 NBT，:94-97 的 `onDataPacket` 再整份讀回；
  `TileEntityPlanetShield.java` 的 `readExtraNetworkedData` 也在 `field_72995_K`（原始行號 126）下只在
  客戶端讀 `bubbleSize`（原始行號 142）。視覺分支「用戶端只收視覺欄位」的做法與這個模式一致。
- `m3-logic-2` 的 `getUpdatePacket` 對非 `GRAVITATION_MODULE` 回傳 `null`，會切斷水耕農場等需要
  `cropItem`/`cropStage` 的用戶端同步（`port/GSMachineRenderer.java:57-58` 正在消費）；
  視覺分支對所有 kind 都回傳封包（:208-210）。
- `m3-logic-2` 的 `onDataPacket` 只是把 `packet.getTag()` 交給 `handleUpdateTag`，這正是
  `BlockEntity.onDataPacket` 的預設行為，移除不損失任何功能。
- 順帶移除因此變成未使用的 `import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;`
  （該 import 是 `m3-logic-2` 帶進來的；視覺分支用的是全限定名稱）。

## 衝突 3：`tickServer` 的重力機器區段

決定（`port/GSMachineBlockEntity.java:297-302`）：

    active = ready && !disabled && powered;
    syncVisual(server);
    if (kind == GSMachineKind.GRAVITATION_MODULE) {
        setLit(active);
        if (active) GSMachineFields.adjustFallDistances(server, this);
    }

依據：

- `syncVisual(server)`（:297）是 `GS 視覺` 的獨立功能：每 5 tick 用 hash（含 `bubbleSize`、`showField`、
  `active`、`disabled`、`gravityRange()`，農場再加階段）決定是否推送（:180-189）。原版對應
  「視覺效果依開關更新」的 `shouldRenderEffects`／`setEffectsVisible`
  （`TileEntityGravitationModule.java:44、294-302`）與 :188 的 `field_72995_K` 判斷。
- `GSMachineFields.adjustFallDistances(server, this)`（:300）是 `m3-logic-2` 的獨立功能，原版依據
  `TileEntityGravitationModule.java:151-167`：只在 `!field_72995_K`（:154）的伺服器分支修正
  `field_70143_R`（:158，量為 `g * 10.0`），並在 :163-165 clamp 到 0；整合測試
  `gravityModuleCorrectsAndClampsFallDistance`（`port/M3LogicBatch2GameTests.java:167-217`）會驗證。
- `setLit(active)` 兩邊都有，只保留一次。
- 捨棄 `m3-logic-2` 的 `if (range != syncedGravityRange) { ...; server.sendBlockUpdated(...); }`：
  「範圍變了就通知用戶端」這件事 `GS 視覺` 已經用 `syncVisual` 做了，而且它的 hash 就把 `gravityRange()`
  算進去（:182），範圍改變會在 5 tick 內推送；留兩套會重複發送。原版也沒有「範圍變更就立刻重送封包」
  的機制——原版只在 :100-136 的 tick 內重算 `radius`，封包推送是 :88-97 被觸發時才發生。

## 修改清單

只修改 `port/GSMachineBlockEntity.java`：

1. 刪除 `private int syncedGravityRange = 8;`（合併後無讀寫點）。
2. 刪除未使用的 `import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;`。
3. 衝突 1 → 單一 `gravityRange()`，客戶端讀 `clientRange`。
4. 衝突 2 → 保留視覺分支整塊，移除 `m3-logic-2` 的四個封包方法。
5. 衝突 3 → `syncVisual(server)` ＋ `setLit(active)` ＋ `adjustFallDistances`。

`branches/`、`original/`、`port/GSMachineFields.java`、`port/GSMachineRenderer.java`、
`port/M3LogicBatch2GameTests.java` 均未修改，測試斷言未放寬。

## 靜態驗證（未編譯）

- `Select-String '^(<<<<<<<|=======|>>>>>>>|\|\|\|\|\|\|\|)'` 在 `port/GSMachineBlockEntity.java` 無結果。
- 大括號平衡：`{` 173 個、`}` 173 個。
- `git diff --no-index branches/54a02430/... port/...` 只剩兩處差異：`adjustFallDistances` 區段與
  `hasStabiliser()` 更名，正好是 `m3-logic-2` 的兩項獨立功能，代表視覺分支的內容完整保留。
- 契約檢查：`getUpdateTag()` 在 `GRAVITATION_MODULE` 時執行 `tag.putInt("Range", gravityRange())`（:196），
  伺服器端 `gravityRange() = 8 + 2×1 = 10`，符合 `port/M3LogicBatch2GameTests.java:139`；
  `toggleDisabled()` 後 `active` 為 false，`GSMachineFields.inGravityField` 不再回傳 true（:99-101），
  符合 :141-143 的斷言。

## 不確定之處

1. 原版只在 `hasEnoughEnergyToRun` 分支重算 `radius`（`TileEntityGravitationModule.java:106-120`），
   停用或缺電時會沿用舊半徑；移植版的 `gravityRange()` 每次都重算。這是兩個分支共有的既有差異，
   不在本次衝突範圍，未修改。
2. 原版寫檔時把半徑 clamp 到 16、讀檔時 0→1（:261、:278）；移植版改用 `setGravityRadius` 的
   `Mth.clamp(radius, 0, 16)`（:118）。語意不完全相同，同樣是既有差異，未修改。
3. 原版的粒子盒與 `inGravityZone` 都用 tile 自己的 `getGravityRadius()`（:308-310，只回傳 `radius`），
   移植版的 `gravityRange()` 則是 `gravityRadius + 2 * upgrades`。這是移植版既有約定
   （測試也依賴 10 = 8 + 2×1），未改。
4. `syncVisual` 用 `server.getChunkSource().blockChanged(worldPosition)`（:188），只送方塊更新、
   不送 block entity 資料封包。若實機上用戶端的 `clientRange` 因此沒更新，需要改成
   `server.sendBlockUpdated(worldPosition, state, state, 2)` 才會附帶 `getUpdatePacket()`。
   這是 `GS 視覺` 分支原本的設計（註解明說 "without re-meshing the chunk"），我保留原樣並在此提出。
5. `getRenderBoundingBox()`（:224-227）只為 `HYDROPONIC_BASE` 擴大邊界；原版行星护盾的
   `getRenderBoundingBox` 會擴到 `bubbleSize`（`TileEntityPlanetShield.java` 原始行號 107-117），
   重力模組的粒子盒也向上 16 格（`TileEntityGravitationModule.java:145-149`）。這不屬於本次衝突，
   未動，但可能是後續要補的視覺問題。
6. 依題目要求未執行 gradle、未編譯、未跑測試；上述結論皆為靜判讀與 diff 比對的結果。
