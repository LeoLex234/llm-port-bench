# 完成說明

## 原因與依據

原版 `original/WorldUtil.java:651–667` 的同維度流程會關閉選擇介面，將玩家移到選定位置；後續 `original/WorldUtil.java:710–717` 會重新生成／加入火箭並讓玩家重新乘坐。原版在 `original/WorldUtil.java:751` 才呼叫目的地的 `ITeleportType.onSpaceDimensionChanged`，而各目的地回呼都以 `ridingAutoRocket` 避免替火箭乘員再建立進場載具：月球 `original/TeleportTypeMoon.java:71–102`、火星 `original/TeleportTypeMars.java:64–83`、小行星 `original/TeleportTypeAsteroids.java:260–279`、金星 `original/TeleportTypeVenus.java:64–83`。

現有移植版同維度分支只有 `prepareArrival`，沒有完成同維度的重新定位、關閉容器與乘員重新掛接，因此補齊上述原版流程；同維度不建立 `LanderKind` 對應的進場載具。

## 修改內容

- 修改 `port/RocketTravel.java`。
- 同維度選擇時呼叫 `closeContainer`，解除玩家乘坐，將既有火箭移到安全落點，再以 `startRiding` 重新掛回玩家。
- 成功時重設墜落狀態、速度並執行抵達折傘處理。
- 同維度流程失敗時恢復火箭原位置與玩家乘員關係。
- 保留原有跨維度檢查、目的地進場載具建立，以及跨維度失敗回滾邏輯。

## 檢查與限制

- 已靜態檢查修改區段與原版摘錄行號。
- 依題目要求，未執行 Gradle、編譯、GameTest、`runClient` 或其他測試。
- 因未編譯或執行遊戲，尚未驗證實際 Minecraft 1.20.1 API 的編譯結果與同維度執行期行為。
