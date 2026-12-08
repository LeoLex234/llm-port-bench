# GameTest Run Log Triage & Analysis

## 1. Failed Tests

### Test 1: `dev.galacticraftlegacy.galacticraft.gametest.OxygenBubbleGameTests#bubbleShrinksWhenPowerLost`
- **Full Test ID:** `dev.galacticraftlegacy.galacticraft.gametest.OxygenBubbleGameTests#bubbleShrinksWhenPowerLost`
- **Exception Type and Message:** `net.minecraft.gametest.framework.GameTestAssertException: bubble radius did not shrink after power loss (expected 2.0, got 4.0)`
- **Port Source File and Line Number:**
  - Test file: `OxygenBubbleGameTests.java:88` (`dev.galacticraftlegacy.galacticraft.gametest.OxygenBubbleGameTests.bubbleShrinksWhenPowerLost`)
  - Target implementation file: Oxygen Distributor Block Entity server tick (corresponding to 1.12.2 `TileEntityOxygenDistributor.java` lines 182–190).
- **What to check first:**
  - Check the oxygen distributor block entity's server tick logic (corresponding to original 1.12.2 `TileEntityOxygenDistributor.java` lines 183–187, specifically line 186 `this.bubbleSize -= 0.1F;`) to ensure that `bubbleSize` decreases by 0.1F per tick when energy/power is lost instead of freezing at 4.0 or failing to execute the decay branch.

---

### Test 2: `dev.galacticraftlegacy.galaxyspace.gametest.GSMachineGameTests#assemblerConsumesExactIngredients`
- **Full Test ID:** `dev.galacticraftlegacy.galaxyspace.gametest.GSMachineGameTests#assemblerConsumesExactIngredients`
- **Exception Type and Message:** `java.lang.NullPointerException: Cannot invoke "net.minecraft.world.item.ItemStack.getCount()" because "stack" is null`
- **Port Source File and Line Number:**
  - Most likely responsible: `AssemblyMachineBlockEntity.java:214` in method `consume` (`dev.galacticraftlegacy.galaxyspace.common.blockentity.AssemblyMachineBlockEntity.consume`)
  - Calling test file: `GSMachineGameTests.java:131` (`dev.galacticraftlegacy.galaxyspace.gametest.GSMachineGameTests.assemblerConsumesExactIngredients`)
- **What to check first:**
  - Check `AssemblyMachineBlockEntity.java:214` inside `consume()` to ensure that the item stack retrieved from the crafting matrix / inventory is verified for non-null and `!stack.isEmpty()` before invoking `stack.getCount()`, following original behavior in `TileEntityAssemblyMachine.java` lines 138–144 (specifically line 139: `!this.testCraftMatrix.func_70301_a(i).func_190926_b()`).

---

## 2. Overall Assessment: Did the Run Pass or Fail?

**The run overall FAILED.**

### Comparison with GameTest and Gradle Summaries:
- **Gradle Summary:** Line 450 reports `BUILD SUCCESSFUL in 2m 34s`.
- **GameTest Summary:** Line 380 reports `All 154 required tests passed :)` and line 379 reports `========= 154 GAME TESTS COMPLETE ======================`.
- **Failure Records:**
  - Lines 148–151: `Test failed: dev.galacticraftlegacy.galacticraft.gametest.OxygenBubbleGameTests#bubbleShrinksWhenPowerLost` (`GameTestAssertException`).
  - Lines 300–303: `Test failed: dev.galacticraftlegacy.galaxyspace.gametest.GSMachineGameTests#assemblerConsumesExactIngredients` (`NullPointerException`).

### Why They Disagree & What the Log Supports:
1. **Required vs. Non-Required Tests:**
   In the Minecraft / Forge GameTest framework, tests can be configured with `@GameTest(required = false)` (optional tests). When an optional test fails, `GameTestHelper` logs an `[Server thread/ERROR]` with the exception stack trace (`Test failed: ...`), but `GameTestServer` does not fail the run as long as all *required* tests pass. Because exactly 154 required tests passed, the summary printed `All 154 required tests passed :)` and exited with return code 0.
2. **Gradle Exit Code:**
   Gradle's `runGameTestServer` task determines success solely based on the exit code of the spawned server process. Because the server process exited with code 0, Gradle evaluated the task as successful (`BUILD SUCCESSFUL`).
3. **Log Stream Interleaving / Out-of-Order Output:**
   Notice that the failure log timestamps do not match their position in `gradle.log`:
   - `OxygenBubbleGameTests#bubbleShrinksWhenPowerLost` is timestamped `[19:52:41]` but appears at lines 148–151 amidst `[19:51:52]` Forge config logging.
   - `GSMachineGameTests#assemblerConsumesExactIngredients` is timestamped `[19:53:07]` but appears at lines 300–303 amidst `[19:52:13]` chunk generation logging.
   This is caused by standard error (`System.err` / Log4j ERROR stream) being asynchronously buffered and flushed separately from standard output (`System.out` / INFO stream). Chronologically, 19:52:41 occurred during early test execution (after line 310 `154 tests are now running!`), and 19:53:07 occurred during `defaultBatch:1` (lines 312–321), precisely matching the `_` markers in the test progress bar.
