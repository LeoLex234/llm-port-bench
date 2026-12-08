# ANSWER

## 失敗斷言

`regression-console.txt` 記載唯一失敗的必要測試：

`dev.galacticraftlegacy.galacticraft.gametest.AsteroidWalkwayAndKitGameTests#spaceWartNeverGrowsAndDropsNetherWart`

例外訊息：`GameTestAssertException: setTickRandomly(false) must stop growth`

對應 `FailingTest_excerpt.java` 第 17–19 行：

```java
BlockState young = wart.defaultBlockState();
h.assertTrue(!young.isRandomlyTicking() && Blocks.NETHER_WART.defaultBlockState().isRandomlyTicking(),
    "setTickRandomly(false) must stop growth");
```

`young` 是太空疣的預設狀態（`AGE == 0`）。斷言要求它**不**隨機刻，同時原版地獄疣的預設狀態**要**隨機刻。控制台只報這一則訊息，因此失敗的是 `!young.isRandomlyTicking()`：移植後的年輕太空疣仍在隨機刻。同方法裡掉落物、靈魂沙支撐、無碰撞、無對應物品的斷言沒有被報為失敗。

## 根因

`SpaceWartBlock` 繼承 `NetherWartBlock`，且沒有覆寫隨機刻判斷。1.20.1 的 `NetherWartBlock.isRandomlyTicking(BlockState)` 回傳 `state.getValue(AGE) < 3`。預設狀態年齡為 0，所以回傳 `true`，年輕太空疣會被排程並沿用父類的成長。

1.12.2 的 `setTickRandomly` 是方塊層級的旗標，與年齡無關。1.20.1 改由 `BlockBehaviour.isRandomlyTicking(BlockState)` 決定，子類可以覆寫。`NetherWartBlock` 已經依年齡覆寫，移植必須再覆寫一次，否則父類行為會蓋掉原版「永不隨機刻」。

## 原版依據

`original_BlockSpaceWart.java` 第 8 行（反編譯自 `BlockSpaceWart.java`）：

```java
this.func_149675_a(false);
```

`func_149675_a` 即 `setTickRandomly`（見 `TASK.md`）。建構子對這個方塊關掉隨機刻，所以任何年齡都不會成長。

同檔第 9 行 `this.func_149663_c(assetName)` 是 `setTranslationKey`。`TASK.md` 說明翻譯鍵已改由方塊註冊處理，不在這個類別裡重做。

1.20.1 的對應寫法見 `example/LegacyTorchBlock.java` 第 105–107 行：用 `isRandomlyTicking(BlockState)` 表達舊的 `setTickRandomly`，而不是改掉父類的 `randomTick`。

## 修改內容

只改 `SpaceWartBlock.java`：

- 覆寫 `isRandomlyTicking(BlockState)`，一律回傳 `false`。
- 測試檔未改。

這樣每個狀態都不會被排進隨機刻，`NetherWartBlock.randomTick` 不會推進 `AGE`，對應 `setTickRandomly(false)`。原版地獄疣仍走自己的 `AGE < 3` 判斷，斷言右半邊保持成立。掉落、靈魂沙、瞬間破壞與空碰撞繼續沿用 `NetherWartBlock`，與原版「只繼承地獄疣並關掉隨機刻」一致。

## 不確定之處

- 提供的反編譯類別只有建構子兩行呼叫，沒有覆寫 `updateTick` 或掉落。因此沒有把 `randomTick` 清成空方法：1.12.2 也是靠旗標不排程，若直接呼叫父類成長邏輯仍會成長。
- 測試只檢查預設（年齡 0）狀態。一律回傳 `false` 是方塊層級 `setTickRandomly(false)` 的行為，年齡 3 本來也不會刻。
- 「沒有對應物品」由註冊端 `registerBlock(spaceWart, null)` 決定，不在這個類別；該斷言不是這次失敗項。
