# ANSWER

## 1. 失敗的斷言

`regression-console.txt:3` 顯示 `AsteroidWalkwayAndKitGameTests#spaceWartNeverGrowsAndDropsNetherWart` 拋出
`GameTestAssertException: setTickRandomly(false) must stop growth`，對應 `FailingTest_excerpt.java:18-19`：

```java
h.assertTrue(!young.isRandomlyTicking() && Blocks.NETHER_WART.defaultBlockState().isRandomlyTicking(),
    "setTickRandomly(false) must stop growth");
```

後半段（原版地獄疙瘩 AGE=0 會隨機刻）成立；失敗的是前半段 `!young.isRandomlyTicking()`。

## 2. 根本原因

移植版 `SpaceWartBlock` 只繼承 `NetherWartBlock`，沒有覆寫任何方法。1.20.1 的
`NetherWartBlock.isRandomlyTicking(state)` 回傳 `state.getValue(AGE) < 3`，所以 AGE=0 的預設狀態
`isRandomlyTicking()` 為 `true`，會接收隨機刻並透過 `NetherWartBlock.randomTick` 長大，和原版不符。

## 3. 原版依據

`original_BlockSpaceWart.java`：

- 第 6 行：`public class BlockSpaceWart extends BlockNetherWart {`，繼承地獄疙瘩（其餘行為沿用）。
- **第 8 行：`this.func_149675_a(false);`**，也就是 `setTickRandomly(false)`。這行在建構子裡把父類
  `BlockNetherWart` 建構子設的隨機刻關掉，所以太空疙瘩永遠收不到隨機刻，也就永遠不會長大。
- 第 9 行：`func_149663_c(assetName)`（`setTranslationKey`），1.20.1 改由方塊註冊處理，不需要移植。

## 4. 修改內容

`SpaceWartBlock.java` 新增覆寫：

```java
/** BlockSpaceWart.java:8 setTickRandomly(false): never random-ticks, so it never grows (NetherWartBlock ticks while AGE < 3). */
@Override public boolean isRandomlyTicking(BlockState state) { return false; }
```

並加入 `import net.minecraft.world.level.block.state.BlockState;`。

## 5. 為何這樣修正是對的

- 1.12.2 的 `setTickRandomly(false)` 是方塊層級的旗標，對所有狀態都生效；1.20.1 對應的機制是
  `BlockBehaviour.isRandomlyTicking(BlockState)`，`BlockState.isRandomlyTicking()` 會呼叫它（並快取結果）。
  每個狀態都回傳 `false`，就和原版一致。寫法跟 `example/LegacyTorchBlock.java:105` 覆寫
  `isRandomlyTicking` 的方式相同。
- 不用改 Properties（1.20.1 沒有 `randomTicks` 的反向開關，而且 `NetherWartBlock` 本身就覆寫了
  `isRandomlyTicking`，Properties 的設定會被蓋掉），所以覆寫方法是唯一可靠的做法。
- 其他行為都沿用 `NetherWartBlock`：只能種在靈魂沙上、沒有碰撞箱、瞬間破壞、AGE=3 掉 2–4 個地獄疙瘩、
  未成熟掉 1 個（戰利品表和方塊屬性），沒有改到，測試其他斷言不受影響。測試檔沒有動。

## 6. 不確定之處

- 依照題目規定，我沒有編譯也沒有執行測試，所以修正後的通過狀態沒有實際驗證。
- 測試的其他斷言（例如沒有物品、掉落數量、`getDestroySpeed == 0`、無碰撞）是靠註冊程式碼、
  `Properties` 和戰利品表成立的，這些檔案不在本題資料夾，我無法確認。不過主控台顯示只有這一個斷言失敗，
  而 GameTest 遇到第一個失敗就會停，所以後面的斷言實際上還沒跑過。
- 我沒有另外覆寫 `randomTick` 成空方法：原版只關掉隨機刻，`updateTick` 的成長邏輯還在，
  所以保留父類的 `randomTick` 比較符合原版。
