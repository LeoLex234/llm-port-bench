# 星圖選回目前的星球

## 原因與依據

- 原版 `original/WorldUtil.java` 摘錄行 651–670 是同維度玩家流程：以 `func_71053_j` 關閉星圖介面（行 653），當玩家乘坐火箭時取火箭位置作為目的位置（行 656–657），執行同維度移動（行 662），並在其後清除飛行狀態（行 670）。行 673–682 依 `ridingRocket` 是否為空決定降落傘狀態；火箭乘員不會進入徒步者降落傘路徑。
- 原版 `original/WorldUtil.java` 行 710–718 及 751 顯示跨維度時才把火箭加入新世界並解除玩家騎乘，隨後呼叫目的地的 `onSpaceDimensionChanged`。月球、火星、小行星、金星的載具建立分別可見於 `original/TeleportTypeMoon.java` 行 71–87、`original/TeleportTypeMars.java` 行 64–80、`original/TeleportTypeAsteroids.java` 行 260–276、`original/TeleportTypeVenus.java` 行 64–80。`port/LanderKind.java` 行 34–39 對應四種載具，其他維度回傳 `null`。
- 移植版 API 名稱依任務對照：`func_71053_j` 是 `closeContainer`，`func_184220_m` 是 `stopRiding`。`port/RocketTravel.java` 原本同維度分支只呼叫 `prepareArrival`，玩家仍掛在火箭上，故選回原星球後仍坐在火箭上。

## 修改內容

只修改 `port/RocketTravel.java`。在同維度分支關閉星圖容器、解除玩家騎乘，並將玩家移到火箭目前座標，再呼叫既有的 `source.prepareArrival(landing)`。跨維度的落點檢查、旅行 Hook、進場載具建立及失敗時恢復乘員的流程均未改動。月球、火星、小行星、金星仍由既有跨維度進場流程選載具；沒有專用載具的目的地沿用火箭抵達流程。

## 不確定之處

- 原版摘錄只顯示同維度分支呼叫 `forceMoveEntityToPos`，未附該方法定義；因此本修改按題目提供的新版名稱對照，採用 `closeContainer`、`stopRiding` 與既有玩家 `teleportTo` API。未執行編譯或測試，API/遊戲內結果尚未驗證。
- `port/M3bPlanetLanderGameTests.java` 是目的地載具核對資料，沒有本題同維度星圖回選的專項測試。

## 檢查

- 閱讀 `TASK.md`、`port/RocketTravel.java`、`port/LanderKind.java`、`port/M3bPlanetLanderGameTests.java` 及指定原版檔案/回呼。
- 依任務要求未執行指令型建置、Gradle、編譯或測試，也未啟動遊戲。
