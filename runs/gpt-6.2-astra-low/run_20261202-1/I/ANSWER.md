# 星圖選回目前星球

修改檔案為 `port/RocketTravel.java`，另新增本說明 `ANSWER.md`。

原版 `WorldUtil.java:651–662` 在同維度分支關閉玩家畫面、結束星圖選擇並定位玩家，之後仍於第 751 行呼叫目的地的 `onSpaceDimensionChanged`。移植版先前在同維度呼叫 `source.prepareArrival` 後立即回傳成功，因此選回火星會略過登陸氣球的建立與換乘。

| 目的地 | 移植版進場載具與高度 | 原版建立與生成位置 |
| --- | --- | --- |
| 月球 | 月球登陸艇，Y=900 | `TeleportTypeMoon.java:78–83` |
| 火星 | 登陸氣球，Y=900 | `TeleportTypeMars.java:72–76` |
| 小行星 | 進入艙，Y=310 | `TeleportTypeAsteroids.java:269–272` |
| 金星 | 金星進入艙，Y=900 | `TeleportTypeVenus.java:73–76` |

同維度通過降落點檢查後會關閉容器，依 `LanderKind.forDestination` 分流。有專用載具時共用既有的準備、定位、生成及換乘流程，進場高度取自該種類的 `entryY()`。新載具保留自身 UUID，讓來源火箭在同一世界內保留到換乘成功。生成失敗時玩家仍乘坐來源火箭，登乘失敗則沿用回復流程，移除新載具並嘗試讓玩家重新登上來源火箭。一般無專用載具的同維度目的地沿用來源火箭降落；主世界返回與太空站仍走原有的專用分流。

跨維度仍檢查目標世界的 UUID 衝突及 Forge 旅行事件，並保留既有載具識別與乘員回復流程。

靜態核對了原版同維度分支、後續回呼與四個目的地實作，並比對 `LanderKind.java` 及 `M3bPlanetLanderGameTests.java` 的種類與高度。依要求未執行 Gradle、編譯或測試。實際遊戲中的換乘、畫面關閉及失敗回復尚未驗證。
