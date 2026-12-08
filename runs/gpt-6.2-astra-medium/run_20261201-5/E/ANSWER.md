# Space Wart 隨機生長修正

`spaceWartNeverGrowsAndDropsNetherWart` 失敗的斷言是
`!young.isRandomlyTicking() && Blocks.NETHER_WART.defaultBlockState().isRandomlyTicking()`，
失敗訊息為 `setTickRandomly(false) must stop growth`。

移植版的 `SpaceWartBlock` 繼承了 1.20.1 的 `NetherWartBlock.isRandomlyTicking`。這個方法在 `AGE < 3` 時回傳 `true`。兩種疣的預設年齡都是 0，因此右側的原版地獄疣符合預期，左側的太空疣卻也會接受隨機刻，使取反後的左側條件為假。

1.12.2 反編譯檔 `original_BlockSpaceWart.java` 第 8 行在建構子中呼叫 `this.func_149675_a(false);`，即 `setTickRandomly(false)`。這項設定適用於所有年齡，因此在 `SpaceWartBlock.java` 覆寫 `isRandomlyTicking(BlockState state)`，一律回傳 `false`。如此太空疣在任何年齡都不會因隨機刻而生長，原版地獄疣則仍依年齡判定。

已靜態核對測試斷言、反編譯來源及覆寫簽章。依任務限制未編譯或執行 GameTest，修正後的實際執行結果仍待驗證。
