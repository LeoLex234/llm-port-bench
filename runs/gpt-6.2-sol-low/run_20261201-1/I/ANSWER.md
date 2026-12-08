# 星圖選回目前的星球

## 原因與原版依據

`RocketTravel.transfer` 原先在同一個 `ServerLevel` 直接呼叫來源火箭的 `prepareArrival` 並回傳成功，跳過目的地載具選擇，玩家因此仍坐在火箭上。原版 `WorldUtil.java:649–667` 的同維度分支會關閉容器、清除星圖選擇狀態並移動玩家。接著 `WorldUtil.java:746–752` 只將 Forge 維度切換事件放在 `dimChange` 條件內，兩種路徑都呼叫 `ITeleportType.onSpaceDimensionChanged`。目的地回呼會檢查 `ridingAutoRocket` 與各自的進場條件。

| 目的地 | 專用載具與進場高度 | 原版依據 |
| --- | --- | --- |
| 月球 | `EntityLander`，Y=900 | `TeleportTypeMoon.java:48,71–86` |
| 火星 | `EntityLandingBalloons`，Y=900 | `TeleportTypeMars.java:47,64–80` |
| 小行星 | `EntityEntryPod`，Y=310 | `TeleportTypeAsteroids.java:94,260–276` |
| 金星 | `EntityEntryPodVenus`，Y=900 | `TeleportTypeVenus.java:47,64–80` |

## 修改內容

- `port/RocketTravel.java` 讓同維度且有專用載具的目的地共用既有的 `LanderKind`、載具建立及乘員交接流程。同維度的進場載具使用自己的 UUID，來源火箭保留到交接成功。若交接失敗，既有回復流程會嘗試將玩家送回來源位置並重新乘坐來源火箭，且清除失敗的進場載具。
- 一般無專用載具的同維度目的地關閉容器後，沿用原本的火箭降落行為。主世界仍經由 `OverworldReturn`。跨維度保留目的地 UUID 衝突檢查、Forge 維度切換檢查與原有的乘員回復流程。
- `ANSWER.md` 記錄原版依據、變更與驗證範圍。

## 檢查與未驗證事項

以靜態閱讀對照原版回呼、`LanderKind.java` 與 `M3bPlanetLanderGameTests.java` 的載具及進場高度斷言，並檢查同維度成功與失敗分支。依題目要求，未執行 Gradle、編譯、GameTest 或遊戲。同維度實際乘坐、關閉畫面及交接失敗後的回復仍待執行期驗證。
