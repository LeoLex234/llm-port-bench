# 星圖選回目前的星球

## 原因與原版依據

`RocketTravel.transfer` 原先在同維度直接對原火箭呼叫 `prepareArrival` 並回傳成功，因此玩家選回火星時略過了火星的進場載具。原版 `WorldUtil.java` 第 651–662 行在同維度關閉介面、清除星圖選擇狀態並移動玩家。第 746–752 行對玩家一律呼叫目的地的 `onSpaceDimensionChanged`，其中跨維度事件才由 `dimChange` 決定是否發送。回呼的第三個參數取決於 `ridingRocket != null`。原版在第 710–717 行另行處理傳入 `ridingRocket` 的生成及乘坐。

| 目的地 | 同維度抵達行為 | 原版或移植依據 |
| --- | --- | --- |
| 月球 | 月球登陸艇 `MOON`，Y=900 | `TeleportTypeMoon.java` 第 48、71–86 行 |
| 火星 | 登陸氣球 `MARS_BALLOONS`，Y=900 | `TeleportTypeMars.java` 第 47、64–80 行 |
| 小行星 | 進入艙 `ENTRY_POD`，Y=310 | `TeleportTypeAsteroids.java` 第 123、260–276 行 |
| 金星 | 金星進入艙 `ENTRY_POD_VENUS`，Y=900 | `TeleportTypeVenus.java` 第 47、64–80 行 |
| 無專用載具的一般目的地 | 乘坐原火箭進場 | `LanderKind.forDestination` 回傳 `null`，且 `M3bPlanetLanderGameTests` 註明 GalaxySpace 星球沿用火箭。主世界仍走既有的 `OverworldReturn`。 |

表中的高度採用移植版既有的 `LanderKind.entryY()`。

## 修改內容

- `port/RocketTravel.java` 讓同維度的專用載具共用既有交接流程。新載具沿用建立時的 UUID，讓原火箭可以繼續留在同一世界，直到玩家成功登乘且交接完成。同維度進場會關閉容器介面。
- 保留跨維度的 UUID 衝突檢查、Forge 維度旅行檢查及目的地載具的 UUID 沿用方式。建立或加入載具失敗時，玩家仍乘坐原火箭。若同維度的移動或登乘失敗，沿用交接回復流程，嘗試將玩家移回原火箭、移除新載具並讓玩家重新登乘。
- `ANSWER.md` 記錄原版行號、修改及驗證範圍。

## 檢查與未驗證項目

靜態對照原版同維度分支、回呼及四個目的地實作，並核對 `LanderKind`、既有 GameTest 斷言及修改後的成功與失敗路徑。未執行 Gradle、編譯、GameTest 或啟動遊戲。實際登乘、介面同步及失敗後重新登乘仍未在遊戲中驗證。原版回呼的冷卻時間及月球登陸艇停用設定沿用此次任務所給的既有移植範圍，沒有新增對應邏輯。
