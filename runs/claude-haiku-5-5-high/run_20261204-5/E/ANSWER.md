# 回歸測試失敗分析：SpaceWartBlock 仍會隨機 tick 生長

## 1. 失敗的斷言

測試 `AsteroidWalkwayAndKitGameTests#spaceWartNeverGrowsAndDropsNetherWart`（`FailingTest_excerpt.java`）失敗，訊息為：

```
setTickRandomly(false) must stop growth
```

對應的程式碼是 `FailingTest_excerpt.java` 第 18–19 行：

```java
BlockState young = wart.defaultBlockState();
h.assertTrue(!young.isRandomlyTicking() && Blocks.NETHER_WART.defaultBlockState().isRandomlyTicking(),
    "setTickRandomly(false) must stop growth");
```

即 `wart.defaultBlockState().isRandomlyTicking()` 回傳了 `true`，而測試要求為 `false`。

## 2. 根本原因

`SpaceWartBlock` 繼承 `NetherWartBlock`，但沒有覆寫隨機 tick 的判斷。依 TASK.md 所述，原版 1.20.1 的 `NetherWartBlock.isRandomlyTicking(BlockState state)` 回傳 `state.getValue(AGE) < 3`。預設狀態的 AGE 為 0，因此 `0 < 3` 為 `true`，方塊會被視為可隨機 tick，因而會生長。

原版 1.12.2 的意圖是關閉隨機 tick，對應 `original_BlockSpaceWart.java:8`：

```java
this.func_149675_a(false);   // setTickRandomly(false)
```

移植時沒有保留這個設定，`SpaceWartBlock` 只保留了 nether wart 的生長判斷。

## 3. 原版依據

- `original_BlockSpaceWart.java:8`：建構子呼叫 `func_149675_a(false)`（setTickRandomly(false)），表示此方塊不會隨機 tick，也就不會生長。
- `original_BlockSpaceWart.java:6`：類別繼承 `BlockNetherWart`，所以此處的 tick 開關才是唯一需要覆寫的行為。
- `FailingTest_excerpt.java:7` 的註解寫的是 `BlockSpaceWart.java:9-13`，但提供的原版檔案中該呼叫實際位於第 8 行，詳見第 5 節。

## 4. 修改內容

`SpaceWartBlock.java`：

- 新增 `import net.minecraft.world.level.block.state.BlockState;`。
- 新增覆寫：

```java
// original_BlockSpaceWart.java:8 this.func_149675_a(false) (setTickRandomly(false)): space wart never grows.
// NetherWartBlock.isRandomlyTicking would return age < 3, so override it to stay off at every age.
@Override
public boolean isRandomlyTicking(BlockState state) {
    return false;
}
```

覆寫的寫法與 `example/LegacyTorchBlock.java:105` 的 `isRandomlyTicking(BlockState state)` 覆寫一致。測試檔沒有被修改。

## 5. 為什麼這個修正正確

- `BlockState.isRandomlyTicking()` 由 `Block.isRandomlyTicking(BlockState)` 決定。覆寫該方法回傳 `false`，會讓 `young.isRandomlyTicking()` 為 `false`，使第 18 行的第一個條件成立。
- 第二個條件 `Blocks.NETHER_WART.defaultBlockState().isRandomlyTicking()` 不受影響，因為它是原版 nether wart，不是 `SpaceWartBlock`，所以仍為 `true`。
- 覆寫對所有 AGE 都回傳 `false`，符合原版 `func_149675_a(false)` 的語意；原版沒有依年齡切換的邏輯。
- 不改 `randomTick`、不改 `tick`：若只把 `randomTick` 清空，`isRandomlyTicking()` 仍為 `true`，測試仍會失敗，因此不採用。
- 掉落、硬度、碰撞、`canSurvive` 等行為沒有改動，仍沿用 `NetherWartBlock`。

## 6. 不確定之處

- **未編譯、未執行測試**：依任務限制，未執行 gradle 或任何測試。以上結論僅靠閱讀程式碼與 TASK.md 中的 1.20.1 事實推論。
- **行號不一致**：測試註解與原版參照寫的是 `BlockSpaceWart.java:9-13`，但提供的 `original_BlockSpaceWart.java` 中 `func_149675_a(false)` 位於第 8 行。本答案以提供的檔案行號為準。
- **後續斷言未驗證**：GameTest 在第一個失敗斷言就會中止，因此第 22–33 行的其他斷言（站立條件、掉落數量等）是否也會通過，無法確認。特別是掉落依賴 `galacticraftplanets:spacewart` 的 loot table，本次未提供該資料，也無法從這些檔案確認其內容。
- **原版 1.12.2 `BlockNetherWart` 未提供**：本答案對「生長」與「掉落」的描述，是依 TASK.md 中的 1.20.1 事實與測試內容推定，未直接對照 1.12.2 的 `BlockNetherWart` 原始碼。
