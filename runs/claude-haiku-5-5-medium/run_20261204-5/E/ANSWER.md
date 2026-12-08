# 答案

## 失敗的斷言

`AsteroidWalkwayAndKitGameTests#spaceWartNeverGrowsAndDropsNetherWart`，`FailingTest_excerpt.java:18-19`：

```java
h.assertTrue(!young.isRandomlyTicking() && Blocks.NETHER_WART.defaultBlockState().isRandomlyTicking(),
    "setTickRandomly(false) must stop growth");
```

主控台訊息：`setTickRandomly(false) must stop growth`（`regression-console.txt:3`）。

## 根本原因

`SpaceWartBlock` 繼承 `NetherWartBlock`，但沒有覆寫 `isRandomlyTicking`。原版 `NetherWartBlock.isRandomlyTicking(state)` 回傳 `state.getValue(AGE) < 3`，因此幼苗（AGE=0）仍然是隨機刻，會照常生長。原版 1.12.2 的 `BlockSpaceWart` 建構子呼叫了 `setTickRandomly(false)`，移植時遺漏了這個行為，導致 `!young.isRandomlyTicking()` 為 false，斷言失敗。

其他行為（無物品、可在靈魂沙上生存、掉落數量）原本就與原版一致，不需要修改。

## 原版依據

`original_BlockSpaceWart.java:8`：

```java
this.func_149675_a(false);
```

`func_149675_a` 即 `setTickRandomly`（題目說明），參數 `false` 表示不隨機刻，因此幼苗不會生長。同一檔案第 9 行 `this.func_149663_c(assetName)` 對應 `setTranslationKey`，已由方塊註冊處理，不需修改。

## 修改內容

`SpaceWartBlock.java` 新增覆寫（並匯入 `net.minecraft.world.level.block.state.BlockState`）：

```java
// BlockSpaceWart.java:8 (this.func_149675_a(false) = setTickRandomly(false)): the wart never grows.
@Override public boolean isRandomlyTicking(BlockState state) { return false; }
```

寫法與 `example/LegacyTorchBlock.java:105` 的 `isRandomlyTicking` 覆寫相同。

## 為何此修改正確

- `BlockBehaviour` 的 `isRandomlyTicking(BlockState)` 可被子類覆寫（題目說明），覆寫後所有狀態皆回傳 `false`。
- 測試中 `!young.isRandomlyTicking()` 現在為 true；`Blocks.NETHER_WART` 的檢查不受影響，仍為 true（該斷言不是本方塊的覆寫）。
- 所有狀態都不隨機刻，與原版 `setTickRandomly(false)` 的語意一致。`NetherWartBlock.randomTick` 也就不會被呼叫，成熟與幼苗的掉落判定（測試第 26-33 行）沒有改變。
- 未修改測試檔。

## 不確定之處

- 未執行 Gradle 或遊戲測試（依題目限制），以上結論是靠閱讀程式碼推得。
- 測試第 29-33 行的掉落數量（成熟 2-4 個、幼苗 1 個）是由 `Block.getDrops` 透過 loot table 決定，本次不修改；若之後該斷言失敗，需另外檢查 loot table，而非本方塊類別。
- 本資料夾沒有 `NetherWartBlock`/`BlockNetherWart` 的原版原始碼，因此無法引用其行號；`isRandomlyTicking` 的行為只依題目提供的說明與 1.20.1 原版知識。
