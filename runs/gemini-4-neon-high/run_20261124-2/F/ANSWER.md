# GameTest Run Log Triage (`gradle.log`)

## 1. Failed Tests

Only **2** tests have explicit failure records in `gradle.log` (all compiler/Gradle/config/chunk/server-overload warnings, passing tests, and the standard startup `NoSuchFileException: server.properties` at lines 212–240 are excluded).

### Failure 1
- **Full test ID**: `dev.galacticraftlegacy.galacticraft.gametest.OxygenBubbleGameTests#bubbleShrinksWhenPowerLost`
- **Log location**: `gradle.log` lines 148–151 (`[19:52:41] [Server thread/ERROR] [minecraft/GameTestHelper]`)
- **Exception type and message**: `net.minecraft.gametest.framework.GameTestAssertException: bubble radius did not shrink after power loss (expected 2.0, got 4.0)`
- **Port source file and line number most likely responsible (from the stack trace)**: `OxygenBubbleGameTests.java:88` (`dev.galacticraftlegacy.galacticraft.gametest.OxygenBubbleGameTests.bubbleShrinksWhenPowerLost`, called right below Minecraft's `GameTestHelper.assertTrue(GameTestHelper.java:612)`). Note that the assertion failure stack trace does not include the production block entity frame; the underlying production logic to inspect is the ported Oxygen Distributor block entity's server tick method.
- **What to check first**: Check the ported Oxygen Distributor block entity's server tick (`ITickable.update` / `func_73660_a`) and the test's power-removal setup at `OxygenBubbleGameTests.java:88` to verify that losing power makes the power check fail (`getEnergyStoredGC() > 0.0F && hasEnoughEnergyToRun`) and executes the `-0.1F` per-tick `bubbleSize` shrink branch clamped to `[0.0F, 10.0F]`, per `original/TileEntityOxygenDistributor.java` lines 168 and 182–190 (and `active` recalculation at line 193).

### Failure 2
- **Full test ID**: `dev.galacticraftlegacy.galaxyspace.gametest.GSMachineGameTests#assemblerConsumesExactIngredients`
- **Log location**: `gradle.log` lines 300–303 (`[19:53:07] [Server thread/ERROR] [minecraft/GameTestHelper]`)
- **Exception type and message**: `java.lang.NullPointerException: Cannot invoke "net.minecraft.world.item.ItemStack.getCount()" because "stack" is null`
- **Port source file and line number most likely responsible (from the stack trace)**: `AssemblyMachineBlockEntity.java:214` (`dev.galacticraftlegacy.galaxyspace.common.blockentity.AssemblyMachineBlockEntity.consume`, invoked from `GSMachineGameTests.java:131`)
- **What to check first**: Check `AssemblyMachineBlockEntity.java:214` (and the crafting-matrix/inventory slot storage feeding `stack`) to ensure empty crafting slots are initialized and returned as `ItemStack.EMPTY` rather than `null` and checked with `ItemStack.isEmpty()` before calling `getCount()` or decrementing by 1, per `original/TileEntityAssembler.java` lines 138–144, 154, and 211–236.

---

## 2. Overall Run Verdict & Summary Discrepancy Analysis

### Overall Verdict: **FAILED** (cannot be accepted as a passing run)
Although the GameTestServer summary reports `All 154 required tests passed :)` (line 380) and Gradle exits with `BUILD SUCCESSFUL in 2m 34s` (line 450), **the run as a whole cannot be considered passing** because `gradle.log` contains two explicit `[Server thread/ERROR] [minecraft/GameTestHelper]: Test failed:` records with concrete exception messages and Java stack traces, and those failure records directly contradict the summaries.

### Comparison: Failure Records vs. GameTest Summary vs. Gradle Summary

| Source in `gradle.log` | What it reports | Line numbers |
| :--- | :--- | :--- |
| Failure record #1 | `OxygenBubbleGameTests#bubbleShrinksWhenPowerLost` FAILED (`GameTestAssertException`) | Lines 148–151 |
| Failure record #2 | `GSMachineGameTests#assemblerConsumesExactIngredients` FAILED (`NullPointerException`) | Lines 300–303 |
| GameTest batch runner & progress bar | 9 batches totaling `7 + 100 + 2 + 15 + 2 + 8 + 13 + 1 + 6 = 154` tests (`154 tests are now running!`); final progress bar has 154 `+` (passed) and zero `X`/`x` failure markers | Lines 309–312, 320–378 |
| GameTestServer summary | `========= 154 GAME TESTS COMPLETE ======================` / `All 154 required tests passed :)` | Lines 379–381 |
| Gradle summary | `BUILD SUCCESSFUL in 2m 34s` (`27 actionable tasks: 11 executed, 16 up-to-date`) | Lines 450–451 |

### Why They Disagree & What the Log Supports

1. **Out-of-order timestamps before the GameTest server even starts**:
   - Failure #1 is timestamped `[19:52:41]` on `Server thread`, yet appears at lines 148–151 inside `[19:51:52]` `[main/WARN]` config-loading output (`asmodeuscore-common.toml`), **49 seconds ahead** of its neighbors and before `server.properties` loading (`19:51:54`, line 212), spawn preparation (`19:51:59`–`19:52:13`), and `Started game test server` (`19:52:13`, line 304).
   - Failure #2 is timestamped `[19:53:07]` on `Server thread`, yet appears at lines 300–303 immediately after `Time elapsed: 14122 ms` (`19:52:13`, line 299) and still before `Started game test server` (`19:52:13`, line 304) and `154 tests are now running!` (`19:52:17`, line 310).
   - Notice that `[19:52:41]` falls in the real execution window between `astro_miner_schematic:1` (`19:52:16`) and `defaultBatch:1` (`19:52:43`), and `[19:53:07]` falls during `defaultBatch:1` progress reporting (`19:53:07`, lines 320–321), but their placement in the log file is chronologically impossible for normal single-stream log output.
2. **Neither failing class was requested on the Gradle command line**:
   - Line 72 passes `-PgameTestClasses=` listing exactly 13 classes (`AstroMinerSchematicGameTests`, `CargoRocketGameTests`, `MoonBuggyGameTests`, `NasaWorkbenchParityGameTests`, `Phase20StationGameTests`, `GSGearGameTests`, `M2MoonProgressionGameTests`, `M3dAdvancedRocketCraftGameTests`, `M3dTierThreeAssemblyGameTests`, `NasaPartsGameTests`, `NasaReviewGameTests`, `Phase20RocketTravelGameTests`, `Phase20SurvivalGameTests`).
   - **Neither** `OxygenBubbleGameTests` **nor** `GSMachineGameTests` is in `-PgameTestClasses`.
   - Likewise, `-PgameTestNamespaces` (lines 72 and 247) enables `[galaxyspace_flight, galacticraftstations, galacticraftlanders, galaxyspace_nasa_review, galaxyspace, galaxyspace_survival]` — it does not include `galacticraftcore` (though `galaxyspace` is enabled).
3. **Complete 154-test accounting in `GameTestServer`**:
   - The 9 executed batches (`astro_miner_schematic:1` [7], `defaultBatch:1` [100], `defaultBatch:2` [2], `phase20_rocket_travel:1` [15], `phase20_rocket_travel_mars:1` [2], `cargo_rocket:1` [8], `phase20_stations:1` [13], `phase20_rocket_travel_moon:1` [1], `nasa_workbench_parity:1` [6]) sum to exactly **154** tests.
   - Every single slot in the final 154-character progress bar at line 378 is `+` (pass); there are no `X` (required failure) or `x` (optional failure) indicators, which is why `GameTestServer` reported `All 154 required tests passed :)` and exited cleanly so Gradle reported `BUILD SUCCESSFUL`.
4. **What the log actually supports**:
   - **For the 154 scheduled tests**: All 154 tests tracked by `GameTestServer` across the 9 batches completed and passed.
   - **For `OxygenBubbleGameTests#bubbleShrinksWhenPowerLost` and `GSMachineGameTests#assemblerConsumesExactIngredients`**: Both have explicit failure diagnostics in the log with specific assertion/NPE details that are **not** accounted for by `GameTestServer`'s 154-test tracker or Gradle's exit code (pointing to either untracked/non-required failure reporting, a broken reporter/harness not failing the build, or interleaved/spliced failure entries from outside the 154-test tracker).
   - **For the run as a whole**: Because explicit test failures appear in the run log and disagree with the green summary, the run must be treated as **FAILED / invalid as a clean pass** until both failures and the reporting discrepancy are investigated.

---

## 3. 原因與依據（原版檔名及行號）

1. **`OxygenBubbleGameTests#bubbleShrinksWhenPowerLost`** — 依據 `original/TileEntityOxygenDistributor.java`（引用摘錄左欄原始行號）：
   - **原始行號 168** (`public void func_73660_a()`): 方塊實體伺服器每 tick 更新（對應移植版 block entity server tick）。
   - **原始行號 182–190**:
     - 行 **183–184**：僅在 `this.getEnergyStoredGC() > 0.0F && this.hasEnoughEnergyToRun && this.getOxygenStored() > this.oxygenPerTick` 皆成立時，`this.bubbleSize += 0.01F`。
     - 行 **185–187**：否則（包含斷電使 `getEnergyStoredGC() <= 0.0F` 或 `hasEnoughEnergyToRun == false` 時），必須執行 `this.bubbleSize -= 0.1F`。
     - 行 **189**：每 tick 以 `Math.min(Math.max(this.bubbleSize, 0.0F), 10.0F)` 夾限。
   - **原始行號 193**：`this.active = this.bubbleSize >= 1.0F && this.hasEnoughEnergyToRun && this.getOxygenStored() > this.oxygenPerTick;`。
   - **對應診斷**：測試預期斷電後氣泡半徑由 `4.0` 縮小至 `2.0`（以每 tick `-0.1F` 計算剛好為 20 ticks），實際仍維持 `4.0`，顯示斷電後未進入縮小分支，或能量狀態未正確失效／伺服器 tick 未更新 `bubbleSize`。

2. **`GSMachineGameTests#assemblerConsumesExactIngredients`** — 依據 `original/TileEntityAssembler.java`（引用摘錄左欄原始行號）：
   - **原始行號 138–144**（`compressIntoSlot` 內消耗材料迴圈）：遍歷 `testCraftMatrix` 各格，以 `!this.testCraftMatrix.func_70301_a(i).func_190926_b()`（`!getStackInSlot(i).isEmpty()`）檢查非空並處理水桶回傳空桶（行 139–140），其餘格位呼叫 `this.testCraftMatrix.func_70298_a(i, 1)`（`decrStackSize(i, 1)`，行 142）。
   - **原始行號 154**：背包以 `NonNullList.func_191197_a(..., ItemStack.field_190927_a)` 初始化為 `ItemStack.EMPTY`，避免空格位為 `null`。
   - **原始行號 204–208**（`func_70301_a` / `getStackInSlot`）與 **原始行號 211–236**（`func_70298_a` / `decrStackSize`）、**原始行號 239–250**（`func_70304_b` / `removeStackFromSlot`）：空格位與耗盡格位皆以 `ItemStack.field_190927_a`（`ItemStack.EMPTY`）表示並以 `func_190926_b()`（`isEmpty()`）判斷，而不是 `null`（僅行 186 寫入 NBT 時對 `testCraftMatrix.func_70301_a` 保留了舊式 `!= null` 防護；行 139 與行 364–366 皆假設 `getStackInSlot` 回傳非 null 的 `ItemStack`）。
   - **對應診斷**：`AssemblyMachineBlockEntity.java:214` 拋出 `NullPointerException` 因為 `stack` 為 `null` 卻呼叫 `stack.getCount()`，顯示移植版在空格位儲存／取得時出現 `null`（未使用 `ItemStack.EMPTY`），或在 `consume()` 中未對 `null`/空堆疊做 `isEmpty()` 防護。

---

## 4. 修改內容

- 依題目要求（`Only ANSWER.md is in scope`），本次僅新增本檔案 `ANSWER.md`，未修改任何原始碼、測試檔或 log 檔。

---

## 5. 不確定之處

1. **Failure 1 的實際根因位置**：`OxygenBubbleGameTests#bubbleShrinksWhenPowerLost` 的 stack trace 僅包含 `GameTestHelper.java:612` 與測試端斷言 `OxygenBubbleGameTests.java:88`，未包含移植版 Oxygen Distributor 方塊實體的類別名稱與行號；在不讀取該移植版原始碼的情況下，無法僅憑 log 區分問題在於方塊實體的 tick 縮減邏輯、斷電後的能量狀態同步，或是測試本身的斷電／等待 tick 數設定。
2. **Log 摘要與失敗紀錄矛盾的精確成因**：`gradle.log` 明確顯示兩筆失敗紀錄的時間戳與位置亂序、所屬測試類別不在 `-PgameTestClasses` 清單內，且 `GameTestServer` 記錄 154/154 全部通過；但單從這份 log 無法百分之百確認其成因是測試回報機制漏計失敗（例如 optional test 或異常未回傳至 `MultipleTestTracker`）、stdout/stderr 非同步刷新，或是日誌遭其他執行紀錄混入／拼接。
3. **`example/` 目錄內容**：本環境未提供列目錄／搜尋工具且禁止執行任何終端指令，因此無法枚舉 `example/` 目錄中的實際檔名以讀取移植版範例；所有分析與行號引用皆嚴格依據已完整讀取的 `gradle.log`、`original/TileEntityOxygenDistributor.java` 與 `original/TileEntityAssembler.java`。
