# 偶發的發電量錯誤

## 1. 根本原因

`SolarPanel.countClearCells`（修改前 `SolarPanel.java:33`）用 `World.canSeeSky` 數九格裡有幾格看得到天。`canSeeSky`（`World.java:105-107`）只看快取天光是不是 15（`LevelLightView.java:23`，`getSkyLevel >= 15`）。

方塊放下去時，天光不會重算。`LightEngine.onBlockChanged`（`LightEngine.java:76-78`）只把該柱排進佇列；`World.tick`（`World.java:119`）每 tick 最多消化 `maxLightUpdatesPerTick`（`World.java:12`，預設 256）筆。擋板放下的當下，那一格的天光仍是 15，九格全算晴空，所以測試看到 9 而不是 8。

會時好時壞，是因為結果取決於這筆 `SKY_COLUMN` 排到沒有。佇列很短時，同一個 tick 結尾的 `runUpdates` 就會把它算完，格數變成 8（第二次全過）。爆炸會讓每個被炸掉、不透明度有變的方塊各排一筆更新；日誌裡伺服器落後 40 tick、擋板放上一秒內仍量到 9 格，就是預算被前面的更新用完，這一柱還沒輪到。同一套測試兩次的佇列深度不一樣，斷言有時落在重算前、有時落在重算後。

高度圖沒有這個延遲。`Chunk.setState` 會同步呼叫 `HeightMap.onBlockSet`（`HeightMap.java:33-48`），最高吸光方塊在 `setBlock` 返回前就更新了。

## 2. 怎麼修

`SolarPanel` 改為用 `World.getHeight` 判斷頭頂那一格：`y >= getHeight(x, z)` 才算看得到天。這與天光重算完成後的「沒有吸光方塊擋在這一格或更上面」相同（不透明方塊、樹葉都算；玻璃與太陽能板本身 opacity 為 0，不算），但在擋板放下的同一個 `setBlock` 裡就生效，不再等光照佇列。

白天、下雨減半、`GEN_PER_CELL` 都沒改。天光與方塊光仍照舊延遲更新。

## 3. 不確定之處

- 沒改 `LevelLightView.isSkyVisible` / `World.canSeeSky`。草地死亡、怪物日曬、`WorldStats.skyExposure`、`LightProbe` 仍讀快取天光。若測試是自己用 `canSeeSky` 數九格、而不是呼叫 `countClearCells` / `getGeneration`，那個讀法還是會慢一拍。
- 小麥在排程 tick 裡用 `getBrightness`，而且排程跑在每 tick 的光照更新之前，所以屋頂蓋下去後仍可能再長一階。火把移除後怪物生成要等方塊光重算。玩家把這兩件當成正常延遲，因此沒動。
- 沒有實際編譯或跑測試（題目禁止）。天光重算後與高度圖在「能不能見天」上應一致，但若有測試在光照尚未消化時，故意要求太陽能板仍報 9 格，那會跟這次修正相反。
