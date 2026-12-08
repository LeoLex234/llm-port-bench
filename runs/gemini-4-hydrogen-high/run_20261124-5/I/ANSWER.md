# 星圖選回目前星球之修正說明

## 原因與依據

1. **同維度流程遺漏專用進場載具切換**
   - 移植版 `port/RocketTravel.java` 原先在 `target == source.level()` 時直接呼叫 `source.prepareArrival(landing)` 並回傳 `Result.SUCCESS`（原第 41–44 行），未依照目的地判斷 `LanderKind.forDestination(target.dimension())`，導致從月球、火星、小行星或金星升空後選回同一顆星球時，玩家仍留在原本的 `TieredRocketEntity` 上，未切換為對應的進場載具。
   - **原版依據**：
     - `original/WorldUtil.java:651–671`：同維度分支（`else if (entity instanceof EntityPlayerMP)`）會關閉介面、將玩家移至 `type.getPlayerSpawnLocation(...)` 決定的降落高度，並繼續往下執行後續共用流程。
     - `original/WorldUtil.java:675–682`：處理降落傘收折（當有 `ridingRocket` 或 `!type.useParachute()` 時為 `false`）。
     - `original/WorldUtil.java:746–752`：`if (dimChange)`（第 747–749 行）僅包住 `firePlayerChangedDimensionEvent`，而 `type.onSpaceDimensionChanged(worldNew, (EntityPlayerMP)entity, ridingRocket != null)`（第 751 行，對應 `original/ITeleportType.java:20`）**無論是否跨維度都會執行**。
   - **各目的地 `ITeleportType` 實作核對**（對應 `port/LanderKind.java:12–40` 與 `port/M3bPlanetLanderGameTests.java:29–34`）：
     - **月球**：`original/TeleportTypeMoon.java:48, 71–103` 於高度 900（未停用登陸器時）生成 `EntityLander` 並讓玩家搭乘，對應 `LanderKind.MOON`（`entryY = 900.0`）。
     - **火星**：`original/TeleportTypeMars.java:47, 64–83` 於高度 900 生成 `EntityLandingBalloons`，對應 `LanderKind.MARS_BALLOONS`（`entryY = 900.0`）。
     - **小行星**：`original/TeleportTypeAsteroids.java:94, 98, 102, 106, 110, 123, 260–279` 於高度 310 生成 `EntityEntryPod`，對應 `LanderKind.ENTRY_POD`（`entryY = 310.0`）。
     - **金星**：`original/TeleportTypeVenus.java:47, 64–83` 於高度 900 生成 `EntityEntryPodVenus`，對應 `LanderKind.ENTRY_POD_VENUS`（`entryY = 900.0`）。
     - **沒有專用載具的目的地**（如 GalaxySpace 星球）：`LanderKind.forDestination(target.dimension()) == null`（`port/LanderKind.java:34–40`、`port/M3bPlanetLanderGameTests.java:29`「GS planets keep the rocket」），同維度時維持原本火箭（`source.prepareArrival(landing)`）。

2. **同維度改用進場載具時的既有檢查與乘員處理**
   - 跨維度檢查 `target.getEntity(source.getUUID()) != null || !ForgeHooks.onTravelToDimension(source, target.dimension())` 僅適用於跨維度；同維度時 `source` 仍在 `target` 中，若執行該檢查或對新建立的 `lander` 呼叫 `lander.setUUID(source.getUUID())`，會因為 `source` 尚未 `discard()` 而與 `source` 的 UUID 衝突，導致 `target.addFreshEntity(arrival)` 失敗。
   - 若同維度過程中 `pilot.startRiding(arrival, true)` 失敗或拋出例外，因 `pilot.serverLevel() == origin`，原先僅判斷 `pilot.serverLevel() != origin` 的回滾傳送會被跳過，使玩家停留在 `arrival` 的進場座標而非回到 `source` 原位置。

## 修改內容

僅修改 `port/RocketTravel.java`（`transfer` 方法）：
1. 提前判斷 `sameDimension = (target == source.level())` 與 `LanderKind landerKind = LanderKind.forDestination(target.dimension())`（`moonEntry = landerKind != null`）。
2. 僅在 `sameDimension && !moonEntry`（沒有專用進場載具的同維度選擇）時保留原本的 `source.prepareArrival(landing); return Result.SUCCESS;`。
3. 僅在 `!sameDimension` 時執行 `target.getEntity(source.getUUID()) != null || !ForgeHooks.onTravelToDimension(source, target.dimension())` 跨維度檢查。
4. 建立 `MoonLanderEntity` 時，僅在 `!sameDimension` 呼叫 `lander.setUUID(source.getUUID())`，避免同維度在提交成功並移除 `source` 前於 `target.addFreshEntity(arrival)` 發生 UUID 衝突。
5. 將 `CompoundTag saved` 移至 `!moonEntry` 分支內建立（`moonEntry` 分支並未使用 `saved`）。
6. 在 `try` 區塊追蹤 `pilotTeleported`，於 `finally` 失敗回滾中當 `pilot.serverLevel() != origin || (sameDimension && pilotTeleported)` 時，先將 `pilot` 傳送回 `origin` 的 `originalPosition` 再 `arrival.discard()` 與 `pilot.startRiding(source, true)`，確保同維度失敗時也能正確將乘員放回原火箭與原位置。

## 不確定之處

- 依題目規範未執行編譯、Gradle 或 GameTest，僅透過靜態閱讀與對照原版確認邏輯。
- 本資料夾未包含 `TieredRocketEntity.java`、`MoonLanderEntity.java`、`RocketArrivalFlight.java`、`OverworldReturn.java` 與 GalaxySpace 的 `ITeleportType` 原始碼，因此 `source.prepareArrival(landing)`（在 `!moonEntry` 同維度保留火箭時）是否已自行處理玩家高度／狀態，以及 `lander.prepare` / `pause` / `resume` 的內部細節係依據 `port/RocketTravel.java` 既有跨維度範例與 `port/M3bPlanetLanderGameTests.java` 推斷。
