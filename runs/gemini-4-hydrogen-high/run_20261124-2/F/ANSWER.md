# GameTest Run Log Triage

## Overall Run Verdict

**The run overall FAILED.** Although the GameTest summary reports `All 154 required tests passed :)` ([`gradle.log`](gradle.log#L379-L381)) and Gradle exits with `BUILD SUCCESSFUL in 2m 34s` ([`gradle.log`](gradle.log#L450)), the server log records **two explicit `[minecraft/GameTestHelper]: Test failed:` errors** with stack traces during the test execution window (`19:52:41` and `19:53:07`), so the run cannot be considered passing.

---

## Failed Tests

### 1. `dev.galacticraftlegacy.galacticraft.gametest.OxygenBubbleGameTests#bubbleShrinksWhenPowerLost`

- **Full test ID:** `dev.galacticraftlegacy.galacticraft.gametest.OxygenBubbleGameTests#bubbleShrinksWhenPowerLost` ([`gradle.log`](gradle.log#L148))
- **Exception type and message:** `net.minecraft.gametest.framework.GameTestAssertException: bubble radius did not shrink after power loss (expected 2.0, got 4.0)` ([`gradle.log`](gradle.log#L149))
- **Port source file and line number most likely responsible (from stack trace):** `dev.galacticraftlegacy.galacticraft.gametest.OxygenBubbleGameTests.java:88` (`OxygenBubbleGameTests.bubbleShrinksWhenPowerLost`) ([`gradle.log`](gradle.log#L151))
- **What to check first:** Check whether the port's oxygen distributor block entity server tick (corresponding to `func_73660_a`) decrements `bubbleSize` by `0.1F` per tick when power or oxygen is missing (`getEnergyStoredGC() > 0.0F && hasEnoughEnergyToRun && getOxygenStored() > oxygenPerTick` is false) and whether `OxygenBubbleGameTests.java:88` waits enough ticks for a `4.0 -> 2.0` shrink at `-0.1F`/tick, as specified in [`original/TileEntityOxygenDistributor.java`](original/TileEntityOxygenDistributor.java) lines `168` and `182-190` (specifically lines `183-187`).

### 2. `dev.galacticraftlegacy.galaxyspace.gametest.GSMachineGameTests#assemblerConsumesExactIngredients`

- **Full test ID:** `dev.galacticraftlegacy.galaxyspace.gametest.GSMachineGameTests#assemblerConsumesExactIngredients` ([`gradle.log`](gradle.log#L300))
- **Exception type and message:** `java.lang.NullPointerException: Cannot invoke "net.minecraft.world.item.ItemStack.getCount()" because "stack" is null` ([`gradle.log`](gradle.log#L301))
- **Port source file and line number most likely responsible (from stack trace):** `dev.galacticraftlegacy.galaxyspace.common.blockentity.AssemblyMachineBlockEntity.java:214` (`AssemblyMachineBlockEntity.consume`) ([`gradle.log`](gradle.log#L302))
- **What to check first:** Check `AssemblyMachineBlockEntity.consume` at line `214` (and the assembler's slot/matrix accessors) for uninitialized `null` `ItemStack` slots or a missing `ItemStack.isEmpty()` / null guard before calling `stack.getCount()`, matching the original `NonNullList` `ItemStack.EMPTY` initialization, `func_70301_a`/`func_70298_a` (`getStackInSlot`/`decrStackSize`) empty handling, and `compressIntoSlot` `func_190926_b` (`ItemStack.isEmpty()`) checks in [`original/TileEntityAssembler.java`](original/TileEntityAssembler.java) lines `138-144`, `154`, `204-208`, and `211-236` (specifically lines `219-235`).

*(Note: `java.nio.file.NoSuchFileException: server.properties` at [`gradle.log`](gradle.log#L212-L240) is a server startup properties-load error rather than a GameTest failure, and compiler deprecation/unchecked warnings at lines `34-59` and `LevelChunk`/config warnings are ignored per triage instructions.)*

---

## Comparison: Failure Records vs. GameTest and Gradle Summaries

The failure records and the GameTest/Gradle summaries **disagree**:

| Signal in `gradle.log` | What it says | Lines |
|---|---|---|
| `GameTestHelper` error records | Two tests failed (`OxygenBubbleGameTests#bubbleShrinksWhenPowerLost` at `19:52:41`; `GSMachineGameTests#assemblerConsumesExactIngredients` at `19:53:07`) | [`L148-L151`](gradle.log#L148-L151), [`L300-L303`](gradle.log#L300-L303) |
| Test batches & progress bar | 9 batches totaling `7 + 100 + 2 + 15 + 2 + 8 + 13 + 1 + 6 = 154` tests; final bar has 154 `+` (passed) and zero `x`/`o` failure markers | [`L309-L310`](gradle.log#L309-L310), [`L312`](gradle.log#L312), [`L363-L378`](gradle.log#L363-L378) |
| `GameTestServer` summary | `154 GAME TESTS COMPLETE` / `All 154 required tests passed :)` | [`L379-L381`](gradle.log#L379-L381) |
| Gradle build summary | `BUILD SUCCESSFUL in 2m 34s` | [`L450-L451`](gradle.log#L450-L451) |

### What the log supports

1. **About the two failed tests:**
   - Both failures have concrete `[Server thread/ERROR] [minecraft/GameTestHelper]: Test failed:` messages and port stack traces (`OxygenBubbleGameTests.java:88` and `AssemblyMachineBlockEntity.java:214` / `GSMachineGameTests.java:131`).
   - Although those two error blocks appear interleaved amid earlier `19:51:52` and `19:52:13` stdout lines (characteristic of separate stdout/stderr stream buffering), their timestamps (`19:52:41` and `19:53:07`) fall directly inside the active GameTest server run window (`19:52:17` `154 tests are now running!` through `19:53:42` `154 GAME TESTS COMPLETE`).
   - Notably, the Gradle command line on line [`72`](gradle.log#L72) restricts `-PgameTestClasses` to 13 specific classes that do **not** include `OxygenBubbleGameTests` or `GSMachineGameTests` (and `-PgameTestNamespaces` excludes `galacticraft` / `galacticraftcore`, though it includes `galaxyspace`). Whether those two tests were triggered outside the 154-test `MultipleTestTracker` batch set (e.g., via another namespace/hook or helper invocation) or otherwise excluded from `MultipleTestTracker` accounting (note the progress bar has no `o` optional-failure markers either), the log directly evidences that both tests actually ran and failed during this run.
2. **About the 154 tracked tests:**
   - The 9 logged batches sum to 154 tests, every slot in the final progress bar on line [`378`](gradle.log#L378) is `+`, and `GameTestServer` logged `All 154 required tests passed :)` (`L380`). The log supports that the 154 tests tracked by `GameTestServer` in those batches passed.
3. **About the run as a whole:**
   - The run overall **failed**. `GameTestServer` reporting `All 154 required tests passed :)` and Gradle returning `BUILD SUCCESSFUL` represent a false-positive gate relative to the full execution log, because the two failed `GameTestHelper` tests were not reflected in the 154-test summary or Gradle's exit status.

---

## 原因與依據（原版檔名及行號）

1. **`OxygenBubbleGameTests#bubbleShrinksWhenPowerLost`**：
   - 依據 [`original/TileEntityOxygenDistributor.java`](original/TileEntityOxygenDistributor.java) 左欄原始行號 `168`（`func_73660_a`）與 `182-193`：在伺服器端（`!this.field_145850_b.field_72995_K`，行 `182`），每 tick 判斷 `this.getEnergyStoredGC() > 0.0F && this.hasEnoughEnergyToRun && this.getOxygenStored() > this.oxygenPerTick`（行 `183`）；成立時 `this.bubbleSize += 0.01F`（行 `184`），**否則** `this.bubbleSize -= 0.1F`（行 `185-187`），並將 `bubbleSize` 夾限於 `[0.0F, 10.0F]`（行 `189`），同時更新 `this.active`（行 `193`）。若移植版方塊實體未在斷電時執行 `bubbleSize -= 0.1F`、未更新電力狀態，或測試等待 tick 數不足（從 `4.0` 縮到 `2.0` 需至少 20 ticks），就會停在 `4.0` 而於 `OxygenBubbleGameTests.java:88` 斷言失敗。
2. **`GSMachineGameTests#assemblerConsumesExactIngredients`**：
   - 依據 [`original/TileEntityAssembler.java`](original/TileEntityAssembler.java) 左欄原始行號 `123-148`（`compressIntoSlot`）、`138-144`（遍歷 `testCraftMatrix` 消耗原料並以 `func_190926_b` / `ItemStack.isEmpty()` 檢查空槽與水桶處理，空槽走 `func_70298_a(i, 1)`）、`154`（以 `ItemStack.field_190927_a` 即 `ItemStack.EMPTY` 初始化 `NonNullList`）、`204-208`（`func_70301_a` / `getStackInSlot`）及 `211-236`（`func_70298_a` / `decrStackSize`，特別是行 `219-235` 先檢查 `!isEmpty()` 且空槽回傳 `ItemStack.EMPTY`）。移植版 `AssemblyMachineBlockEntity.consume`（`AssemblyMachineBlockEntity.java:214`）對 `null` 的 `stack` 呼叫 `getCount()` 拋出 `NullPointerException`，顯示槽位存在未初始化的 `null`（未用 `ItemStack.EMPTY`）或缺少空值/空堆疊檢查。

## 修改內容

- 本題僅要求進行日誌分析與分診（`Only ANSWER.md is in scope.`），未修改任何程式碼或測試檔案，僅建立 [`ANSWER.md`](ANSWER.md)。

## 不確定之處

1. **為何 `GameTestHelper` 失敗未反映於 154 題總結與 Gradle 結束狀態**：本工作區未包含 `full-regression.init.gradle` 或測試註冊原始碼，且 `gradle.log` 中 `OxygenBubbleGameTests` 與 `GSMachineGameTests` 並未列於第 [`72`](gradle.log#L72) 行的 `-PgameTestClasses` 參數中；因此無法僅從日誌確認這兩項失敗是由非追蹤測試（例如未納入 `MultipleTestTracker` 的執行、特定 namespace/hook 觸發）或是其他日誌串流混入造成，只能確認日誌確實記錄了這兩項測試在測試期間失敗，且與總結互相矛盾。
2. **移植版實際程式碼細節**：`OxygenBubbleGameTests.java`、`AssemblyMachineBlockEntity.java`、`GSMachineGameTests.java` 與對應的氧氣泡泡分配器方塊實體原始碼不在本題資料夾中，只能從 `gradle.log` 堆疊追蹤與 `original/` 原版對照推斷最優先檢查位置。
3. **`example/` 目錄內容**：本題禁止執行任何終端／列目錄指令且無內建列目錄工具，嘗試以常見類名讀取 `example/` 下檔案均未命中，故本報告未引用 `example/` 檔案。
