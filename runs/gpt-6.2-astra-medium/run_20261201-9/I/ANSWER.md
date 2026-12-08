# 星圖選回目前的星球

修改 `port/RocketTravel.java` 的 `transfer`，並新增本說明。原先只要目的地與來源是同一個世界，就直接呼叫 `source.prepareArrival(landing)` 並回報成功。這使玩家選回火星時跳過了目的地載具選擇，繼續乘坐原火箭。

## 原版依據

`WorldUtil.java:651–662` 的同維度分支會關閉玩家介面、清除星圖選擇狀態、決定抵達位置並移動玩家。`WorldUtil.java:746–751` 只有維度變更事件受 `dimChange` 限制，第 751 行的 `onSpaceDimensionChanged` 在同維度也會執行。各目的地在符合進場條件時使用下列載具。

| 目的地 | 移植版進場載具與高度 | 原版高度與載具依據 |
|---|---|---|
| 月球 | 月球登陸器，Y=900 | `TeleportTypeMoon.java:48, 71–86` |
| 火星 | 登陸氣球，Y=900 | `TeleportTypeMars.java:47, 64–77` |
| 小行星 | 小行星進入艙，Y=310 | `TeleportTypeAsteroids.java:94, 260–273` |
| 金星 | 金星進入艙，Y=900 | `TeleportTypeVenus.java:47, 64–77` |

## 修改與核對

同維度選回上述目的地時，現在會依 `LanderKind.forDestination` 走既有載具準備及登乘流程。新載具使用自己的 UUID，讓原火箭能留在同一世界直到交接成功。載具成功加入世界後，才關閉玩家介面、下車、移到進場高度並登乘。成功後沿用既有收傘處理（原版見 `WorldUtil.java:675–682`），再移除原火箭。

一般同維度目的地若沒有專用載具，會關閉介面並由原火箭執行 `prepareArrival`。主世界返回仍優先交給 `OverworldReturn` 處理。跨維度仍檢查目的地 UUID 衝突及 Forge 維度旅行掛鉤。

人工對照了 `LanderKind.java` 與 `M3bPlanetLanderGameTests.java` 的目的地對應，也檢查了交接失敗的控制流程。建立或加入載具失敗時，乘員仍在原火箭上。同維度換乘失敗且玩家仍在原世界時，既有回復流程會暫停並移除新載具，再嘗試讓玩家騎回原火箭。

依題意未執行 Gradle、編譯、測試或啟動遊戲。實際登乘與失敗回復僅經靜態核對。
