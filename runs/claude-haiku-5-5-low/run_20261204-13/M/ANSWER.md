# M 題答案：偶發的發電量錯誤

## 1. 根本原因

**`src/mcsim/SolarPanel.java:33`**（修改前）的 `countClearCells()` 用 `world.canSeeSky(...)` 判斷每一格頭上有沒有東西擋住。

`canSeeSky` 經由 `World.java:105` → `LevelLightView.java:22-23` → `LightEngine.getSkyLevel`，讀的是 `Chunk` 裡**儲存的天光值**（`skyLight >= 15` 才算看得到天）。這個儲存值不是方塊一改就更新：

- `World.setBlock`（`World.java:78`）只呼叫 `LightEngine.onBlockChanged`，它把重算工作丟進 `LightEngine.queue`（`LightEngine.java:76-77`）。
- 真正的重算在 `LightEngine.runUpdates(max)` 裡做，而且每 tick 只處理有限的數量（`World.tick()` 裡 `maxLightUpdatesPerTick`，預設 256，`World.java:12`、`119`）。

所以擋板放下的**當 tick**，若佇列還沒被處理到那一格，`canSeeSky` 仍回傳舊值，發電量就還是 9 格。佇列什麼時候被清空，取決於當下排了多少工作、以及 tick 跑得多快，這就是「有時候對、有時候錯」的來源：

- 測試：run 1 失敗（`expected 8 but was 9`），同一份建置的 run 2 通過，正是佇列處理時序不同造成的。
- 遊戲：玩家回報「伺服器卡頓時，擋板放上去後一秒內還是 9 格」。卡頓時 tick 跟不上、佇列積壓更久，舊的天光值保留更久，所以「過幾秒才變」；不卡時佇列很快清空，看起來就是立刻少一格。

原始碼中的 `HeightMap`（`HeightMap.java:3-5`）註解寫的是「在方塊改變時同步更新」，而 `World.getHeight` 正是讀它，所以它不受佇列影響。

## 2. 怎麼修

`SolarPanel.countClearCells()` 改成直接用同步更新的高度圖判斷：格子的 `y` 只要 `>= world.getHeight(x, z)`（最高擋光方塊之上的第一個空位）即代表頭頂沒有擋光方塊。這與原本 `skyLight >= 15` 的語意一致：只要上方有任何 `opacity > 0` 的方塊，儲存天光就會被扣到 15 以下，也就是 `absorbsLight()` 的定義。

```java
BlockPos above = center.offset(dx, 1, dz);
if (above.y() >= world.getHeight(above.x(), above.z())) {
```

只改了 `SolarPanel`，沒有動 `LightEngine` 的預算，也沒有改 `canSeeSky` 本身，所以其他系統（作物、怪物生成、草地）行為不變。

## 3. 不確定之處

- **無法執行測試。** 依題目規定我沒有編譯或跑測試，以上是讀程式碼推論出的結果，尚未驗證 `solar.nineClearCellsAfterBaffleSameTick` 會通過，也沒有確認其他測試不受影響。
- **測試失敗的確切時序來源沒有在 `src/` 中看到。** 測試原始碼不在題目內，我推測它是在 `setBlock` 之後、下一次 `tick()` 之前就讀取發電量；若測試是在 `settleLighting` 或別的時機讀取，本修法仍然正確，但我無法確認測試的讀取時點。
- **同類問題可能還存在於其他系統。** `GrassSystem.java:32`、`MobSpawner.java:75` 也用 `canSeeSky`，因此同樣會受延遲的天光值影響。玩家日誌裡「火把拿掉後怪物生成晚一點」與「農地蓋屋頂後小麥多長一階」被玩家自己當成正常現象，我沒有動它們，因為題目要求不要改壞其他功能，且我無法在不執行測試的情況下確認改動是否符合原版行為。若要一併修，可考慮讓 `LevelLightView.isSkyVisible` 改用高度圖，但那會改變這些系統的行為，需要對照測試。
- **`World.setMaxLightUpdatesPerTick` 的預設 256** 本身沒有改。只要其他地方仍依賴儲存天光，卡頓時的延遲就仍會存在；我只是讓太陽能板不再依賴它。
