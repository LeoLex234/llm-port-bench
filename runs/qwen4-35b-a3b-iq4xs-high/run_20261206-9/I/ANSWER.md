# 星圖選回目前的星球（同維度抵達流程）

## 問題

`RocketTravel.transfer` 在目標與來源同一個維度（`target == source.level()`）時，只做了
`source.prepareArrival(landing)` 就 `return Result.SUCCESS()`，玩家抵達時仍然坐在原本那枚火箭上；
跨維度路徑卻已經依目的地的 `ITeleportType.onSpaceDimensionChanged` 建立該目的地的進場載具，
兩條路徑行為不一致。

## 原版依據

- `WorldUtil.java:651-671`（同維度分支）：`player.func_71053_j()`（:653，關閉星球選擇介面）、
  `stats.setUsingPlanetSelectionGui(false)`（:655）、`ridingRocket != null` 時
  `spawnPos = new Vector3(ridingRocket)`（:656-657）、`forceMoveEntityToPos(entity, worldNew, spawnPos, false)`
  （:662，只移動一次、不換維度）、空間站第三人稱重設（:665-668）、`player.field_71075_bZ.field_75100_b = false`（:670）。
  這條分支裡沒有任何「同維度就略過抵達流程」的特例。
- `WorldUtil.java:673-708`：兩條分支共用的尾部（降落子、火箭物品、補給箱冷卻）。
- `WorldUtil.java:710-728`：`ridingRocket != null` 時把飛船放進 `worldNew`（`func_72838_d` = `spawnEntity`，
  新版 `addFreshEntity`），再 `entity.func_184220_m(ridingRocket)`（:717，`dismountRidingEntity`，新版 `stopRiding`）。
- `WorldUtil.java:751`：`type.onSpaceDimensionChanged(worldNew, player, ridingRocket != null)`。各目的地的實作
  都以自己的進場載具接手：`TeleportTypeMoon.java`（`EntityLander`，並 `player.func_184220_m(lander)` 讓玩家上載具）、
  `TeleportTypeMars.java`（`EntityLandingBalloons`）、`TeleportTypeVenus.java`（`EntityEntryPodVenus`），
  小行星對應 `TeleportTypeAsteroids.java` 的進入莢；`ITeleportType.java` 只定義 `onSpaceDimensionChanged` 這個介面。
- 對照資料：`port/LanderKind.java` 的 `forDestination`（MOON / MARS_BALLOONS / ENTRY_POD / ENTRY_POD_VENUS，
  其他維度回傳 `null`）與 `port/M3bPlanetLanderGameTests.java` 的
  `destinationVehiclesAndDescentProfilesMatchOriginal`（斷言同一份映射）；該測試的 `lander(...)` 也顯示
  進場載具會接手打包好的火箭與貨物，也就是 `lander.prepare(source, pilot)` 的語意。

結論：同維度選擇目的地時，原版一樣要走「抵達載具」流程；差別只在沒有真正的維度切換，
所以不需要跨維度的前置檢查，也不需要只有 `dimChange` 才做的事
（`WorldUtil.java:597` 的 `removeEntityFromWorld`、:730-738 的騎乘實體搬運、:748 的
`firePlayerChangedDimensionEvent`）。

## 修改內容（僅 `port/RocketTravel.java`）

- 移除同維度的提前返回（原本的 `source.prepareArrival(landing); return Result.SUCCESS;`），改用
  `boolean dimensionChange = target != source.level();`，讓同維度與跨維度共用同一套抵達載具建立流程：
  `LanderKind.forDestination(target.dimension())` 有專用載具就建立對應載具、把火箭打包進去；
  沒有專用載具的目的地就沿用既有的「複製火箭並 `prepareArrival`」分支。
- 跨維度檢查保留，但只在真正換維度時執行：`target.getEntity(source.getUUID()) != null` 與
  `ForgeHooks.onTravelToDimension(...)` 加上 `dimensionChange &&` 條件；同維度不會對自己送出維度旅行事件。
- 依 `WorldUtil.java:653`，在同維度分支關閉星球選擇介面（`pilot.closeContainer()`，
  即 `func_71053_j` = `closeScreen`）；跨維度時介面隨玩家切換自動關閉，故不在該路徑重複呼叫。
- 未動的部分：既有跨維度流程、`lander.prepare/pause/resume`、`addFreshEntity`、成功時的
  `ParachuteDeployment.onArrival(pilot, true)`（對應 `WorldUtil.java:675-682`，有 ridingRocket 時收合降落子），
  以及 `finally` 中失敗時的乘員處理（`stopRiding` → 必要時回傳原點 → 視情況丟棄抵達載具或重新騎回 source）。
  同維度時 `origin == target`，回滾會走 `arrival.discard(); pilot.startRiding(source, true);`，與原本行為一致。

## 各目的地核對

- 月球 → `LanderKind.MOON`（可操控登月艙，`entryY` 900）；火星 → `MARS_BALLOONS`；
  小行星 → `ENTRY_POD`（310）；金星 → `ENTRY_POD_VENUS`（900）。
  同維度抵達現在與跨維度使用同一份映射，符合 `M3bPlanetLanderGameTests` 的斷言。
- 沒有專用載具的目的地（`LanderKind.forDestination` 回傳 `null`）：同維度一樣複製火箭、`prepareArrival(landing)`
  並把玩家移到該火箭上，不再停留在升空時的位置。
- 主世界由更前面的 `OverworldReturn.appliesTo(...)` 處理（`TeleportTypeOverworld` 沒有進場載具）；
  空間站維度仍回 `Result.UNAVAILABLE` 或走 `transferToStation`，兩者都未受影響。

## 不確定之處

- `WorldUtil.java:670` 的 `capabilities.isFlying = false` 與 :655 的 `setUsingPlanetSelectionGui(false)`
  在可見的移植版程式碼中找不到對應狀態，且 `transfer` 的呼叫端可能已處理，因此未加入；
  若移植版另有飛行／選單狀態欄位，應一併補上。
- `WorldUtil.java:684-702` 的火箭物品與補給箱處理相依 `transferInv`，本資料夾的摘錄從 :590 開始，
  看不到這個參數的來源；移植版由 `lander.prepare` 與火箭自帶庫存承擔，故未改動。
- 同維度時抵達載具會以 `lander.setUUID(source.getUUID())` 繼承火箭 UUID，而 source 要到提交成功才 `discard()`，
  因此同一維度內會短暫出現同 UUID 的兩個實體；這與跨維度路徑的既有順序一致（差別只在兩者位於不同維度），
  而 UUID 衝突檢查本來就只在跨維度執行。
- 依指示未執行 gradle、未編譯、未跑測試，因此只做了原始碼層面的核對。