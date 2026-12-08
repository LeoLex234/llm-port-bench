# 合併重力機器邏輯與視覺分支

## 原因與依據

本次合併涉及 `m3-logic-2`（重力邏輯與即時範圍同步）與 `GS 視覺`（客戶端粒子、護盾／穩定器氣泡、水耕作物渲染與定期視覺同步）兩個分支對 `port/GSMachineBlockEntity.java` 的修改。合併決策依據原版 1.12.2 行為與移植版消費端／測試契約如下：

1. **重力範圍預設值與伺服器／客戶端一致性**
   - 原版 `original/TileEntityGravitationModule.java:49`：建構子預設 `this.radius = 8`。
   - 原版 `original/TileEntityGravitationModule.java:108-115`：`func_73660_a` 在供電運作時依升級槽（`1..4`）內擴展模組數量計算 `radius = 8 + 2 * count`。
   - 原版 `original/TileEntityGravitationModule.java:142-150, 188-244, 339-346`：伺服器端摔落距離修正（`smeltItem`）、客戶端邊界 `CRIT_MAGIC` 粒子與 `inGravityZone` 皆使用此重力半徑。
   - 移植版中，客戶端 `GSMachineFields.inGravityField`（`port/GSMachineFields.java:96-104`）與 `gravityField()` 粒子特效皆透過 `gravityRange()` 取得範圍。兩個分支各自新增了 `syncedGravityRange = 8`（`m3-logic-2`）與 `clientRange`（預設 `0`，`GS 視覺`），造成欄位重複且 `GS 視覺` 在收到第一個封包前於客戶端回傳 `0`。統一使用 `syncedGravityRange = 8` 可保留預設半徑 `8` 並移除重複欄位。

2. **客戶端同步封包格式與 `onDataPacket` 相容性**
   - 原版 `original/TileEntityGravitationModule.java:88-97`：`func_189518_D_`（`getUpdatePacket`）與 `onDataPacket` 透過 `SPacketUpdateTileEntity` 將伺服器資料同步至客戶端並即時套用。
   - 原版 `original/TileEntityPlanetShield.java`（摘錄左欄行號 `103`、`142`、`154-179`）：`bubbleSize` 隨伺服器 tick 增減並持續透過網路同步給客戶端，因此 `getUpdatePacket()` 不能只為 `GRAVITATION_MODULE` 建立封包，必須對所有機器回傳 `ClientboundBlockEntityDataPacket.create(this)`，才能同時滿足護盾／輻射穩定器氣泡、水耕作物（`port/GSMachineRenderer.java:49-67`）與氣體收集器粒子效果的同步需求。
   - 測試契約 `port/M3LogicBatch2GameTests.java:139` 明確斷言 `machine.getUpdateTag().getInt("Range") == 10`（註解亦說明合併後的同步鍵名為 `"Range"`）。因此 `getUpdateTag()` 保留 `GS 視覺` 的完整視覺欄位（`BubbleSize`、`ShowField`、`Active`、`Range`、`Stage0..2`、`Seed0..2`）並改以 `super.getUpdateTag()` 建立基底 tag。
   - `GS 視覺` 分支漏寫了 `onDataPacket` 覆寫。在 Forge 1.20.1 中，預設 `IForgeBlockEntity.onDataPacket` 會呼叫 `load(tag)` 而非 `handleUpdateTag(tag)`，導致伺服器經由 `getUpdatePacket()` 推送的即時封包無法更新 `active`、`syncedGravityRange` 與水耕作物狀態（甚至以不完整的更新 tag 覆寫 `load` 中的物品欄與能量）。保留 `m3-logic-2` 的 `onDataPacket`（將非空 `packet.getTag()` 轉交 `handleUpdateTag`）可讓區塊載入同步與即時更新封包行為一致。