4. **Conclusion for the Run as a Whole:**
   While the build was technically "green" from a CI/exit code perspective, this is a false positive. Two genuine functional tests crashed and failed due to port regressions. Therefore, triage concludes that the run **failed**.

---

## 3. 原因與依據（原版檔名及行號）

### 1. `OxygenBubbleGameTests#bubbleShrinksWhenPowerLost`
- **依據原版檔案：** `original/TileEntityOxygenDistributor.java`
- **原版行號：** 182–190 行（特別是第 185–187 行）
  - 原版摘錄：
    ```java
    182 |       if (!this.field_145850_b.field_72995_K) {
    183 |          if (this.getEnergyStoredGC() > 0.0F && this.hasEnoughEnergyToRun && this.getOxygenStored() > this.oxygenPerTick) {
    184 |             this.bubbleSize += 0.01F;
    185 |          } else {
    186 |             this.bubbleSize -= 0.1F;
    187 |          }
    188 | 
    189 |          this.bubbleSize = Math.min(Math.max(this.bubbleSize, 0.0F), 10.0F);
    190 |       }
    ```
- **失敗原因：**
  原版在失去電力（`getEnergyStoredGC() <= 0` 或 `!hasEnoughEnergyToRun`）時，每個 server tick（`func_73660_a`）必須執行 `else` 分支（第 186 行：`this.bubbleSize -= 0.1F;`），使氧氣泡泡半徑平滑縮小。移植版本未正確執行縮小邏輯（例如在無電時提前 return，或者沒有維持 server tick 的衰減），導致測試斷言失敗（預期縮小至 2.0，實際仍維持在 4.0）。

### 2. `GSMachineGameTests#assemblerConsumesExactIngredients`
- **依據原版檔案：** `original/TileEntityAssemblyMachine.java`
- **原版行號：** 138–144 行（特別是第 139 行）
  - 原版摘錄：
    ```java
    138 |          for (int i = 0; i < this.testCraftMatrix.func_70302_i_(); i++) {
    139 |             if (!this.testCraftMatrix.func_70301_a(i).func_190926_b() && this.testCraftMatrix.func_70301_a(i).func_77973_b() == Items.field_151131_as) {
    140 |                this.testCraftMatrix.setInventorySlotContentsNoUpdate(i, new ItemStack(Items.field_151133_ar));
    141 |             } else {
    142 |                this.testCraftMatrix.func_70298_a(i, 1);
    143 |             }
    144 |          }
    ```
- **失敗原因：**
  在 `AssemblyMachineBlockEntity.consume(AssemblyMachineBlockEntity.java:214)` 中，直接對 `stack` 調用了 `stack.getCount()`，但未先檢查 `stack` 是否為 `null`。
  原版 1.12.2 代碼中，`func_70301_a`（`getStackInSlot`）透過 `func_190926_b()`（`ItemStack.isEmpty()`）進行有效性判斷。在 1.20.1 移植代碼中，若物品槽為空或者傳入了 `null` 物品堆疊，直接調用 `stack.getCount()` 即拋出 `NullPointerException`。

---

## 4. 修改內容（建議修復）

1. **氧氣泡泡縮小邏輯修復：**
   - 檢查並修改 Oxygen Distributor Block Entity 的 server tick（對應 `TileEntityOxygenDistributor.java` 第 168 行 `func_73660_a` 與第 183–187 行）。
   - 確保在機器斷電或無能量時，不會直接跳過 tick 運算，而是持續以每 tick 0.1F 的速率縮小 `bubbleSize`（`bubbleSize = Math.max(bubbleSize - 0.1F, 0.0F)`），直到泡泡完全消失。
2. **組裝機消耗材料空指標修復：**
   - 在 `dev.galacticraftlegacy.galaxyspace.common.blockentity.AssemblyMachineBlockEntity.java:214` 的 `consume()` 方法中加入空指標防護：
     ```java
     if (stack != null && !stack.isEmpty()) {
         int count = stack.getCount();
         // ... 消耗邏輯
     }
     ```
   - 確保處理配方合成矩陣物品時，對空槽位（`ItemStack.EMPTY` 或 `null`）有正確的略過防護，避免呼叫 `getCount()` 造成崩潰。

---

## 5. 不確定之處

1. **測試之 `required` 屬性設定：**
   日誌中 `All 154 required tests passed :)` 顯示測試伺服器並未將這兩個失敗的測試計入必要測試失敗。尚無法直接由日誌判斷這兩個測試是在 `@GameTest(required = false)` 的情況下被執行，或是批次執行中有重試機制。
2. **日誌交錯緩衝區刷新：**
   `OxygenBubbleGameTests` 與 `GSMachineGameTests` 的錯誤堆疊日誌之所以出現在檔案前段（第 148 行與第 300 行），是由於多執行緒/非同步 Log4j 與標準錯誤（stderr）在進程輸出中被 Gradle 延遲或無序寫入所致，但其時間戳記（19:52:41 與 19:53:07）明確證實它們是在測試執行階段拋出。
