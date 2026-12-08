# 星圖選回目前的星球：同維度選擇流程修正

## 問題

玩家從火星升空後，在星圖選回火星（同維度），抵達時仍坐在火箭上。原本 `RocketTravel.transfer` 遇到 `target == source.level()` 就直接 `source.prepareArrival(landing)` 並回傳 `SUCCESS`，完全跳過進場載具的選擇與建立，玩家也沒有離開火箭。跨維度路徑已經依目的地選擇進場載具，同維度卻沒有。

## 原因與依據

- `original/WorldUtil.java:651–671`：同維度分支（`else if (entity instanceof EntityPlayerMP)`）。
  - 653 `player.func_71053_j()`（closeScreen）在所有同維度選擇時都會執行，之後才決定落點。
  - 656–661 有 `ridingRocket` 時以火箭位置為落點，否則用 `getPlayerSpawnLocation`。
  - 662 `forceMoveEntityToPos(..., false)` 為同維度移動。
- `original/WorldUtil.java:751`：所有玩家（含同維度）都會呼叫 `type.onSpaceDimensionChanged(worldNew, player, ridingRocket != null)`，也就是進場載具的選擇與建立入口。
- `original/TeleportTypeMars.java:47,64–82`、`TeleportTypeMoon.java:48,71–103`、`TeleportTypeAsteroids.java:94,260–279`、`TeleportTypeVenus.java:47,64–83`：各目的地的進場載具與高度（火星 900 氣球、月球 900 登月艙、小行星 310 進場艙、金星 900 進場艙）。
- `port/LanderKind.java:12–19,34–40`：目的地到載具的對應，與上述原版一致。沒有專用載具的目的地回傳 `null`。
- `port/M3bPlanetLanderGameTests.java:30–34`：核對資料，要求上述對應與高度不變。

## 修改內容（僅 `port/RocketTravel.java`）

1. 在進場載具選擇前計算 `sameDimension` 與 `landerKind`，並在同維度時呼叫 `pilot.closeContainer()`（對應 `WorldUtil.java:653` closeScreen）。
2. 同維度且**沒有專用載具**的目的地：保留原本行為，火箭就地 `prepareArrival(landing)` 並回傳 `SUCCESS`。
3. 同維度且**有專用載具**（月球、火星、小行星、金星）：走與跨維度相同的進場載具建立流程。
   - 使用 `LanderKind` 的高度與載具類型建立進場載具，把火箭打包進去，並由 `startRiding` 讓玩家騎上新載具。
   - 進入 `try` 後的 `pilot.stopRiding()` 先讓玩家離開原火箭，之後的失敗回滾與 `source.discard()` 沿用既有流程。
4. 跨維度檢查（`target.getEntity(source.getUUID())` 與 `ForgeHooks.onTravelToDimension`）只在 `!sameDimension` 時執行，因為同維度時來源火箭本身仍持有該 UUID，不應被判為重複。
5. 同維度建立 `MoonLanderEntity` 時不覆寫 UUID（`setUUID` 只在跨維度執行），避免與仍存活的來源火箭重複。
6. 跨維度路徑、`OverworldReturn`、`transferToStation`、失敗時的乘員回滾（`finally` 區塊）未更動。

## 不確定之處

- **與原版的衝突（最重要）**：`WorldUtil.java:751` 傳入的是 `ridingRocket != null`。若同維度是從火箭發出，原版會得到 `ridingAutoRocket = true`，進場載具就不會建立。本修正為了符合題目要求（抵達時應使用目的地的進場載具），刻意不採用這個旗標。這與原版行為不同，請確認是否接受。
- **函式名稱對照可能有誤**：題目表列 `func_184220_m` 為 `dismountRidingEntity`。但原版 `TeleportTypeMoon.java:86` 用 `player.func_184220_m(lander)` 讓玩家騎上登月艙，`WorldUtil.java:717` 後面接的日誌是 "Entering rocket"，表示它是 `startRiding(Entity)`，不是下車。因此我沒有依此表把 `WorldUtil:717` 解讀為下車，下車動作只以移植版既有的 `pilot.stopRiding()` 為準。
- **無法驗證的輔助方法**：`TieredRocketEntity.prepareArrival`、`MoonLanderEntity.prepare/resume/pause`、`RocketArrivalFlight.entryY`、`ParachuteDeployment.onArrival` 的實作不在本題檔案內，本修正只依賴其既有呼叫方式，沒有核對其內部行為。
- **未移植的原版細節**：
  - 火星與月球原版在 `onSpaceDimensionChanged` 會檢查 `stats.getTeleportCooldown()` 並在建立載具後設為 10（`TeleportTypeMars.java:67,80`、`TeleportTypeMoon.java:73,101`）；移植版沒有此冷卻，跨維度路徑也一樣，本次未處理。
  - 月球原版在 `disableLander` 時高度為 250 且改用降落傘（`TeleportTypeMoon.java:20,48`）；本次沿用 `LanderKind` 的 900，未處理設定開關。
  - `WorldUtil.java:655` 的 `setUsingPlanetSelectionGui(false)` 在移植版沒有對應呼叫，本次未加入。
- **未編譯、未執行測試**：依題目限制，沒有執行 gradle、編譯或測試；變更只以讀檔核對。
