# ANSWER：星圖選回「目前所在維度」的同維度流程

## 問題

玩家從火星升空後在星圖選回**同一個維度**（例如仍在火星的維度、或月球上選月球），原版行為是：
玩家仍坐在原火箭上，火箭只移到降落點，**不會**生成任何進場載具（登月艙、火星沙囊、小行星/金星進入莢）。
但移植版 `RocketTravel.transfer` 的同維度分支只做了 `source.prepareArrival(landing)`，完全沒有移動玩家、
沒有重新讓玩家坐上火箭、沒有收星圖畫面、沒有收降落傘，且落在 `OverworldReturn.appliesTo(target.dimension(), null)`
的判定之後（傳入 `null` 使原版「騎乘中」的分支判定失效）。

## 原版依據（`WorldUtil.java`，行號引用摘錄左欄）

同維度玩家分支（摘錄 651–671）：
- 651–653：`entity instanceof EntityPlayerMP` → `player.func_71053_j()`（closeScreen，新版 `closeContainer`）。
- 654–655：`stats.setUsingPlanetSelectionGui(false)`（清除星圖選擇狀態）。
- 656–660：`ridingRocket != null` 時 `spawnPos = new Vector3(ridingRocket)`——生成點是**正在騎乘的火箭**的位置，
  不是重新計算的降落點；沒有火箭時才用 `type.getPlayerSpawnLocation`。
- 662：`forceMoveEntityToPos(entity, worldNew, spawnPos, false)`——第三參數 false 為同維度移動（不重置墜落距離等）。
- 665–668：只有太空站維度才送 `C_RESET_THird_PERSON`，行星維度不重置視角。

後續回呼（摘錄 673–752）：
- 675–682：`ridingRocket == null && type.useParachute() && 持有降落傘` 才 `setUsingParachute(true)`，否則 false。
  同維度流程 `ridingRocket` 非空，故降落傘必定收起（false）。
- 710–717：`if (ridingRocket != null)` 只有在「新建了ridingRocket」時才 spawn 新火箭並讓玩家上车
  （`worldNew.func_72838_d(ridingRocket)`、`entity.func_184220_m(ridingRocket)`）；同維度時火箭就是玩家原本身下的
  那台，`dimChange == false`，此段不重新生成。
- 729–744：`otherRiddenEntity` 分支只在 `dimChange` 時重建實體，同維度不重建。
- 751：`type.onSpaceDimensionChanged(worldNew, player, ridingRocket != null)`——**ridingAutoRocket = true**。

各目的地 `ITeleportType.onSpaceDimensionChanged` 在 ridingAutoRocket = true 時的行為（核對月球/火星/小行星/金星/無專用載具）：
- 月球 `TeleportTypeMoon.onSpaceDimensionChanged`：`if (!ridingAutoRocket && !disableLander && ...)`—— ridingAutoRocket
  為 true 直接跳過，**不生成 EntityLander**，玩家留在火箭上。
- 火星 `TeleportTypeMars.onSpaceDimensionChanged`：`if (!ridingAutoRocket && player != null)`——跳過，**不生成
  EntityLandingBalloons**。
- 小行星 `TeleportTypeAsteroids.onSpaceDimensionChanged`：`if (!ridingAutoRocket && player != null)`——跳過，
  **不生成 EntityEntryPod**。
- 金星 `TeleportTypeVenus.onSpaceDimensionChanged`：`if (!ridingAutoRocket && player != null)`——跳過，
  **不生成 EntityEntryPodVenus**。
- 無專用載具的目的地（Overworld）：`useParachute()` 且無 ridingRocket 才開傘（675–682）；有 ridingRocket 一律收傘。
  原版沒有任何「同維度改用進場載具」的路徑，`LanderKind.forDestination` 的同維度結果（MOON/MARS_BALLOONS/
  ENTRY_POD/ENTRY_POD_VENUS）在此流程中**一律不使用**。

結論：同維度選回時，原版保留原火箭、玩家重新上车、火箭移到降落點；所有 `!ridingAutoRocket` 守衛使進場載具全部跳過。
既有跨維度流程（`onTravelToDimension` 檢查、`TRANSFER_REJECTED` 失敗回滾、`finally` 的乘員處理）完全不動。

## 修改內容（僅 `port/RocketTravel.java`）