3. **伺服器端重力作用時機與即時同步**
   - 原版 `original/TileEntityGravitationModule.java:35, 106-128, 142-167`：`processTimeRequired = 1`，在 `canProcess() && !disabled && hasEnoughEnergyToRun`（對應移植版 `active`）時，每 tick 執行 `smeltItem()` 修正範圍內非 `IAntiGrav` 實體的 `fallDistance` 並下限夾制為 `0.0F`；測試 `port/M3LogicBatch2GameTests.java:168-208` 驗證此行為。
   - 合併 `tickServer` 時必須保留 `m3-logic-2` 在 `GRAVITATION_MODULE` 區塊內的 `setLit(active)`、範圍變更時立即呼叫 `server.sendBlockUpdated(pos, getBlockState(), getBlockState(), 2)`（避免最多 4 tick 延遲造成客戶端失重判定與粒子邊界不同步），以及 `if (active) GSMachineFields.adjustFallDistances(server, this)`；同時保留 `GS 視覺` 的 `syncVisual(server)` 每 5 tick 同步所有機器的視覺狀態。

## 修改內容

僅編輯有衝突標記的 `port/GSMachineBlockEntity.java`：

1. **移除重複欄位（第 72、77-78 行）**：移除 `GS 視覺` 新增的重複欄位 `clientRange`，統一使用 `private int syncedGravityRange = 8;`。
2. **解決 `gravityRange()` 衝突（第 109-111 行）**：客戶端回傳 `syncedGravityRange`，伺服器端回傳 `gravityRadius + 2 * upgrades(GSItems.MODULE_EXPANDER.get())`。
3. **合併視覺方法與客戶端同步方法（第 145-235 行）**：
   - 保留 `GS 視覺` 的 `clientTick`、`gravityField`、`stage`、`syncVisual` 與 `getRenderBoundingBox`。
   - `getUpdateTag()` 以 `super.getUpdateTag()` 建立 tag，寫入 `BubbleSize`、`ShowField`、`Active`、`Range`（`GRAVITATION_MODULE` 時為 `gravityRange()`，其餘為 `0`），以及 `HYDROPONIC_BASE` 的 `Stage0..2` / `Seed0..2`。
   - `getUpdatePacket()` 對所有機器回傳 `ClientboundBlockEntityDataPacket.create(this)`。
   - `handleUpdateTag(CompoundTag)` 讀取全部視覺欄位，並以 `"Range"` 更新 `syncedGravityRange`（若未含 `"Range"` 則相容回退讀取 `"GravityRange"`，避免缺鍵時覆寫成 `0`）。
   - 保留 `m3-logic-2` 的 `onDataPacket(Connection, ClientboundBlockEntityDataPacket)`，將更新封包的 tag 交由 `handleUpdateTag` 處理。
4. **解決 `tickServer` 衝突（第 305-314 行）**：保留 `GRAVITATION_MODULE` 的 `setLit(active)`、範圍變動即時 `server.sendBlockUpdated` 與 `if (active) GSMachineFields.adjustFallDistances(server, this)`，並保留 `syncVisual(server)` 供所有機器定期同步視覺資料。

## 不確定之處

1. **無法列舉 `branches/` 與編譯測試**：因本環境不提供列目錄工具且禁止執行終端指令與 Gradle，無法直接讀取 `branches/` 內未知檔名的三方原檔，亦未執行編譯或 GameTest；合併結果是依據 `port/GSMachineBlockEntity.java` 內的 diff3 衝突標記、消費端檔案、測試檔與原版檔案人工交叉檢查完成。
2. **重力場粒子是否需限制於 Galacticraft 維度**：原版 `original/TileEntityGravitationModule.java:151, 188` 將客戶端 `CRIT_MAGIC` 粒子放在 `world.provider instanceof IGalacticraftWorldProvider` 判斷內，但 `GS 視覺` 分支的 `clientTick()`（`port/GSMachineBlockEntity.java:150`）並未檢查維度（且本檔未匯入 `CelestialGravityRegistry`）。為避免在衝突合併中更改 `GS 視覺` 的既有獨立邏輯，維持 `GS 視覺` 的原寫法。
3. **範圍變動時的重複觸發檢查**：當 `GRAVITATION_MODULE` 的 `gravityRange()` 變動時，該 tick 會透過 `server.sendBlockUpdated(...)` 立即同步；之後在下一個 `ticks % 5 == 0` 時，`syncVisual(server)` 因 `sentVisual` 尚未更新為新雜湊，會再呼叫一次 `blockChanged` 並更新 `sentVisual`（若同 tick 則 `ChunkHolder.blockChanged` 為冪等）。此行為安全無副作用，但若希望完全避免跨 tick 的額外一次封包，可於即時同步時一併更新 `sentVisual`。
