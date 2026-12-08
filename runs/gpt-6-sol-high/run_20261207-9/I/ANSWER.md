# 同維度選回星球的進場載具

## 原因與原版依據

原版 `WorldUtil.java` 原始行號 651–662 會在同維度選擇時關閉玩家介面並移動玩家；原始行號 746–751 隨後仍呼叫目的地的 `ITeleportType.onSpaceDimensionChanged`。原版的月球 `TeleportTypeMoon.java:71–87` 建立登月艇，火星 `TeleportTypeMars.java:64–82` 建立降落氣球，小行星 `TeleportTypeAsteroids.java:259–279` 建立進場艙，金星 `TeleportTypeVenus.java:63–81` 建立金星進場艙。原版 `WorldUtil.java` 原始行號 673–682 也依進場狀態處理降落傘。原移植版的同維度分支僅呼叫 `source.prepareArrival`，因此玩家仍坐在升空火箭上。

## 修改內容

- `port/RocketTravel.java`：同維度目的地若有 `LanderKind`，依既有跨維度進場映射建立對應載具、加入世界、移動並重新搭載玩家，再移除原火箭；替換載具保留新 UUID，避免與同一世界中尚未移除的火箭衝突。
- 新進場載具建立或搭乘失敗時保留原火箭；已移動的玩家會嘗試回到原位置並重新搭乘原火箭。跨維度分支的檢查與處理未改動。
- 沒有專用進場載具的目的地沿用原本的火箭 `prepareArrival` 流程；地球返航仍走既有的 `OverworldReturn` 分支。

## 檢查與未確認事項

已靜態核對 `LanderKind.java:34–39`、`M3bPlanetLanderGameTests.java:27–34` 與上述原版回呼。依任務限制，沒有執行 Gradle、編譯或 GameTest；同維度實際搭乘與回復流程尚待執行環境驗證。
