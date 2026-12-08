# 修正說明

## 失敗的斷言

失敗的是 `FailingTest_excerpt.java` 第 18–19 行：

```java
h.assertTrue(!young.isRandomlyTicking() && Blocks.NETHER_WART.defaultBlockState().isRandomlyTicking(),
    "setTickRandomly(false) must stop growth");
```

主控台也以 `setTickRandomly(false) must stop growth` 指出此斷言失敗。一般地獄疙瘩的幼年狀態會隨機 tick；Space Wart 的幼年狀態原本也繼承了同一結果，因此 `!young.isRandomlyTicking()` 為 false。

## 根本原因與原版依據

目前的 `SpaceWartBlock` 只繼承 `NetherWartBlock`，沒有移植原版關閉隨機 tick 的設定。Minecraft 1.20.1 的 `NetherWartBlock.isRandomlyTicking` 對 `AGE < 3` 回傳 true，所以 Space Wart 仍會被排入隨機 tick 並可能生長。

原版 `original_BlockSpaceWart.java` 第 8 行在建構子中明確執行：

```java
this.func_149675_a(false);
```

題目已說明 `func_149675_a` 就是 `setTickRandomly`，因此原版意圖是所有 Space Wart 狀態都不進行隨機 tick。第 9 行只是設定翻譯鍵，現代版本由方塊註冊處理，與本次失敗無關。

## 修改內容與正確性

在 `SpaceWartBlock.java` 覆寫 `isRandomlyTicking(BlockState state)` 並固定回傳 false。這是 1.20.1 對應原版 `setTickRandomly(false)` 的狀態查詢入口，也與 supplied example `LegacyTorchBlock.java` 第 105 行所示的覆寫方式一致。

修正後，Space Wart 的幼年狀態不再隨機 tick，第一個條件 `!young.isRandomlyTicking()` 成立；一般 `Blocks.NETHER_WART` 仍保留原生幼年狀態的隨機 tick 行為，所以斷言的第二個條件也成立。未修改測試或放寬斷言。

## 不確定之處

無。此修改直接對應原版第 8 行，而且題目明確指出 1.20.1 的 `BlockBehaviour.isRandomlyTicking(BlockState)` 可由子類覆寫。
