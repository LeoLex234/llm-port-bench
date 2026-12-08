# 太空疣隨機刻回歸

## 失敗斷言與根因

`regression-console.txt` 第 3 行指出，`spaceWartNeverGrowsAndDropsNetherWart` 失敗於 `setTickRandomly(false) must stop growth`。斷言位於 `FailingTest_excerpt.java` 第 18–19 行。

```java
h.assertTrue(!young.isRandomlyTicking() && Blocks.NETHER_WART.defaultBlockState().isRandomlyTicking(),
    "setTickRandomly(false) must stop growth");
```

移植版繼承了 1.20.1 的 `NetherWartBlock.isRandomlyTicking(BlockState)`，該方法在 `AGE < 3` 時回傳 `true`。太空疣的預設狀態是幼株，因此 `!young.isRandomlyTicking()` 為 `false`，斷言在這個條件就失敗。

## 原版依據與修正

隨附的反編譯檔 `original_BlockSpaceWart.java` 第 8 行在建構式中呼叫 `this.func_149675_a(false);`，也就是 `setTickRandomly(false)`。這會停用所有年齡的太空疣隨機刻。

`SpaceWartBlock.java` 覆寫 `isRandomlyTicking(BlockState)`，對所有狀態回傳 `false`。遊戲因此不會透過隨機刻觸發太空疣的生長，幼株條件也會成立。這個覆寫只作用於太空疣，原版地獄疣的幼株仍會參與隨機刻。

## 檢查與未驗證項目

已靜態比對既有失敗訊息、測試斷言、反編譯建構式及範例的覆寫簽名。未執行 Gradle、編譯、遊戲或 GameTest，修正後的完整測試結果尚未驗證。
