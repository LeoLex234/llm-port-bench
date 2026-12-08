# SpaceWart 隨機刻更新修正

## 失敗斷言與根因

`regression-console.txt:3` 指出失敗測試為 `spaceWartNeverGrowsAndDropsNetherWart`，訊息為 `setTickRandomly(false) must stop growth`。對應 `FailingTest_excerpt.java:18–19`：

```java
!young.isRandomlyTicking() && Blocks.NETHER_WART.defaultBlockState().isRandomlyTicking()
```

移植版 `SpaceWartBlock` 原先只有建構子，因此繼承 `NetherWartBlock.isRandomlyTicking(BlockState)`。依題目提供的 1.20.1 行為，此方法在 AGE < 3 時回傳 `true`；幼年狀態符合此條件，使 `!young.isRandomlyTicking()` 為 `false`。一般地獄疙瘩的預設狀態仍可隨機刻更新，故失敗原因在前半段。

## 原版依據

本題提供的反編譯檔 `original_BlockSpaceWart.java:8`：

```java
this.func_149675_a(false);
```

`func_149675_a` 即 `setTickRandomly`，此行明確要求停用隨機刻更新，沒有生長階段例外。第 9 行的 `func_149663_c(assetName)` 是翻譯鍵設定，題目說明已由方塊註冊處理，與本次失敗無關。

## 修改檔案與正確性

- `SpaceWartBlock.java`：匯入 `BlockState`，覆寫 `public boolean isRandomlyTicking(BlockState state)`，一律回傳 `false`，並註明原版依據。
- `ANSWER.md`：記錄失敗原因、原版行號、修正與驗證限制。

此覆寫直接取代父類別依 AGE 判定的行為，讓所有 SpaceWart 狀態都停用自然隨機刻更新，符合原版第 8 行。方法簽章亦與 `example/LegacyTorchBlock.java:105` 的既有覆寫一致。修改僅作用於 SpaceWart；一般地獄疙瘩仍沿用原本行為，因此上述斷言按題目提供的行為可成立。測試未修改。

## 檢查與未驗證事項

已人工對照提供的失敗摘要、測試、移植類別、原版反編譯檔與範例方法簽章，並檢閱修改內容。

依本任務限制，未執行 Gradle、編譯、GameTest 或其他測試，也未啟動遊戲。既有摘要記錄 12 項測試中 11 項通過、1 項失敗；修正後是否完整通過仍未實際驗證，亦未驗證執行環境中的編譯相容性。
