# 太空疣隨機刻修正

## 失敗斷言與原因

`spaceWartNeverGrowsAndDropsNetherWart` 在 `regression-console.txt` 中回報 `setTickRandomly(false) must stop growth`。失敗的斷言是 `!young.isRandomlyTicking() && Blocks.NETHER_WART.defaultBlockState().isRandomlyTicking()`。移植版沿用 `NetherWartBlock.isRandomlyTicking(BlockState)`，而 Minecraft 1.20.1 的這個方法在 `AGE < 3` 時回傳 `true`。太空疣與原版地獄疣的預設狀態都是 `AGE = 0`，所以斷言左側為 `false`，右側為 `true`。

## 原版依據與修改

題附反編譯檔 `original_BlockSpaceWart.java` 第 8 行在建構子中呼叫 `this.func_149675_a(false);`，也就是 `setTickRandomly(false)`。這項設定對整個太空疣方塊生效，與年齡無關。

`SpaceWartBlock.java` 覆寫 `isRandomlyTicking(BlockState)`，所有年齡都回傳 `false`。這會讓世界略過太空疣的隨機刻，阻止這條生長路徑。原版地獄疣的預設狀態仍符合 `AGE < 3`，因此修正後斷言的兩側都應為 `true`。

## 檢查與待確認事項

已對照失敗摘要、測試斷言、反編譯原始碼與 `example/LegacyTorchBlock.java` 的方法簽章。此次只修改 `SpaceWartBlock.java` 並新增本說明。依要求未執行 Gradle、編譯或 GameTest，完整測試結果仍待確認。
