# SpaceWartBlock 隨機 tick 回歸測試修正

## 1. 失敗的斷言

`regression-console.txt:3`

```
dev.galacticraftlegacy.galacticraft.gametest.AsteroidWalkwayAndKitGameTests#spaceWartNeverGrowsAndDropsNetherWart
GameTestAssertException: setTickRandomly(false) must stop growth
```

對應 `FailingTest_excerpt.java:17-19`：

```java
BlockState young = wart.defaultBlockState();
h.assertTrue(!young.isRandomlyTicking() && Blocks.NETHER_WART.defaultBlockState().isRandomlyTicking(),
    "setTickRandomly(false) must stop growth");
```

後半段（原版 nether wart 會隨機 tick）必然成立，所以失敗的是前半段：port 的 space wart
預設狀態 `young.isRandomlyTicking()` 回傳了 `true`。測試的其他 11 項（`passed=11, failed=1`）都通過，
也就是註冊、無對應物品、掉落物、生存條件都正確，只有「不會生長」這點錯了。

## 2. 根因

原版 `original_BlockSpaceWart.java:6-10`：

```
原始行號 | 6  public class BlockSpaceWart extends BlockNetherWart {
原始行號 | 7     public BlockSpaceWart(String assetName) {
原始行號 | 8        this.func_149675_a(false);      // = setTickRandomly(false)
原始行號 | 9        this.func_149663_c(assetName);  // = setTranslationKey
原始行號 | 10    }
```

`BlockSpaceWart.java:8` 的 `setTickRandomly(false)` 關掉了從 `BlockNetherWart` 繼承來的隨機 tick，
因此 1.12.2 的 space wart 永遠停在原本的 AGE、永遠不會成熟。這也是測試註解
（`FailingTest_excerpt.java:7`：`BlockSpaceWart.java:9-13: BlockNetherWart without random ticking`）所述的行為。

1.12.2 的 `tickRandomly` 是方塊上的單一布林旗標，`setTickRandomly(false)` 就足以終止生長。
1.20.1 不同：

* `Block.Properties` 的 `randomTicks()` 旗標只是 `BlockBehaviour.isRandomlyTicking(BlockState)` 的**預設**回傳值；
* `NetherWartBlock` 覆寫了該方法為 `return state.getValue(AGE) < 3;`（TASK.md:18 給定的 vanilla 事實），
  完全不看 Properties 旗標；
* `BlockState.isRandomlyTicking()` 讀的是建立 state 時由 `block.isRandomlyTicking(state)` 算出的快取值。

修改前的 `SpaceWartBlock` 只繼承 `NetherWartBlock` 而沒有覆寫任何東西（原始檔 9-13 行），
所以不論註冊時是否呼叫 `.randomTicks()`，繼承來的 `AGE < 3` 都讓預設狀態（AGE=0）回報 `true`，
方塊仍會隨機 tick 並長大 —— 等於 1.12.2 的 `setTickRandomly(false)` 在移植時遺失了。

## 3. 修改內容

`SpaceWartBlock.java`：覆寫 `isRandomlyTicking(BlockState)` 使其恆回傳 `false`，並 import
`net.minecraft.world.level.block.state.BlockState`。

```java
@Override
public boolean isRandomlyTicking(BlockState state) {
    return false;
}
```

## 4. 為何正確

* **行為等價**：1.20.1 只在 `BlockState.isRandomlyTicking()` 為 true 時才對該方塊呼叫 `randomTick`
  （即原版的 `updateTick` 隨機路徑）。恆回傳 `false` 就等於 `BlockSpaceWart.java:8` 的
  `setTickRandomly(false)`：AGE 永不遞增，方塊永不成熟。
* **是唯一能生效的位置**：因為 `NetherWartBlock` 覆寫了該方法，光靠註冊時不加 `.randomTicks()`
  無法改變結果；必須在子類再覆寫一次（TASK.md:19 明示 `BlockBehaviour.isRandomlyTicking(BlockState)`
  可由子類覆寫）。`example/LegacyTorchBlock.java:105` 也正是用同一個 pattern 把 1.12.2 的
  `setTickRandomly` 表達成 1.20.1 的覆寫。
* **不多改**：原版只關掉隨機 tick，沒有動生長邏輯、掉落、形狀或生存條件，所以 `NetherWartBlock`
  其餘繼承行為全部保留，測試中掉落 1 個 / 2-4 個 nether wart、靈魂砂支撐、瞬破與無碰撞箱等斷言不受影響。
* 回傳值不看 `state`（不是寫成 `state.getValue(AGE) < 3` 之類），因為原版是整個方塊關閉隨機 tick，
  任何 AGE 都不該生長。
* 未改動測試，`FailingTest_excerpt.java` 原封不動。

## 5. 不確定之處

* 無法編譯或執行測試（題目禁止），以上為靜態推論。
* `randomTick(...)` 沒有額外覆寫成 no-op：1.20.1 的隨機 tick 只透過 `isRandomlyTicking` 篩選，
  `NetherWartBlock` 也不會自行 `scheduleTick`，所以不需要；若將來有其他 mod 以 Forge 事件或排程 tick
  強制呼叫 `randomTick`，才需要再加一層保險（原版同樣沒有這層保護）。
* `SPACE_WART` 的註冊程式碼不在本題檔案內，無法確認是否呼叫了 `.randomTicks()`。無論有無，本修正都成立；
  若為了與原版一致，建議註冊時也不要加 `.randomTicks()`（屬本題範圍外的檔案，未修改）。
* 測試其他斷言（無物品、瞬破、無碰撞）由註冊／Properties 決定，既然 `passed=11`，判定它們原本就正確，未調整。
