# 星圖選回目前的星球

## 原因與原版依據

原本的移植在目的地等於來源世界時直接呼叫 `source.prepareArrival(landing)` 並回傳，因此選回火星時，玩家會繼續搭乘原火箭，跳過目的地載具的選擇與交接。

`WorldUtil.java:651–667` 的同維度分支會關閉選擇介面、清除選擇狀態並移動玩家。後續的 `WorldUtil.java:746–751` 只在維度變更時發送維度變更事件，目的地的 `onSpaceDimensionChanged` 在同維度也會呼叫，第三個參數是 `ridingRocket != null`（介面見 `ITeleportType.java:20`）。各目的地在未搭乘自動火箭且通過各自條件時建立進場載具。

| 目的地 | 原版載具與回呼行號 | 移植分支 |
| --- | --- | --- |
| 月球 | `EntityLander`，`TeleportTypeMoon.java:71–102` | `MOON`，Y=900 |
| 火星 | `EntityLandingBalloons`，`TeleportTypeMars.java:64–82` | `MARS_BALLOONS`，Y=900 |
| 小行星 | `EntityEntryPod`，`TeleportTypeAsteroids.java:260–278` | `ENTRY_POD`，Y=310 |
| 金星 | `EntityEntryPodVenus`，`TeleportTypeVenus.java:64–82` | `ENTRY_POD_VENUS`，Y=900 |
| 無專用載具的目的地 | 隨目的地實作決定 | 一般目的地同維度沿用原火箭，跨維度沿用火箭複本。主世界仍走既有的 `OverworldReturn`。 |

## 修改內容

- `port/RocketTravel.java` 先判定目的地載具，再決定是否沿用同維度火箭。四個有專用載具的目的地共用既有的載具準備、生成與登乘流程。同維度開始交接時關閉選擇介面。
- 同維度的新載具使用建立時取得的 UUID，讓原火箭可留在同一世界直到登乘成功。跨維度仍檢查目的地是否已有來源 UUID、呼叫 Forge 維度轉移鉤子，並沿用來源 UUID。共用回復流程會在玩家仍於來源世界時移除暫建載具並讓玩家重新登乘原火箭。
- `ANSWER.md` 記錄原版依據、分支核對與驗證限制。

## 檢查與未驗證事項

已靜態核對 `LanderKind.java:13–19,34–39` 的載具與高度、`M3bPlanetLanderGameTests.java:28–34,50–61` 的斷言和登乘用法，以及修改前後的落點檢查與失敗回復區塊。測試檔未修改。未執行 Gradle、編譯、遊戲或 GameTest，實際星圖關閉與同維度登乘、失敗回乘仍待遊戲驗證。原版的載具設定及冷卻條件仍以現有移植流程為限。
