# 星圖選回目前星球之修正說明

## 原因與依據

### 1. 原版行為與程式碼依據
依據 Galacticraft 1.12.2 原版邏輯：
- **同維度傳送流程與介面關閉**：
  在 `WorldUtil.java:651–671`（同維度 `!dimChange` 分支）中：
  - `WorldUtil.java:653`：調用 `player.func_71053_j()`（即新版 `closeContainer()`，原版 `closeScreen()`）關閉星圖 GUI，並重置玩家行星選擇狀態 `stats.setUsingPlanetSelectionGui(false)`。
  - `WorldUtil.java:670`：重置飛行狀態等玩家屬性。
- **進場載具之回呼調用**：
  在 `WorldUtil.java:746–752` 中：
  - `WorldUtil.java:748`：跨維度事件 `firePlayerChangedDimensionEvent`（對應 Forge 1.20.1 之 `ForgeHooks.onTravelToDimension`）僅在跨維度（`dimChange` 為 true）時觸發。
  - `WorldUtil.java:751`：不論是否跨維度，一律調用 `type.onSpaceDimensionChanged(worldNew, (EntityPlayerMP)entity, ridingRocket != null)`。
- **各目的地 `ITeleportType.onSpaceDimensionChanged` 實作**：
  - **月球**（`TeleportTypeMoon.java:71–103`）：在 `!ridingAutoRocket` 條件下生成登月艙 `EntityLander`，並將玩家移入騎乘。
  - **火星**（`TeleportTypeMars.java:64–83`）：生成火星登陸氣球 `EntityLandingBalloons`。
  - **小行星**（`TeleportTypeAsteroids.java:260–279`）：生成小行星進入艙 `EntityEntryPod`。
  - **金星**（`TeleportTypeVenus.java:64–83`）：生成金星進入艙 `EntityEntryPodVenus`。
  - **無專用進場載具目的地**（如 GalaxySpace 各星球）：`onSpaceDimensionChanged` 為空實作，因此玩家維持原火箭載具降落。

### 2. 移植版既有問題分析
- **過早短路攔截**：原 `port/RocketTravel.java:41–44` 在尚未判斷進場載具類型前，就對所有 `target == source.level()` 直接呼叫 `source.prepareArrival(landing)` 並返回 `Result.SUCCESS`。這導致玩家從火星選回火星（或月球選回月球等）時，未能進入原版的進場載具生成流程。
- **跨維度檢查衝突**：原程式第 45 行之 `target.getEntity(source.getUUID()) != null || !ForgeHooks.onTravelToDimension(...)` 屬於跨維度檢查。在同維度時，`source` 本身已在 `target` 世界中，且跨維度 hook 不應在同維度觸發；若未限定跨維度，同維度進入會誤判為 `TRANSFER_REJECTED`。
- **實體 UUID 重複**：在原版同維度中，舊火箭與新載具處於同一個世界。若登月艙在同維度強制使用 `lander.setUUID(source.getUUID())`，會造成 `ServerLevel.addFreshEntity` 檢測到已存在的實體 UUID 而失敗。

---

## 修改內容

僅修改 `port/RocketTravel.java`：
1. **載具類型判定提前**：
   在維度分支前先取得 `LanderKind landerKind = LanderKind.forDestination(target.dimension())`。
2. **同維度無專用載具處理**：
   若 `target == source.level() && landerKind == null`（如 GS 星球等無專用進場載具的目的地），調用 `pilot.closeContainer()` 關閉星圖介面，並保留原火箭進場 `source.prepareArrival(landing)` 返回 `Result.SUCCESS`。
3. **維持既有跨維度檢查**：
   將原有的 `target.getEntity(source.getUUID()) != null || !ForgeHooks.onTravelToDimension(...)` 限定在 `target != source.level()` 執行，確保跨維度檢查不變且同維度不受干擾。
4. **載具 UUID 與實體生成**：
   當目的地有專用載具（`moonEntry == true`）時，僅在跨維度（`target != source.level()`）時複製 `source.getUUID()`；同維度時讓載具維持自身新建的 UUID，使 `target.addFreshEntity(arrival)` 在同世界順利新增實體。
5. **關閉介面與乘員回滾保護**：
   在進入傳送騎乘流程時調用 `pilot.closeContainer()`（對應原版 `func_71053_j`）。完整保留原有 `finally` 區塊的 rollback 與乘員處理邏輯，確保在傳送或騎乘失敗時，乘員能安全放回原火箭 `source`。

---

## 不確定之處

- 原版中無專用載具星球在選回原維度時，火箭維持自然降落流程；移植版中 `source.prepareArrival(landing)` 負責計算與設置該降落流程，此處依既有移植版實作維持。
