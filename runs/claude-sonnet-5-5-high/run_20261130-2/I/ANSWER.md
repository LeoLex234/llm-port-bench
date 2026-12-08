# ANSWER

## 原因

`RocketTravel.transfer` 在找到降落點後，若 `target == source.level()`（星圖選回目前所在維度），會立刻 `source.prepareArrival(landing)` 並回傳 SUCCESS。玩家因此仍坐在火箭上，沒有換成目的地的進場載具。

原版的同維度分支不是這樣處理：

- `WorldUtil.java:651-671` 的 `else if (entity instanceof EntityPlayerMP)` 分支：
  - 653 行呼叫 `player.func_71053_j()`（closeScreen），並在 655 行把 `setUsingPlanetSelectionGui(false)`。
  - 656-660 行：`ridingRocket == null` 時，位置取自 `type.getPlayerSpawnLocation(...)`，不是火箭的位置。
  - 662 行 `forceMoveEntityToPos(...)` 把玩家移到該位置，不會讓玩家留在火箭上。
- 這個分支沒有 `return`，之後會走到 `WorldUtil.java:751` 的 `type.onSpaceDimensionChanged(worldNew, player, ridingRocket != null)`。同維度與跨維度走的是同一個回呼。
- 各目的地的 `onSpaceDimensionChanged` 都會建立進場載具：
  - 月球：`TeleportTypeMoon.java:71-102`，`EntityLander`，並用 `player.func_184220_m(lander)`（startRiding）讓玩家騎上去。
  - 火星：`TeleportTypeMars.java:64-83`，`EntityLandingBalloons`。
  - 小行星：`TeleportTypeAsteroids.java:260-279`，`EntityEntryPod`。
  - 金星：`TeleportTypeVenus.java:64-83`，`EntityEntryPodVenus`。
  - 載具以 `func_72838_d`（spawnEntity，即 addFreshEntity）加入世界。
- 進場高度：月球、火星、金星為 900（`TeleportTypeMoon.java:48`、`TeleportTypeMars.java:47`、`TeleportTypeVenus.java:47`），小行星為 310（`TeleportTypeAsteroids.java:94`）。這些已由 `LanderKind` 的 `entryY()` 提供。
- 沒有專用載具的目的地（GalaxySpace 星球，`LanderKind.forDestination` 回傳 null，`M3bPlanetLanderGameTests` 註解也寫明「GS planets keep the rocket」）維持原行為：火箭自己降落。

## 修改內容（僅 `port/RocketTravel.java`）

1. 先算出 `landerKind` / `moonEntry`，再判斷 `sameDimension = target == source.level()`。
2. `sameDimension && !moonEntry`：沿用舊行為 `source.prepareArrival(landing)` 並回傳 SUCCESS（沒有專用載具的目的地）。
3. 跨維度檢查（`target.getEntity(source.getUUID()) != null`、`ForgeHooks.onTravelToDimension`）只在 `!sameDimension` 時執行。同維度時來源火箭本來就在該世界裡，而且原版同維度分支沒有觸發維度變更事件，否則同維度必定被誤判為 TRANSFER_REJECTED。
4. 同維度且有專用載具時，沿用既有的建立載具與傳送流程：
   - 建立月球登陸器、火星氣球、小行星或金星的進場載具。
   - 玩家 `stopRiding`，再 `teleportTo`，再 `startRiding(arrival)`。
   - 成功後 `source.discard()`。
5. 同維度時不呼叫 `lander.setUUID(source.getUUID())`。來源火箭還在同一個世界，重複 UUID 會讓 `addFreshEntity` 失敗。跨維度時維持原樣。
6. 同維度時，在 `stopRiding` 之前呼叫 `pilot.closeContainer()`，對應 `WorldUtil.java:653` 的 `func_71053_j`。這個流程裡的 `teleportTo` 在同維度不會自動關閉畫面。
7. 失敗處理：既有的回復流程只在 `pilot.serverLevel() != origin` 時把玩家傳回去。同維度時玩家已被移到載具位置，所以改成 `sameDimension || pilot.serverLevel() != origin`。玩家會被傳回原位，丟棄新載具，再重新騎回來源火箭，行為與跨維度失敗時一致。

## 不確定之處

- 原版同維度與跨維度都有 `stats.getTeleportCooldown() <= 0` 的檢查，載具建立後會 `setTeleportCooldown(10)`，月球另外還有 `ConfigManagerCore.disableLander`。移植版沒有這些機制，我也沒有加。
- 原版載具位置來自 `getPlayerSpawnLocation`，用的是 `getCoordsTeleportedFromX/Z`，並受世界邊界限制。移植版維持既有的做法：以 `findLanding` 找到的降落點 X/Z 搭配 `LanderKind.entryY()`。我沒有重新實作原版座標。
- `ParachuteDeployment.onArrival(pilot, true)` 沿用跨維度流程既有的呼叫（`WorldUtil.java:675-682`），同維度也一樣。
- 沒有編譯或執行測試，也沒有放寬或修改任何測試斷言。`MoonLanderEntity.prepare/resume/pause` 的細節沒有原始碼可看，是依既有呼叫方式推斷的。
