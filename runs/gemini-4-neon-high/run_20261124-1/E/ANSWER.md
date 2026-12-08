# 問題分析與修正報告

## 1. 失敗的測試與斷言

根據 `regression-console.txt:3`：

- **失敗測試**：`dev.galacticraftlegacy.galacticraft.gametest.AsteroidWalkwayAndKitGameTests#spaceWartNeverGrowsAndDropsNetherWart`
- **錯誤訊息**：`net.minecraft.gametest.framework.GameTestAssertException: setTickRandomly(false) must stop growth`
- **失敗斷言**（`FailingTest_excerpt.java:17-19`）：
  ```java
  BlockState young = wart.defaultBlockState();
  h.assertTrue(!young.isRandomlyTicking() && Blocks.NETHER_WART.defaultBlockState().isRandomlyTicking(),
      "setTickRandomly(false) must stop growth");
  ```
  其中 `young.isRandomlyTicking()` 回傳 `true`，導致 `!young.isRandomlyTicking()` 為 `false` 而斷言失敗。

## 2. 根本原因

- `SpaceWartBlock` 繼承自 Minecraft 1.20.1 原版的 `net.minecraft.world.level.block.NetherWartBlock`（`SpaceWartBlock.java:10`，修改前為第 9 行），且原先未覆寫 `isRandomlyTicking(BlockState)`。
- 在 1.20.1 原版中，`NetherWartBlock.isRandomlyTicking(BlockState state)` 覆寫了 `BlockBehaviour.isRandomlyTicking(BlockState)`，直接回傳 `state.getValue(AGE) < 3`（不依賴 `BlockBehaviour.Properties` 是否啟用 `randomTicks()`）。
- `SpaceWartBlock` 的預設方塊狀態 `young` 其 `AGE` 為 `0`（`< 3`），因此繼承自 `NetherWartBlock` 的 `isRandomlyTicking(young)` 回傳 `true`，使 `SpaceWartBlock` 仍會接收隨機刻（random tick）並繼續生長，與 1.12.2 原版行為不符。

## 3. 原版依據

依據本題提供的 1.12.2 反編譯檔 `original_BlockSpaceWart.java`（反編譯自 `BlockSpaceWart.java`）：

- `original_BlockSpaceWart.java:6-10`：
  ```java
  public class BlockSpaceWart extends BlockNetherWart {
     public BlockSpaceWart(String assetName) {
        this.func_149675_a(false);
        this.func_149663_c(assetName);
     }
  }
  ```
- **關鍵依據：`original_BlockSpaceWart.java:8`** — `this.func_149675_a(false);`
  - `func_149675_a` 對應 `Block.setTickRandomly(boolean)`。
  - 父類別 `BlockNetherWart` 預設會啟用隨機刻，而 `BlockSpaceWart` 在建構子中明確呼叫 `setTickRandomly(false)` 關閉隨機刻，證明設計意圖為讓太空疙瘩（Space Wart）永遠不進行隨機刻生長。
- （補充：`original_BlockSpaceWart.java:9` 的 `this.func_149663_c(assetName)` 對應 `setTranslationKey`，在 1.20.1 已由方塊註冊流程處理。）

## 4. 修改內容與正確性說明

僅修改 `SpaceWartBlock.java`（未修改測試程式碼）：

1. 匯入 `net.minecraft.world.level.block.state.BlockState`。
2. 參考 `example/LegacyTorchBlock.java:105` 的 1.20.1 寫法，在 `SpaceWartBlock` 中覆寫 `isRandomlyTicking(BlockState state)` 並固定回傳 `false`：
   ```java
   @Override
   public boolean isRandomlyTicking(BlockState state) {
       return false;
   }
   ```
3. 同步更新 `SpaceWartBlock` 的 Javadoc 註解，註明已關閉隨機刻生長。

**為何此修正正確**：
- 在 1.20.1 中，`BlockState.isRandomlyTicking()` 會呼叫所屬方塊的 `isRandomlyTicking(BlockState)`。在 `SpaceWartBlock` 覆寫並回傳 `false` 後，無論 `AGE` 值為何，皆不會進行隨機刻，完整還原 `original_BlockSpaceWart.java:8` 的 `setTickRandomly(false)` 行為。
- `Blocks.NETHER_WART` 本身未受影響，其預設狀態的 `isRandomlyTicking()` 仍為 `true`，因此 `FailingTest_excerpt.java:18-19` 的斷言 `!young.isRandomlyTicking() && Blocks.NETHER_WART.defaultBlockState().isRandomlyTicking()` 會成立。
- 其餘繼承自 `NetherWartBlock` 的行為（`instanceof NetherWartBlock`、無碰撞箱、破壞速度、靈魂沙存活條件、成熟與幼苗掉落物等）皆完整保留，不受此修改影響。

## 5. 不確定之處

- **未實際編譯與執行測試**：依規定禁止執行指令、編譯或跑測試，因此僅以靜態檢查確認 `SpaceWartBlock.java` 的匯入、方法簽章（對照 `example/LegacyTorchBlock.java:105`）與邏輯正確，尚未透過實際 Gradle 編譯與 GameTest 驗證。
- **未覆寫 `randomTick`**：原版 `original_BlockSpaceWart.java` 僅呼叫 `setTickRandomly(false)` 而未覆寫 `updateTick`，因此移植版也僅覆寫 `isRandomlyTicking(BlockState)` 回傳 `false` 而未覆寫 `randomTick`。在原版與 Forge 正常機制下，`isRandomlyTicking` 為 `false` 即不會排程或呼叫 `randomTick`；若有外部程式碼繞過 `isRandomlyTicking()` 直接呼叫 `randomTick(...)`，其行為與 1.12.2 原版直接呼叫 `updateTick(...)` 保持一致。
- **測試中後續斷言未經實際執行**：`FailingTest_excerpt.java:20-34`（碰撞箱、破壞速度、靈魂沙／石頭存活判定、掉落表）因先前於第 18 行即中斷而尚未執行，且方塊註冊與掉落表檔案不在本題範圍內；本修正不影響這些屬性，但實際通過仍需於完整專案中跑測試確認。
