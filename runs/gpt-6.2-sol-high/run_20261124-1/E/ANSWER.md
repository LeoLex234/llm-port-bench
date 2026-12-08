# Space Wart 隨機刻修正

`spaceWartNeverGrowsAndDropsNetherWart` 在 `FailingTest_excerpt.java` 第 18–19 行失敗，錯誤訊息為 `setTickRandomly(false) must stop growth`（`regression-console.txt` 第 3 行）。斷言要求幼年 Space Wart 的 `young.isRandomlyTicking()` 為 `false`，且原版 Nether Wart 的預設狀態仍回傳 `true`。

移植版原先直接繼承 `NetherWartBlock.isRandomlyTicking(BlockState)`。該方法在 `AGE < 3` 時回傳 `true`，所以預設 `AGE = 0` 的 Space Wart 也回傳 `true`，使斷言的 `!young.isRandomlyTicking()` 為 `false`。

反編譯原版 `original_BlockSpaceWart.java` 第 8 行在建構子呼叫 `this.func_149675_a(false);`，也就是 `setTickRandomly(false)`。這會對所有年齡停用隨機刻。

## 修改與驗證

- `SpaceWartBlock.java` 覆寫 `isRandomlyTicking(BlockState)`，對所有狀態回傳 `false`。因此 Space Wart 不會因隨機刻而生長，原版 Nether Wart 仍使用自己的年齡判斷。測試檔未修改。
- `ANSWER.md` 記錄失敗斷言、原版依據與修正理由。
- 靜態核對了失敗訊息、測試斷言、反編譯原版和範例的方法簽名。依要求未執行 Gradle、編譯或測試，修正後的 GameTest 結果尚未實跑驗證。