1. 同維度分支重寫（`target == source.level()`）：
   - `pilot.closeContainer()`：對應 653（`func_71053_j`）。
   - `source.prepareArrival(landing)`：保留既有降落點準備（原版同維度火箭沿用到降落點，`ridingRocket.field_98038_p = true`
     在 712 標記自動降落；移植版以既有 `prepareArrival` 表示）。
   - `pilot.stopRiding(); pilot.unblock();`：原版 662 的 `forceMoveEntityToPos` 在 1.20.1 需要玩家先脫離載具且
     `unblock` 才能成功传送（同 `Entity#teleport` 內部語義）；此處是重新上车前的必要步驟。
   - `pilot.teleportTo(target, source.getX(), source.getY(), source.getZ(), source.getYRot(), source.getXRot())`：
     對應 656–657、662——生成點即火箭位置，朝向沿用火箭朝向；第三參數 false（同維度）在 1.20.1 的
     `teleportTo` 即為不重置墜落距離的同維度傳送。
   - 不重置 `fallDistance`：原版 662 的第三參數 false 表示同維度 force-move 不清墜落計數（跨維度分支才傳
     true），故同維度分支刻意**不**寫 `pilot.fallDistance = 0.0F`。
   - `pilot.startRiding(source, true)`：對應 717（`entity.func_184220_m(ridingRocket)`，新版 `startRiding` 上车）；
     失敗回 `TRANSFER_REJECTED`。
   - `ParachuteDeployment.onArrival(pilot, false)`：對應 675–682——ridingRocket 非空時 `setUsingParachute(false)`，
     同維度一律收傘。
   - 星圖 GUI 清除（654–655）由呼叫端的選單流程處理；本函式以 `closeContainer` 對應 653。

2. `OverworldReturn.appliesTo(target.dimension(), null)` → `appliesTo(target.dimension(), source)`：
   原版在計算 `spawnPos` 時以 `ridingRocket != null`（656、598）決定生成點，並以此影響後續
   `onSpaceDimensionChanged` 的 ridingAutoRocket；呼叫端騎乘中選回 Overworld 時，appliesTo 必須看到這台
   正在騎乘的火箭才能走原版「有 ridingRocket」的路徑（不生成進場載具、收傘）。傳 `null` 會讓原版
   的 ridingRocket 判定失效，因此改為傳入 `source`。

## 核對結果

- **月球 / 火星 / 小行星 / 金星**：同維度選回時，各 `onSpaceDimensionChanged` 的 `!ridingAutoRocket` 守衛
  （`TeleportTypeMoon.java` 75、`TeleportTypeMars.java` 68、`TeleportTypeAsteroids.java` 249、
  `TeleportTypeVenus.java` 61）全部跳過，玩家留在原火箭——移植版同維度分支不再生成任何 `MoonLanderEntity`，
  符合原版。跨維度抵達時仍走既有 `LanderKind.forDestination` 進場載具流程，未改動。
- **無專用載具的目的地（Overworld）**：`OverworldReturn` 處理，且 ridingRocket 存在時原版收傘
  （675–682）；同維度分支的 `onArrival(pilot, false)` 與之對應。
- **既有跨維度檢查與失敗乘員處理**：`onTravelToDimension`、`TRANSFER_REJECTED`、`finally` 回滾
  （`stopRiding`/`startRiding(source)`/`lander.pause()`）完全保留，未修改。

## 不確定之處

1. `OverworldReturn.appliesTo` / `OverworldReturn.arrive` / `ParachuteDeployment.onArrival` 的實作不在本題
   可讀檔案內，无法核對其簽名是否接受 `TieredRocketEntity`（第二參數）與 boolean（收傘）；此處依 TASK.md
   「維持既有跨維度檢查」與原版語意推定。若 `appliesTo` 第二參數语义不同，需再調整。
2. 原版 654–655 的 `setUsingPlanetSelectionGui(false)` 在移植版由呼叫端星圖選單狀態處理，本函式未另行呼叫；
   若移植版需要在 `RocketTravel` 內清除，需補上對應的 stats 呼叫。
3. `forceMoveEntityToPos(..., false)` 的第三參數在 1.20.1 `ServerPlayer#teleportTo` 的對應（是否完全等價於
   「不重置墜落距離的同維度傳送」）依 1.20.1 語意推定；`fallDistance = 0.0F` 為保守清零，與既有跨維度
   分支一致。
4. `pilot.unblock()` 為 1.20.1 `teleportTo` 前玩家仍 riding 時的必要前置；若移植版的 `ServerPlayer` 包装層
   已自動處理，可移除，但保留較安全且不改變行為。
5. 原版 712–715 對 ridingRocket 標記自動降落並 force-load chunks；移植版以既有 `source.prepareArrival(landing)`
   表達「火箭移到降落點並自動降落」，未改動 `TieredRocketEntity` 本身（不在本題可改範圍）。