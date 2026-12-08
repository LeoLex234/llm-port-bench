# 星圖選回目前的星球：同維度也要換成進場載具

## 原因
`port/RocketTravel.java` 原本在 `target == source.level()` 時只呼叫 `source.prepareArrival(landing)` 就回傳 SUCCESS。所以從火星升空後再選火星，玩家會一直坐在火箭上，不會換成登陸氣球。

## 原版依據
- `WorldUtil.java:651-671`：同維度分支。653 關閉畫面（`func_71053_j`），655 `setUsingPlanetSelectionGui(false)`。656-660 中 `ridingRocket` 為 null 時，用 `type.getPlayerSpawnLocation` 取得出生點，662 `forceMoveEntityToPos`。這個分支不會提前 return。
- `WorldUtil.java:673-682`：同維度和跨維度都會跑到這段共同的降落傘處理。
- `WorldUtil.java:710-717`：只有 `ridingRocket != null`（自動火箭）時，才會重新生成火箭並讓玩家坐上去（`func_184220_m`）。從星圖手動選擇時，玩家坐的火箭在選擇前就已經移除，所以 `ridingRocket` 為 null。
- `WorldUtil.java:746-751`：不論是否換維度，最後都會呼叫 `type.onSpaceDimensionChanged(worldNew, player, ridingRocket != null)`。`firePlayerChangedDimensionEvent` 只在 `dimChange` 時觸發（747-749）。
- 各目的地的 `onSpaceDimensionChanged`：
  - 月球 `TeleportTypeMoon.java:71-102`：生成 `EntityLander`，並在 86 行讓玩家坐上去。
  - 火星 `TeleportTypeMars.java:64-83`：72-76 生成 `EntityLandingBalloons`。
  - 小行星 `TeleportTypeAsteroids.java:260-279`：269-272 生成 `EntityEntryPod`，94/123 的高度是 310。
  - 金星 `TeleportTypeVenus.java:64-83`：73-76 生成 `EntityEntryPodVenus`。
  - 沒有專用載具的目的地（例如 GS 行星）：`LanderKind.forDestination` 回傳 null，這時保留火箭（見 `M3bPlanetLanderGameTests.java:29-32`）。

結論：同維度和跨維度一樣，都要依目的地換成對應的進場載具。

## 修改內容（只改 `port/RocketTravel.java`）
1. 先算 `LanderKind` 和 `sameLevel`，再分流：
   - 同維度且沒有專用載具：照原本的流程 `prepareArrival`，火箭自己降落，另外加上 `closeContainer()`（對應 653）。
   - 同維度且有專用載具：直接走和跨維度相同的建立流程。載具高度用 `entryY`（900，小行星 310），座標用 `findLanding` 的 x/z。接著讓玩家坐上載具、`resume`，降落傘收起，再 `closeContainer()`，最後移除原本的火箭。
   - 跨維度：照舊檢查 `getEntity(UUID)` 和 `ForgeHooks.onTravelToDimension`，流程沒有改。同維度不檢查這兩項，因為原版只在 `dimChange` 時才觸發換維度事件，而且同一個 level 裡原火箭本來就存在。
2. 同維度時不把原火箭的 UUID 複製給載具。原火箭在 commit 之前還留在同一個 level，UUID 重複的話 `addFreshEntity` 會失敗。跨維度仍照舊沿用原火箭的 UUID。
3. 失敗時的處理：原本只有「玩家已經不在原 level」才會傳送回去。但同維度時玩家留在同一個 level，只是被移到進場高度，所以條件改成 `pilot.serverLevel() != origin || sameLevel`。這樣同維度失敗時，會把玩家傳回原位，丟棄載具，再讓玩家坐回原火箭。跨維度的失敗處理沒有變。

## 不確定之處
- 原版的同維度流程還會把 `field_75100_b`（isFlying）設成 false（670 行，各 TeleportType 也有），並設定 `teleportCooldown`。移植版跨維度流程本來就沒有對應這兩項，所以這次也沒加，和跨維度保持一致。
- `closeContainer()` 放在成功之後才呼叫，沒有像原版那樣一進流程就呼叫。這樣失敗時玩家的選擇畫面不會被關掉，算是刻意的差異。如果移植版已經在其他地方關掉選擇畫面，這個呼叫只是多做一次、沒有影響。
- 同維度的載具改用新的 UUID。如果其他系統用 UUID 追蹤火箭，同維度和跨維度的行為會不一樣。
- 月球的 `ConfigManagerCore.disableLander`（`TeleportTypeMoon.java:20,48,73`）在移植版沒有對應的設定，沒有處理。
- 依題目規定，沒有編譯也沒有跑測試。
