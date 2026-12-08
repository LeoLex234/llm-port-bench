# 星圖選回目前的星球

已修改 `port/RocketTravel.java` 的 `transfer`。原先只要目的地等於目前世界，就會呼叫 `source.prepareArrival(landing)` 並回報成功。火星的進場氣球因此從未建立，玩家也一直乘坐原火箭。

## 原版依據與目的地核對

`WorldUtil.java:651–662` 在同維度分支關閉畫面、清除星圖選擇狀態、決定進場位置並移動玩家。接著，`WorldUtil.java:746–752` 只對跨維度旅行發送維度變更事件，兩條路徑都會呼叫 `type.onSpaceDimensionChanged(...)`。各目的地在回呼內檢查自動火箭、冷卻等條件，再建立對應載具。

| 目的地 | 移植版進場載具 | 載具進場 Y | 原版位置與載具依據 |
| --- | --- | ---: | --- |
| 月球 | 月球登陸器（`MOON`） | 900 | `TeleportTypeMoon.java:48、71–87` |
| 火星 | 著陸氣球（`MARS_BALLOONS`） | 900 | `TeleportTypeMars.java:47、64–80` |
| 小行星 | 進場艙（`ENTRY_POD`） | 310 | `TeleportTypeAsteroids.java:93–94、122–123、260–276` |
| 金星 | 金星進場艙（`ENTRY_POD_VENUS`） | 900 | `TeleportTypeVenus.java:47、64–80` |

## 修改與失敗處理

同維度選擇通過著陸點檢查後呼叫 `pilot.closeContainer()`。有專用載具時，依 `LanderKind.forDestination` 共用跨維度的準備、定位與換乘流程。同世界的新載具使用自己的 UUID，讓原火箭能保留到玩家成功登乘。一般目的地若沒有專用載具，玩家留在原火箭，由 `source.prepareArrival(landing)` 準備降落。主世界返回與空間站仍走各自的專用入口。

跨維度旅行保留目標世界的 UUID 衝突檢查與 Forge 旅行鉤子。新載具建立或加入世界失敗時，玩家仍坐在原火箭上。若同維度換乘在下車後失敗，程式會嘗試將玩家送回原火箭位置、移除新載具並讓玩家重新登乘。

## 檢查與未驗證事項

已逐項比對四個原版目的地實作、`port/LanderKind.java` 和 `port/M3bPlanetLanderGameTests.java` 的對應與高度斷言，並靜態核對換乘成功、生成遭拒及登乘失敗的分支。現有 GameTest 直接建立載具，沒有透過星圖呼叫 `transfer`。依題意未執行 Gradle、編譯、測試或遊戲，實際星圖換乘及失敗回復行為尚未在執行時驗證。
