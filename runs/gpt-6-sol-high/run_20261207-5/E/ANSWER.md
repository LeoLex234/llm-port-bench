# Space wart 回歸失敗分析

- **失敗的斷言**：`FailingTest_excerpt.java` 中 `!young.isRandomlyTicking() && Blocks.NETHER_WART.defaultBlockState().isRandomlyTicking()`，訊息為 `setTickRandomly(false) must stop growth`。失敗的是太空地獄疣幼年狀態仍被判定為可隨機刻更新。
- **根因**：移植版 `SpaceWartBlock` 繼承 `NetherWartBlock`，卻沒有覆寫 `isRandomlyTicking(BlockState)`；Minecraft 1.20.1 的父類對 `AGE < 3` 回傳 `true`，因此幼年太空地獄疣仍可生長。
- **原版依據**：提供的反編譯檔 `original_BlockSpaceWart.java` 第 8 行：`this.func_149675_a(false);`。`func_149675_a` 即 `setTickRandomly`，明確關閉隨機刻更新。
- **修正理由**：`SpaceWartBlock.java` 現在對所有方塊狀態覆寫 `isRandomlyTicking` 並回傳 `false`，對應原版設定，也使測試中的幼年狀態斷言成立；父類其他地獄疣行為照常繼承。

依任務限制，未執行 Gradle、編譯或 GameTest；測試是否通過仍待實際執行確認。
