# 星圖選回目前星球的同維度進場流程修正

## 原因與依據

### 1. 問題原因
在原本的 `port/RocketTravel.java` 中，`transfer(...)` 於檢查 `target == source.level()` 時直接呼叫 `source.prepareArrival(landing)` 並回傳 `Result.SUCCESS`，完全跳過了 `LanderKind.forDestination(target.dimension())` 所對應的進場載具建立與換乘流程。因此玩家從月球、火星、小行星或金星升空並在星圖選回同一顆星球時，抵達時仍坐在原本的火箭上，而未依該目的地的 `ITeleportType.onSpaceDimensionChanged` 切換成專用進場載具。

### 2. 原版依據
- **`original/WorldUtil.java`（引用左欄原始行號）**：
  - `WorldUtil.java:651–671`：同維度傳送分支（`else if (entity instanceof EntityPlayerMP)`）仍會執行關閉介面（`653`）、結束星圖選擇（`655`）、在非 `ridingRocket` 時透過 `type.getPlayerSpawnLocation(...)` 計算進場座標（`656–660`）並將玩家傳送過去（`662`）。
  - `WorldUtil.java:673–682`：跨維度與同維度共用的降落傘狀態處理；當載具進場或目的地的 `useParachute()` 為 `false` 時收合降落傘（`681`）。
  - `WorldUtil.java:746–752`：在 `if (entity instanceof EntityPlayerMP)` 中，僅 `firePlayerChangedDimensionEvent` 受 `if (dimChange)` 條件限制（`747–749`）；**`type.onSpaceDimensionChanged(worldNew, (EntityPlayerMP)entity, ridingRocket != null)`（`751`）位於 `if (dimChange)` 之外，跨維度與同維度都會無條件呼叫**。
- **`original/ITeleportType.java` 與各目的地實作**：
  - `ITeleportType.java:20`：`onSpaceDimensionChanged` 為各目的地建立進場載具的回呼。
  - **月球**（`TeleportTypeMoon.java:19–21, 48, 71–103`）：`getPlayerSpawnLocation` 回傳 `Y = 900.0`（未停用登月艙時），`onSpaceDimensionChanged` 生成 `EntityLander` 並讓玩家搭乘（`78–86`）；對應 `LanderKind.MOON`（`entryY = 900.0`）。
  - **火星**（`TeleportTypeMars.java:18–20, 47, 64–83`）：`useParachute()` 為 `false`，`getPlayerSpawnLocation` 回傳 `Y = 900.0`，`onSpaceDimensionChanged` 生成 `EntityLandingBalloons`（`72–77`）；對應 `LanderKind.MARS_BALLOONS`（`entryY = 900.0`）。
  - **小行星**（`TeleportTypeAsteroids.java:40–42, 94, 98, 102, 106, 110, 123, 260–279`）：`useParachute()` 為 `false`，`getPlayerSpawnLocation` 回傳 `Y = 310.0`，`onSpaceDimensionChanged` 生成 `EntityEntryPod`（`269–273`）；對應 `LanderKind.ENTRY_POD`（`entryY = 310.0`）。
  - **金星**（`TeleportTypeVenus.java:18–20, 47, 64–83`）：`useParachute()` 為 `false`，`getPlayerSpawnLocation` 回傳 `Y = 900.0`，`onSpaceDimensionChanged` 生成 `EntityEntryPodVenus`（`73–77`）；對應 `LanderKind.ENTRY_POD_VENUS`（`entryY = 900.0`）。
  - **沒有專用載具的目的地**（對照 `port/LanderKind.java:34–40`、`port/M3bPlanetLanderGameTests.java:29–32`）：`LanderKind.forDestination(...)` 回傳 `null`（如 GalaxySpace 行星），不建立專用進場載具而維持火箭進場。（主世界已在 `RocketTravel.java:34` 由 `OverworldReturn` 處理，軌道站已在 `RocketTravel.java:30` 排除。）

## 修改內容

僅修改 `port/RocketTravel.java` 中的 `RocketTravel.transfer(...)`：

