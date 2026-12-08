# spaceWartNeverGrowsAndDropsNetherWart 失敗分析與修正

## 1. 失敗的斷言

`regression-console.txt` 的例外訊息為 `GameTestAssertException: setTickRandomly(false) must stop growth`，
對應 `FailingTest_excerpt.java` 中的第三個斷言：

```java
BlockState young = wart.defaultBlockState();
h.assertTrue(!young.isRandomlyTicking() && Blocks.NETHER_WART.defaultBlockState().isRandomlyTicking(),
    "setTickRandomly(false) must stop growth");
```

`young` 是 `defaultBlockState()`，即 `AGE = 0`。失敗的是前半段 `!young.isRandomlyTicking()`
（後半段原版下界萵苣 age 0 時會隨機 tick，為 true，成立）。
同一測試中前面的「方塊有註冊」「無物品」，以及後面的破壞速度、碰撞、soul sand 支撐、
成熟掉落 2-4 個、幼年掉落 1 個，都與此斷言無關，也不受本次修正影響。

## 2. 根本原因（root cause）

1.20.1 的 `NetherWartBlock.isRandomlyTicking(BlockState)` 回傳 `state.getValue(AGE) < 3`，
且 `BlockState.isRandomlyTicking()` 會委派給 `block.isRandomlyTicking(this)`；`BlockBehaviour.isRandomlyTicking(BlockState)`
是可由子類覆寫的方法。

移植後的 `SpaceWartBlock` 只有 `extends NetherWartBlock` 並透傳 `Properties`，完全沒有實作原版建構子裡的
`setTickRandomly(false)`，因此 inherits 了原版下界萵苣「age < 3 就隨機 tick」的行為：
`young.isRandomlyTicking()` 回傳 true，`!true == false`，斷言失敗。

這是典型的 1.12 → 1.20 語意遷移遺漏：1.12.2 用 `Block#getTickRandomly` 欄位（由 `setTickRandomly` 設定），
1.20.1 已改為 `isRandomlyTicking(BlockState)` 這個可覆寫方法。只搬類別階層、沒搬這行旗標設定，
行為就 default 回原版。

## 3. 原版依據

`original_BlockSpaceWart.java`（1.12.2 反編譯，`micdoodle8.mods.galacticraft.planets.asteroids.blocks.BlockSpaceWart`）：

```
6 | public class BlockSpaceWart extends BlockNetherWart {
7 |    public BlockSpaceWart(String assetName) {
8 |       this.func_149675_a(false);      <-- setTickRandomly(false)
9 |       this.func_149663_c(assetName);  <-- setTranslationKey(assetName)
10|    }
```

- 第 8 行 `this.func_149675_a(false)`（`func_149675_a` = `setTickRandomly`）就是「space wart 不會隨機 tick、不會長大」的原版依據。
- 第 9 行 `this.func_149663_c(assetName)`（`func_149663_c` = `setTranslationKey`）只是名稱／翻譯鍵設定，
  在 1.20.1 由方塊註冊流程處理，與本 bug 無關，不需要也不應該在方塊類別裡實作。
- 第 6 行 `extends BlockNetherWart` 對應移植後的 `extends NetherWartBlock`，這部分原本就正確：
  soul sand 支撐、掉落規則、destroy speed、無碰撞皆沿用原版，不需改動。

（本題提供的檔案中沒有標有 `原始行號 |` 的摘錄，因此上面直接引用 `original_BlockSpaceWart.java` 本身的行號。）

## 4. 修改內容

`SpaceWartBlock.java`：新增 `isRandomlyTicking(BlockState)` 覆寫，固定回傳 `false`；補上 `BlockState` 的 import，
並在類別與方法註解引用原版行號。測試未修改，斷言未放寬。

```java
/** BlockSpaceWart.java:8 - setTickRandomly(false): the space wart is never randomly ticked, so it never ages. */
@Override public boolean isRandomlyTicking(BlockState state) { return false; }
```

## 5. 為什麼這個修正是對的

- 1.20.1 中 `setTickRandomly` 已不存在，`BlockBehaviour.isRandomlyTicking(BlockState)` 是它唯一的語意繼承者：
  世界只在 `BlockState.isRandomlyTicking()` 為 true 時才把該位置納入 random tick 候選，
  `NetherWartBlock.randomTick`（增加 AGE）才會被呼叫。回傳 `false` 等價於 1.12.2 的 `getTickRandomly == false`，
  所以 space wart 永遠不會老化，`young.isRandomlyTicking()` 變成 false，斷言前半段成立。
- 寫法與本題提供的完整範例一致：`example/LegacyTorchBlock.java` 就是用
  `@Override public boolean isRandomlyTicking(BlockState state) { ... }` 來表達 1.12.2 的 `setTickRandomly` 旗標
  （該範例註解引用 `BlockUnlitTorch.java:41` 的 `setTickRandomly(true)`）。
- 沒有改用 `Blocks.NETHER_WART`、也沒有另做一套 growth 邏輯：原版第 8 行只關掉了 random tick，
  其餘行為仍由 `NetherWartBlock` 提供，因此只補這一個覆寫是最小且忠實的移植；
  `AGE` 屬性、soul sand 支撐、掉落（成熟 2-4、幼年 1）全部保留原版行為。
- 斷言後半段 `Blocks.NETHER_WART.defaultBlockState().isRandomlyTicking()` 仍為 true，
  證明我們只關掉 space wart 的隨機 tick，而非把原版行為一併破壞。

## 6. 不確定之處

- 本環境不可編譯、不可跑測試，以上為靜態推論；未實際執行 GameTest 驗證 12 個測試全數通過。
- 若方塊註冊處另有對 `SpaceWartBlock` 做舊式 `setTickRandomly` 類似處理的 helper（本資料夾未提供該檔），
  需確認沒有重複或衝突；以目前提供的檔案來看沒有。
- 1.12.2 的 `setTickRandomly(false)` 在部分流程也會影響 `randomDisplayTick`；本修正未觸及 `randomDisplayTick`
  與模型層面。若後續有「space wart 不應有隨機粒子」的測試，需另行檢查該方塊的 `randomDisplayTick`／模型設定，
  但這不在本測試斷言範圍內。
