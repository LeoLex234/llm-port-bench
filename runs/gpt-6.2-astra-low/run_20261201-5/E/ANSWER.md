# Space Wart 隨機刻修正

`spaceWartNeverGrowsAndDropsNetherWart` 在 `FailingTest_excerpt.java` 第 18–19 行的斷言失敗，訊息為 `setTickRandomly(false) must stop growth`。測試要求年幼的 Space Wart 停用隨機刻，同時要求普通地獄疙瘩的預設狀態啟用隨機刻。

移植版繼承了 1.20.1 的 `NetherWartBlock.isRandomlyTicking`，它在 `AGE < 3` 時回傳 `true`。兩種方塊的預設年齡都是 0，因此普通地獄疙瘩符合預期，但 Space Wart 的 `!young.isRandomlyTicking()` 為假。

1.12.2 反編譯副本 `original_BlockSpaceWart.java` 第 8 行在建構子中呼叫 `this.func_149675_a(false);`，即 `setTickRandomly(false)`，對所有年齡停用隨機刻。`SpaceWartBlock.java` 現在覆寫 `isRandomlyTicking(BlockState)` 並固定回傳 `false`，因此 Space Wart 在任何年齡都不會因隨機刻而成長。普通地獄疙瘩仍由父類別依年齡判定。

已靜態核對既有失敗訊息、測試斷言與原版行號。依題意未修改測試、未編譯或重跑 GameTest，實際執行結果尚未驗證。
