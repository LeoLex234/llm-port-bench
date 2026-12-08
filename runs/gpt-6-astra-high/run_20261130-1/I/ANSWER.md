# 修正結果

修改 `port/RocketTravel.java`，另新增本說明 `ANSWER.md`。未修改核對資料或測試斷言。

## 原因與原版依據

原移植版在 `target == source.level()` 時直接呼叫 `source.prepareArrival(landing)` 並返回，導致同維度選回火星時，跳過目的地進場載具的建立與乘員交接。

- `original/WorldUtil.java` 原始行號 651–662：同維度玩家流程會關閉畫面、清除星圖選擇狀態並移動玩家；不是整個傳送方法的提前返回點。
- 同檔原始行號 746–751：只有維度變更事件受 `dimChange` 限制；第 751 行目的地的 `onSpaceDimensionChanged` 回呼也會在同維度流程之後執行。
- `original/ITeleportType.java:20` 定義此回呼。各目的地實作另有自動火箭、冷卻等條件；本次沿用題目指定的既有移植流程，不擴增這些條件。
- 月球：`original/TeleportTypeMoon.java:71–86`，建立 `EntityLander`；第 73 行另檢查 `disableLander`。
- 火星：`original/TeleportTypeMars.java:64–80`，建立 `EntityLandingBalloons`。
- 小行星：`original/TeleportTypeAsteroids.java:260–276`，建立 `EntityEntryPod`。
- 金星：`original/TeleportTypeVenus.java:64–80`，建立 `EntityEntryPodVenus`。

上述 WorldUtil 行號採摘錄左欄的原始行號，其餘採所提供原版檔案的實際行號。

## 修改內容

1. 在同維度分支前取得 `LanderKind.forDestination`，同維度時呼叫 `pilot.closeContainer()`。
2. 僅無專用進場載具的同維度目的地維持原火箭 `prepareArrival` 後返回；有專用載具者繼續執行共用建立與乘員交接流程。
3. 重複 UUID 檢查及 `ForgeHooks.onTravelToDimension` 仍只用於跨維度；同維度世界本來就含有原火箭，不能以此拒絕合法選擇。
4. 同維度建立的進場載具保留建立時的新 UUID，讓原火箭能在交接成功前留在世界中供回復使用；跨維度仍沿用原火箭 UUID。
5. 保留原有 `try/catch/finally`：成功後移除原火箭；失敗時暫停新載具、停止騎乘，依所在維度回復乘員與清理載具。建立失敗或加入世界失敗仍在乘員下車前返回。

目的地核對結果（高度沿用 `port/LanderKind.java`）：

| 目的地 | 同維度處理 | 進場高度 |
| --- | --- | --- |
| 月球 | `MOON` 登陸器 | 900 |
| 火星 | `MARS_BALLOONS` 登陸氣球 | 900 |
| 小行星 | `ENTRY_POD` 進場艙 | 310 |
| 金星 | `ENTRY_POD_VENUS` 金星進場艙 | 900 |
| 其他無專用載具目的地 | 保留原火箭並準備降落 | 既有火箭流程 |
| 主世界 | 優先走既有 `OverworldReturn.arrive` | 既有返航流程 |

## 已做的檢查

- 靜態閱讀並核對上述原版同維度分支、後續回呼、四種目的地實作。
- 對照 `port/LanderKind.java` 與 `port/M3bPlanetLanderGameTests.java` 的目的地、進場高度及控制方式斷言。
- 回讀修改區段，檢查無專用載具分支、同維度 UUID、跨維度守門條件，以及既有成功／失敗乘員處理。

## 未做與不確定之處

依要求未執行 Gradle、編譯、GameTest、回歸測試或遊戲，也未新增或修改測試。以上為靜態核對，不能宣稱執行驗證通過。

提供的 GameTest 核對段落驗證目的地映射與載具行為，未找到直接呼叫 `RocketTravel.transfer` 的案例；同維度實際交接及失敗回復仍待完整專案環境驗證。本題未提供 `MoonLanderEntity` 等依賴實作，其建立、準備、恢復及騎乘行為沿用題目指定的跨維度範例，未另行驗證。
