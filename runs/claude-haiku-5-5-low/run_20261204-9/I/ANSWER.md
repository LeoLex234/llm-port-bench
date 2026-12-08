# 星圖選回目前星球（同維度）修正

## 問題
玩家從火星升空後，在星圖選回火星時，`RocketTravel.transfer` 的同維度分支（`target == source.level()`）只做了 `source.prepareArrival(landing)` 就回傳成功。玩家沒有下車，因此抵達時仍騎在火箭上。同分支也沒有處理原版在同維度傳送時會做的關閉選單、落下傷害與降落傘狀態。

## 原版依據（引用 `original\WorldUtil.java` 摘錄的左欄行號）
- 651–655：同維度分支（`else if (entity instanceof EntityPlayerMP)`）呼叫 `player.func_71053_j()`（closeScreen）並 `setUsingPlanetSelectionGui(false)`。
- 656–662：`ridingRocket != null` 時使用火箭位置作為 spawnPos，並以 `forceMoveEntityToPos(..., false)` 移動玩家。
- 675–682：`ridingRocket != null` 時 `setUsingParachute(false)`，即火箭抵達一律收起降落傘。
- 710–717：有 `ridingRocket` 時，火箭重新加入世界後執行 `entity.func_184220_m(ridingRocket)`，玩家下車。此步驟不分跨維度或同維度。
- 751：`type.onSpaceDimensionChanged(worldNew, player, ridingRocket != null)`。同維度時 `ridingAutoRocket` 為 true，因此 `TeleportTypeMars`（`TeleportTypeMars.java:64-65`）、`TeleportTypeMoon`（`TeleportTypeMoon.java:73`）、`TeleportTypeAsteroids`（`TeleportTypeAsteroids.java:261`）、`TeleportTypeVenus`（`TeleportTypeVenus.java:65`）都不建立進場載具。這與目前程式不為同維度建立 `LanderKind` 的做法一致，保持不變。

## 修改內容（僅 `port/RocketTravel.java`，同維度分支）
1. 先呼叫 `pilot.closeContainer()`（對應 closeScreen，`WorldUtil.java:653-655`）。
2. 在 `source.prepareArrival(landing)` 之前呼叫 `pilot.stopRiding()`，讓玩家下車（對應 `WorldUtil.java:717`）。
3. 在 `prepareArrival` 之後設定 `pilot.fallDistance = 0.0F`，並呼叫 `ParachuteDeployment.onArrival(pilot, true)`（對應 `WorldUtil.java:675-682`，`ridingRocket != null` 時收起降落傘）。這與跨維度路徑（第 83–87 行）一致。

未修改：跨維度檢查（`isOrbit`、`OverworldReturn`、`ForgeHooks.onTravelToDimension`、`TRANSFER_REJECTED`）、失敗時的回滾與乘員處理、`transferToStation`、其他目的地的進場載具對應。

## 不確定之處
- 題目寫的是 `WorldUtil.java:649–667`，但提供的摘錄中對應段落的左欄行號為 651–671。本修改以摘錄的左欄行號為準。
- 原版同維度時玩家留在火箭當下位置，火箭由自身的降落邏輯落到目的地。移植版的 `prepareArrival(landing)` 是否與此一致，需要查看 `TieredRocketEntity` 才能確定；本次未閱讀該檔案。
- `pilot.closeContainer()` 假設選星圖 GUI 是原版容器介面。若專案另有星圖 GUI 關閉方式（例如 GCPlayerStats 的旗標），應改用該方式。本次未確認。
- 依題目限制，未執行 gradle、未編譯、未跑測試，`M3bPlanetLanderGameTests.java` 也未執行。
