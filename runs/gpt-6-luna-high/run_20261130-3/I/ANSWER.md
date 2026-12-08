# ANSWER

## 原因與依據

同維度目的地原本只呼叫 `source.prepareArrival(landing)`，玩家會繼續乘坐火箭下降，沒有套用目的地的進場載具。原版 `WorldUtil.java:653, 656–662` 會先關閉星圖介面並執行同維度移動；`WorldUtil.java:710–717` 會在有火箭時將玩家重新乘回火箭。原版回呼在 `WorldUtil.java:751` 收到是否乘坐自動火箭的狀態。

各目的地回呼所建立的載具可在原版核對：月球 `TeleportTypeMoon.java:71` 建立 lander、火星 `TeleportTypeMars.java:64` 建立降落氣球、小行星 `TeleportTypeAsteroids.java:260` 建立 entry pod、金星 `TeleportTypeVenus.java:64` 建立 Venus entry pod；這些回呼都只在 `!ridingAutoRocket` 時建立載具。移植版目的地映射見 `LanderKind.java:34–39`，進場高度與載具資料見 `LanderKind.java:12–19`。沒有專用載具的目的地則依原版火箭路徑保留火箭。

## 修改內容

只修改 `port/RocketTravel.java`：

- 同維度選擇時關閉目前介面。
- 月球、火星、小行星、金星依 `LanderKind` 建立目的地載具，將玩家移至載具並乘坐；成功後才移除原火箭。
- 建立或登乘失敗時移除新載具，將玩家送回原位置並重新乘回原火箭。
- 沒有專用載具的目的地仍呼叫 `source.prepareArrival(landing)`。
- 未修改既有跨維度流程、跨維度檢查或測試斷言。

## 檢查與未確認事項

- 靜態核對 `TASK.md`、`port/LanderKind.java`、`port/M3bPlanetLanderGameTests.java`，以及 `original/WorldUtil.java`、`original/ITeleportType.java` 和四個目的地的 `ITeleportType` 實作。
- 依題目限制未執行指令型測試、Gradle、編譯或遊戲，因此尚未確認編譯結果及 GameTest 行為。