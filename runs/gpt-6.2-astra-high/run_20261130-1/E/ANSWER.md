# 太空疙瘩的隨機刻修正

`spaceWartNeverGrowsAndDropsNetherWart` 失敗於 `FailingTest_excerpt.java` 第 18–19 行，訊息為 `setTickRandomly(false) must stop growth`。斷言要求預設的太空疙瘩停用隨機刻，同時要求原版地獄疙瘩啟用隨機刻。

移植版繼承了 1.20.1 的 `NetherWartBlock.isRandomlyTicking`，其條件為 `AGE < 3`。幼株符合此條件，因此斷言左側的 `!young.isRandomlyTicking()` 為假。

1.12.2 反編譯檔 `original_BlockSpaceWart.java` 第 8 行在建構子中呼叫 `this.func_149675_a(false);`，即 `setTickRandomly(false)`，對所有生長階段停用隨機刻。`SpaceWartBlock.java` 現在覆寫 `isRandomlyTicking(BlockState state)` 並固定回傳 `false`，因此太空疙瘩在任何年齡都不會透過隨機刻生長。原版地獄疙瘩仍依自己的年齡判定。

已靜態核對失敗訊息、斷言、原版行號與覆寫方法簽名。依要求未執行 Gradle、編譯或 GameTest，修正後的測試結果尚未實測。
