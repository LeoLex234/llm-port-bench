# 星圖選回目前的星球

## 原因與依據

原版 `WorldUtil.java` 的同維度分支會先關閉星圖介面、清除星球選擇狀態，再以火箭位置作為玩家的移動位置（原始行號 649–667）。後續流程會將玩家從 `ridingRocket` 卸下（原始行號 710–728）。這條路徑沒有建立另一個載具；目的地回呼收到 `ridingAutoRocket` 後，也不會再建立專用進場載具。

專用載具只在非自動火箭抵達時建立：月球建立 `EntityLander`（`TeleportTypeMoon.java:71–102`）；火星建立 `EntityLandingBalloons`（`TeleportTypeMars.java:64–83`）；小行星建立 `EntityEntryPod`（`TeleportTypeAsteroids.java:260–279`）；金星建立 `EntityEntryPodVenus`（`TeleportTypeVenus.java:64–83`）。因此同維度選擇應讓原火箭繼續進場，並使玩家離開火箭，不另造載具。沒有專用載具的目的地維持火箭進場流程。

跨維度時，原版會把火箭加入目的地世界並卸下玩家，之後才呼叫目的地的 `onSpaceDimensionChanged`（`WorldUtil.java` 原始行號 710–751）。月球、火星、小行星及金星的移植載具對應也與 `LanderKind.java` 及 `M3bPlanetLanderGameTests.java` 的核對資料一致。

## 修改內容

只修改 `port/RocketTravel.java`。在同維度分支關閉玩家容器介面、讓玩家離開火箭，再呼叫原火箭的 `prepareArrival(landing)`。跨維度分支及失敗時的乘員回復流程未變。

## 檢查與未確定事項

已檢視原版 `WorldUtil.java` 的同維度及後續乘員流程，並核對月球、火星、小行星、金星的回呼。依題目限制，未執行 Gradle、編譯或測試，也未啟動遊戲。尚未以 GameTest 驗證同維度抵達時玩家與火箭的實際位置及進場狀態。
