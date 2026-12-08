# 回答：SpaceWartBlock 回歸測試修復

## 1. 失敗的斷言（Failing Assertion）
* **測試方法**：`dev.galacticraftlegacy.galacticraft.gametest.AsteroidWalkwayAndKitGameTests#spaceWartNeverGrowsAndDropsNetherWart`
* **失敗位置**：`FailingTest_excerpt.java` 第 18-19 行：
  ```java
  h.assertTrue(!young.isRandomlyTicking() && Blocks.NETHER_WART.defaultBlockState().isRandomlyTicking(),
      "setTickRandomly(false) must stop growth");
  ```
* **錯誤訊息**：`net.minecraft.gametest.framework.GameTestAssertException: setTickRandomly(false) must stop growth`
* **失敗原因**：`young.isRandomlyTicking()` 回傳了 `true`，導致 `!young.isRandomlyTicking()` 為 `false`，斷言失敗。

---

## 2. 根本原因（Root Cause）
在 Minecraft 1.20.1 中：
* `SpaceWartBlock` 繼承自 `NetherWartBlock`。
* `NetherWartBlock` 覆寫了 `BlockBehaviour.isRandomlyTicking(BlockState state)`，其實作會檢查 `state.getValue(AGE) < 3`。當方塊剛放置（`AGE == 0`，即 `young`）時，條件成立並回傳 `true`。
* 移植的 `SpaceWartBlock` 原先並未覆寫 `isRandomlyTicking` 方法，直接繼承了地獄疙瘩會隨機刻成長的行為，因此 `young.isRandomlyTicking()` 為 `true`。

---

## 3. 原版依據（原版檔名及行號）
* **原版檔案**：`original_BlockSpaceWart.java`
* **依據行號**：第 8 行
  ```java
  8:       this.func_149675_a(false);
  ```
* **原版行為解析**：
  * MCP 混淆名稱 `func_149675_a` 對應 1.12.2 的 `setTickRandomly(boolean)`。
  * 原版 `BlockSpaceWart` 在建構子中呼叫 `this.func_149675_a(false);`，明確關閉該方塊的隨機刻（Random Ticking），使其永遠不會隨機刻成長。
  * （註：第 9 行 `func_149663_c` 為 `setTranslationKey`，在 1.20.1 中已由註冊系統處理）。

---

## 4. 修改內容與修復理由（Fix & Correctness）
* **修改檔案**：`SpaceWartBlock.java`
* **修改內容**：
  在 `SpaceWartBlock` 中覆寫 `isRandomlyTicking(BlockState state)` 並直接回傳 `false`：
  ```java
  package dev.galacticraftlegacy.galacticraft.common.block;

  import net.minecraft.world.level.block.NetherWartBlock;
  import net.minecraft.world.level.block.state.BlockState;

  /**
   * Port of planets/asteroids/blocks/BlockSpaceWart.java: behaves like nether wart (planted on soul sand, harvested like
   * nether wart). It has no item.
   */
  public final class SpaceWartBlock extends NetherWartBlock {
      public SpaceWartBlock(Properties properties) {
          super(properties);
      }

      @Override
      public boolean isRandomlyTicking(BlockState state) {
          return false;
      }
  }
  ```
* **為何正確**：
  * 在 1.20.1 中，區塊隨機刻邏輯透過 `BlockState#isRandomlyTicking()` 呼叫 `BlockBehaviour#isRandomlyTicking(BlockState)` 來判斷方塊是否接收隨機刻（如 `example/LegacyTorchBlock.java` 第 105 行所示範）。
  * 覆寫此方法回傳 `false` 能忠實還原 1.12.2 `setTickRandomly(false)` 的行為，使太空疙瘩永遠不觸發隨機刻成長。
  * 此修復滿足測試中 `!young.isRandomlyTicking()` 為 `true` 的斷言條件，且不更動任何測試程式碼。

---

## 5. 不確定之處（Uncertainties）
* **無重大不確定之處**：
  1.12.2 的 `original_BlockSpaceWart.java` 僅有建構子呼叫 `func_149675_a(false)`（關閉隨機刻）與 `func_149663_c(assetName)`（方塊鍵名）。覆寫 `isRandomlyTicking` 回傳 `false` 即完整重現原版太空疙瘩的唯一特殊行為（不成長的地獄疙瘩變體）。
