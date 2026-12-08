# 星圖選回目前的星球 — 同維度選擇流程

## 症狀與根因

`port/RocketTravel.java` 的 `transfer` 原本在 `target == source.level()` 時就提前回傳：

```java
if (target == source.level()) {
    source.prepareArrival(landing);
    return Result.SUCCESS;
}
```

這條路徑完全跳過了後面的「目的地進場載具」流程，所以從火星升空、在星圖再選火星時，玩家抵達時還坐在火箭上；
同一趟旅程若改選月球（跨維度）卻會換成月球登陸艇。原版沒有這種差別。

## 依據（原版行號）

1. `original/WorldUtil.java:746–752`（`teleportEntity` 共用尾段）：

   ```
   746 |       if (entity instanceof EntityPlayerMP) {
   747 |          if (dimChange) {
   748 |             FMLCommonHandler.instance().firePlayerChangedDimensionEvent(...);
   749 |          }
   751 |          type.onSpaceDimensionChanged(worldNew, (EntityPlayerMP)entity, ridingRocket != null);
   752 |       }
   ```

   只有 748 的換維度事件被 `dimChange` 包住；**751 的 `onSpaceDimensionChanged` 對同維度一樣會執行**。
   這是本題最關鍵的一行。

2. `original/WorldUtil.java:651–671` 是同維度分支（`else if (entity instanceof EntityPlayerMP)`）：
   `653` `func_71053_j()` 關閉畫面、`655` 取消星圖狀態、`656–660` 取 spawn 位置、
   `662` `forceMoveEntityToPos(entity, worldNew, spawnPos, false)`。
   位置來源與跨維度分支（`598–604`）相同規則：`ridingRocket != null` 用火箭座標，否則用
   `type.getPlayerSpawnLocation(...)`。各目的地的 `getPlayerSpawnLocation` 高度：
   月球/火星 `TeleportTypeMoon.java:48`、`TeleportTypeMars.java:47` = 900（未停用登陸艇時）、
   金星 `TeleportTypeVenus.java:47` = 900、小行星 `TeleportTypeAsteroids.java:94,98,123` = 310。
   同維度與跨維度用同一組高度，所以 `LanderKind.entryY()` 兩邊共用是對的。

3. 進場載具（`original/ITeleportType.java:20` 的 `onSpaceDimensionChanged`）：
   - `TeleportTypeMoon.java:71–103` → `EntityLander`，並在 `:86` `func_184220_m(lander)` 讓玩家上艇。
   - `TeleportTypeMars.java:64–83` → `EntityLandingBalloons`。
   - `TeleportTypeAsteroids.java:260–279` → `EntityEntryPod`。
   - `TeleportTypeVenus.java:64–83` → `EntityEntryPodVenus`。
   - 沒有專用載具者（`TeleportTypeOverworld`、GS 星球）其 `onSpaceDimensionChanged` 不產生載具，
     降落傘判斷在 `WorldUtil.java:673–682`，同樣不受 `dimChange` 影響。

   這四項與 `port/LanderKind.java:34–40` 的對照表一致，也與
   `port/M3bPlanetLanderGameTests.java:30–32` 的斷言一致（`Level.OVERWORLD` 回 `null`）。

4. 為什麼本移植版同維度要「換載具」而不是沿用 `ridingAutoRocket == true` 的分支：
   原版在 `EntityTieredRocket.onReachAtmosphere` 開啟星圖前就已把火箭殺掉、內容收進 `GCPlayerStats`，
   所以星圖抵達時 `ridingRocket == null`，`onSpaceDimensionChanged` 收到 `false` 才會造登陸艇。
   移植版把火箭實體留到抵達才 `discard()`（見既有跨維度流程 `prepare(source, pilot)` + `source.discard()`），
   等價於原版的 `ridingRocket == null`。既有跨維度分支就是依此寫的，同維度必須一致。

## 修改內容（只動 `port/RocketTravel.java`）

1. 以 `boolean dimChange = target != source.level();` 取代原本的提前回傳，載具選擇提到共用位置：
   - `!dimChange && landerKind == null`（沒有專用載具的目的地，GS 星球）→ 維持舊行為
     `source.prepareArrival(landing)` 並回傳 `SUCCESS`。火箭本來就還在本維度的高空，
     原版同維度也不會換載具，不需要重新定位。
   - 其餘情況（含同維度的月球／火星／小行星／金星）走既有的進場載具流程：建立 `MoonLanderEntity`、
     `setKind(landerKind)`、`prepare(source, pilot)`、放到 `landing` 的 X/Z 與 `landerKind.entryY()`、
     `addFreshEntity`、讓飛行員 `startRiding` 並 `resume`，最後 `source.discard()`。
2. 跨維度檢查照題目要求維持為跨維度專用：`target.getEntity(source.getUUID()) != null` 與
   `ForgeHooks.onTravelToDimension(...)` 改為 `dimChange && (...)`。同維度時 `source` 本來就在
   `target` 裡，該 UUID 檢查必然成立，不能套用。
3. 同理 `lander.setUUID(source.getUUID())` 只在 `dimChange` 時執行：同維度中火箭在 `discard()` 前
   仍持有該 UUID，重複 UUID 會被 `ServerLevel.addFreshEntity` 拒收，登陸艇便會憑空消失。
4. 失敗回收：既有 `finally` 區塊的乘員處理保持原樣（`lander.pause()`、`arrival.discard()`、
   `pilot.startRiding(source, true)`、`fallDistance = 0`，且同維度失敗時不可能走到會 `source.discard()`
   的那一支）。只把位置還原條件從 `pilot.serverLevel() != origin` 改成
   `pilot.serverLevel() != origin || !dimChange`：同維度時玩家已被移到 y=900/310 的進場高度，
   不還原就會在半空中重新上火箭或直接墜落。

## 不確定之處

- `LanderKind.forDestination` 沒有 `ConfigManagerCore.disableLander` 的對應開關。原版
  `TeleportTypeMoon.java:21,48,73` 在停用登陸艇時改為 y=250 + 降落傘、不造登陸艇；本移植版似乎未移植該設定，
  因此同維度沿用與跨維度相同的「一律有登陸艇」行為。若日後加入該設定，兩條路徑要一起改。
- 原版用 `stats.getTeleportCooldown() <= 0` / `setTeleportCooldown(10)` 防止重複生成載具
  （`TeleportTypeMoon.java:73,101` 等）。移植版沒有可見的等價狀態；因為 `transfer` 是單一入口且在
  伺服器執行緒上一次完成，這裡沒有補上冷卻。
- 同維度的登陸艇拿不到火箭的 UUID（理由見修改第 3 點）。若有其他系統靠「抵達載具沿用火箭 UUID」
  來追蹤（跨維度目前是這樣），同維度會得到新的 UUID。
- X/Z 取自既有的 `findLanding`（優先用造訪過的發射台，否則用火箭當下座標再夾進世界邊界），
  而非原版的 `stats.getCoordsTeleportedFromX/Z` 夾 `otherPlanetWorldBorders - 2`。這是移植版既有決定，
  本次沿用、未更動。
- 未編譯、未執行測試（題目禁止）。
