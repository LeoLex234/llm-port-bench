# Space wart regression

- 失敗的是 `spaceWartNeverGrowsAndDropsNetherWart` 中 `!young.isRandomlyTicking() && Blocks.NETHER_WART.defaultBlockState().isRandomlyTicking()` 的斷言，錯誤訊息為 `setTickRandomly(false) must stop growth`。
- 原因是移植版繼承了 `NetherWartBlock.isRandomlyTicking`；幼苗的 AGE 小於 3，因此會回傳 true，令斷言左側為 false。
- 隨附的 `original_BlockSpaceWart.java` 第 8 行在建構子中呼叫 `this.func_149675_a(false);`，也就是 `setTickRandomly(false)`，證明原版停用隨機刻更新。
- `SpaceWartBlock` 現在覆寫 `isRandomlyTicking(BlockState)`，對所有生長階段回傳 false，因而不會由隨機刻更新驅動生長；其餘地獄疣行為仍由父類別提供。
- 依任務要求未執行 Gradle、編譯或測試，因此修正後的測試結果尚未實際驗證。
