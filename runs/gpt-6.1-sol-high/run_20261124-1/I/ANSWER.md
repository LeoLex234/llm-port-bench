# 同維度星圖返回修正

## 原因與原版依據

`port/RocketTravel.java` 的同維度分支只呼叫 `source.prepareArrival(landing)` 就回傳，跳過後面的目的地載具選擇、建立及乘員交接，所以從火星升空再選火星仍坐在火箭上。

- `original/WorldUtil.java` 摘錄左欄 **651–662**：同維度玩家選擇仍關閉畫面、清除星圖狀態並移動玩家；**746–751**：只有維度變更事件受 `dimChange` 限制，目的地 `onSpaceDimensionChanged` 回呼不受限制。
- 月球：`original/TeleportTypeMoon.java:71–86`，回呼建立並加入 `EntityLander`。
- 火星：`original/TeleportTypeMars.java:64–80`，回呼建立並加入 `EntityLandingBalloons`。
- 小行星：`original/TeleportTypeAsteroids.java:260–276`，回呼建立並加入 `EntityEntryPod`；**94** 的進場高度為 310。
- 金星：`original/TeleportTypeVenus.java:64–80`，回呼建立並加入 `EntityEntryPodVenus`。

以上回呼仍有原版的自動火箭、冷卻或設定條件；本次依題目提供的既有移植流程修正同維度分支，未擴充這些條件。

## 修改內容

僅修改程式檔 `port/RocketTravel.java`，另新增本說明 `ANSWER.md`。

- 提前取得 `LanderKind`。月球、火星、小行星與金星的同維度選擇共用既有載具建立、進場高度、傳送、乘坐、降落傘處理及成功後移除來源火箭的流程。
- 同維度新載具保留新 UUID，避免與尚未移除的來源火箭衝突；跨維度仍沿用來源 UUID。
- 來源 UUID 衝突檢查與 `ForgeHooks.onTravelToDimension` 仍只用於跨維度，條件與原流程相同。
- 同維度在交接前呼叫 `closeContainer()`；沒有專用載具的目的地仍保留來源火箭並呼叫 `prepareArrival`。既有 OverworldReturn 分流維持原樣。
- 沿用既有失敗時暫停載具、卸下乘員、丟棄失敗副本並重新乘坐來源火箭的處理；同維度失敗也會嘗試傳回來源位置，避免只因仍在原維度就略過位置回復。

## 已做的檢查

僅靜態閱讀與人工核對：原版同維度分支及後續回呼、四個目的地實作、`port/LanderKind.java` 映射與高度，以及 `port/M3bPlanetLanderGameTests.java` 的既有斷言。核對結果為月球登陸器、火星氣球、小行星進入艙、金星進入艙；沒有專用載具時保留火箭。未修改核對資料或測試斷言。

## 未執行與不確定之處

依任務限制，未執行 Gradle、編譯、GameTest、其他測試或遊戲。現有 GameTest 核對的是載具映射與下降行為，無法證明本次同維度交接與失敗回復已通過實際執行；這些行為仍需後續執行驗證。本題未提供來源火箭與登陸器實作，因此其內部狀態、乘坐與存檔行為沿用既有流程，未另行驗證。
