# 完成內容

## 原因與原版依據

`RocketTravel.transfer` 的同維度分支原本只呼叫 `source.prepareArrival(landing)` 後回傳，沒有關閉星圖容器，也沒有讓玩家離開火箭，因此玩家選回目前星球後仍維持乘坐狀態。

原版 `WorldUtil.java:651–662` 在同維度流程中先關閉玩家畫面，再把玩家／既有火箭移到進場位置；`WorldUtil.java:710–717` 在既有火箭完成加入世界後讓玩家離乘。最後仍會執行 `WorldUtil.java:746–751` 的目的地回呼。

四種專用進場載具都只會在「不是乘既有自動火箭」時建立：

- 月球：`TeleportTypeMoon.java:71–87`
- 火星：`TeleportTypeMars.java:64–80`
- 小行星：`TeleportTypeAsteroids.java:260–276`
- 金星：`TeleportTypeVenus.java:64–80`

因此同維度且已有火箭時，不應再建立月球艇、降落氣球或進場艙；沒有專用載具的目的地也同樣保留既有火箭。跨維度流程既有的目的地載具選擇則維持不變。

## 修改內容

只修改 `port/RocketTravel.java` 的同維度成功分支：

1. 呼叫 `pilot.closeContainer()` 關閉星圖／容器。
2. 保留 `source.prepareArrival(landing)`，讓既有火箭進入原本的抵達流程。
3. 呼叫 `pilot.stopRiding()`，使玩家抵達後不再坐在火箭上。

跨維度的重複實體檢查、Forge 維度旅行檢查、目的地載具建立，以及失敗時移除抵達實體、回傳原維度並重新乘上來源火箭的處理均未更動。

## 檢查

- 靜態核對 `WorldUtil.java` 的同維度分支、離乘處理與後續回呼。
- 靜態核對月球、火星、小行星與金星的 `onSpaceDimensionChanged` 條件。
- 靜態檢查修改後的 `RocketTravel.transfer`，確認跨維度與失敗回滾區塊未變更。

依題目限制，未執行 Gradle、編譯、GameTest 或遊戲。

## 尚未做或不確定之處

未做執行期驗證；是否能通過專案完整編譯與 GameTest 尚未確認。