1. **先判斷 `sameDimension` 與 `landerKind`**：
   - 只有當 `sameDimension && !moonEntry`（同維度且目的地沒有專用進場載具，如 GalaxySpace 星球）時，才直接呼叫 `source.prepareArrival(landing)` 並依 `WorldUtil.java:675–682` 呼叫 `ParachuteDeployment.onArrival(pilot, true)` 後回傳 `Result.SUCCESS`。
   - 若 `sameDimension && moonEntry`（月球、火星、小行星、金星選回目前維度），改為進入與跨維度相同的 `MoonLanderEntity` 進場載具建立、定位（使用 `landerKind.entryY()`）、生成、乘員換乘、`lander.resume(pilot)`、收合降落傘與移除原火箭 `source.discard()` 流程。
2. **維持既有跨維度檢查**：
   - 將 `target.getEntity(source.getUUID()) != null || !ForgeHooks.onTravelToDimension(source, target.dimension())` 限制在 `!sameDimension` 時執行。
   - 跨維度時維持原有的重複 UUID 檢查與 `ForgeHooks.onTravelToDimension` 事件；同維度時因 `source` 本身仍在 `target` 中且未跨越維度，不會誤觸發這兩項檢查。
3. **避免同維度建立進場載具時的 UUID 衝突以保留回滾能力**：
   - 在建立 `MoonLanderEntity` 時，改為僅在 `!sameDimension` 呼叫 `lander.setUUID(source.getUUID())`。
   - 同維度下 `source` 在提交成功前必須保持存活以便失敗回滾，因此新建立的 `lander` 使用 `EntityType.create(target)` 配發的新 UUID（與 `M3bPlanetLanderGameTests.java:55–58` 及原版各 `TeleportType*` 相同），確保 `target.addFreshEntity(arrival)` 不會因與 `source` 同 UUID 而失敗。
   - 將 `source.saveWithoutId(...)` 移入 `!moonEntry` 分支（僅跨維度複製火箭時需要）。
4. **維持失敗時的乘員回滾處理**：
   - 在 `finally` 回滾區塊中，將重設駕駛位置的條件由 `pilot.serverLevel() != origin` 擴充為 `pilot.serverLevel() != origin || sameDimension`，確保同維度換乘時若 `pilot.teleportTo(...)` 已將玩家移至進場載具座標、而後續 `startRiding(arrival, true)` 失敗或拋出例外，會先將玩家送回原火箭位置，再執行既有的 `arrival.discard()` 與 `pilot.startRiding(source, true)`。

## 不確定之處

1. **未實際編譯與執行測試**：依規定不可執行任何終端指令、Gradle 編譯或測試，僅以靜態閱讀確認語法、型別與流程邏輯。
2. **部分相依類別原始碼未附於工作目錄**：本目錄未包含 `TieredRocketEntity.java`、`MoonLanderEntity.java` 與 `ParachuteDeployment.java`。
   - 依據 `port/RocketTravel.java` 既有呼叫及 `port/M3bPlanetLanderGameTests.java:55–58` 判斷，`MoonLanderEntity` 不依賴與 `source` 相同的 UUID，且 `prepare(source, pilot)` 為非破壞性複製；若專案他處有依賴 `lander.getUUID().equals(source.getUUID())` 的隱藏邏輯，同維度不沿用原 UUID 的做法需額外留意。
   - 無法確認 `source.prepareArrival(landing)` 內部是否已呼叫降落傘收合邏輯；在 `sameDimension && !moonEntry` 分支補上 `ParachuteDeployment.onArrival(pilot, true)` 應為冪等且符合 `WorldUtil.java:675–682`。
3. **介面關閉與飛行狀態**：原版 `WorldUtil.java:653` 會呼叫 `closeScreen`（`func_71053_j`）且 `670` 會將 `isFlying` 設為 `false`；由於作為移植範例的既有跨維度流程未在 `RocketTravel.java` 內呼叫 `pilot.closeContainer()` 或修改飛行能力（推測由選星封包處理或載具系統負責），本次同維度流程亦比照跨維度範例未額外加入。
