# 修正說明

## 失敗斷言與根因

`regression-console.txt:3` 顯示失敗測試為 `spaceWartNeverGrowsAndDropsNetherWart`，訊息為 `setTickRandomly(false) must stop growth`。對應 `FailingTest_excerpt.java:18–19`：

```java
h.assertTrue(!young.isRandomlyTicking() && Blocks.NETHER_WART.defaultBlockState().isRandomlyTicking(),
    "setTickRandomly(false) must stop growth");
```

修正前的 `SpaceWartBlock` 只有呼叫父類建構子，沒有覆寫隨機刻判定。依題目提供的 1.20.1 行為，`NetherWartBlock.isRandomlyTicking(BlockState)` 回傳 `AGE < 3`，因此幼株的 `young.isRandomlyTicking()` 為 `true`，斷言左側的否定條件為 `false`。一般 Nether Wart 幼株接受隨機刻的右側條件符合預期。

## 原版依據

本題提供的反編譯檔 `original_BlockSpaceWart.java:8`：

```java
this.func_149675_a(false);
```

`func_149675_a` 即 `setTickRandomly`，證明原版 Space Wart 明確關閉隨機刻，且沒有依年齡區分。第 9 行的 `func_149663_c(assetName)` 是設定翻譯鍵，現由方塊註冊處理，與此次失敗無關。測試註解中的原版行號不是本次引用依據；以上引用的是本題實際提供的反編譯檔。

## 修改內容與正確性

- `SpaceWartBlock.java`：匯入 `BlockState`，覆寫 `public boolean isRandomlyTicking(BlockState state)`，無條件回傳 `false`。
- `ANSWER.md`：新增本說明。測試及對照檔均未修改。

覆寫方式與 `example/LegacyTorchBlock.java:105` 的方法簽章一致。直接覆寫可取代父類依年齡判定的邏輯，使所有 Space Wart 狀態都不接受正常排程的隨機刻，還原原版關閉隨機刻的行為。僅調整建構屬性不能取代父類的這個覆寫；僅將 `randomTick` 改成空方法也無法滿足此處對 `isRandomlyTicking()` 的斷言。

此修正僅作用於 Space Wart，不影響一般 Nether Wart 的隨機刻判定，也不改動繼承的支撐、碰撞或掉落行為。

## 檢查與未驗證事項

已靜態對照提供的失敗摘要、測試斷言、反編譯原版與覆寫範例，並檢視修改後的程式碼。既有摘要記錄 12 個測試完成、11 個通過、1 個失敗；這是修正前的結果。

依任務要求，未執行 Gradle、編譯、GameTest 或其他測試，亦未啟動遊戲。修正符合題目提供的 API 行為，預期可排除此斷言失敗；實際編譯與完整測試結果仍未驗證。本修正還原的是正常隨機刻排程的停用，不額外攔截外部程式直接呼叫繼承的 `randomTick`。
