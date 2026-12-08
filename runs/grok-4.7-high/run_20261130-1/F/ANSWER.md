# GameTest triage

這次 `gradle.log` 裡的 GameTest 執行結果是通過。`GameTestServer` 在 19:53:42 印出 `========= 154 GAME TESTS COMPLETE` 與 `All 154 required tests passed :)`（`gradle.log:379-381`）。最後一條進度條全是 `+`，沒有代表必選失敗的 `X`、可選失敗的 `x`，也沒有還在跑的 `_` 或未開始的空白（`gradle.log:378`）。Gradle 任務 `:galaxyspace:runGameTestServer` 以 `BUILD SUCCESSFUL in 2m 34s` 結束（`gradle.log:450`）。必選測試失敗時，這個任務不會以成功結束。

批次數量加總與 154 一致：`astro_miner_schematic` 7、`defaultBatch:1` 100、`defaultBatch:2` 2、`phase20_rocket_travel` 15、`phase20_rocket_travel_mars` 2、`cargo_rocket` 8、`phase20_stations` 13、`phase20_rocket_travel_moon` 1、`nasa_workbench_parity` 6（`gradle.log:309-377`）。19:52:17 的 `154 tests are now running`（`gradle.log:310`）與這個總數相同。

檔案裡另有兩段 `Test failed` ERROR。它們和上述摘要不一致。兩段的時間戳都插在更早的日誌中間，不在那條一路走到「全部通過」的順序裡：

- `19:52:41` 的氧氣泡失敗（`gradle.log:148-151`）夾在 `19:51:52` 的主執行緒設定檔修正之間（`gradle.log:147` 與 `gradle.log:152`）。伺服器要到 `19:52:13` 才啟動 GameTest（`gradle.log:304`），第一個批次 `19:52:16` 才開始。
- `19:53:07` 的組裝機失敗（`gradle.log:300-303`）夾在兩行 `19:52:13` 之間（`gradle.log:299` 與 `gradle.log:304`）。

同一份依序寫出的紀錄不會先印出未來的例外，再回頭印完啟動設定。因此這兩段是失敗紀錄，不能拿來推翻結尾的 154 項通過與 `BUILD SUCCESSFUL`。

進度條上的 `_` 是尚未結束的測試。例如 `19:53:39` 的長條在尾端還有一個 `_` 與六個空白（`gradle.log:375`），下一個批次正是 6 個測試的 `nasa_workbench_parity`（`gradle.log:377`），結束時全部變成 `+`。`LevelChunk` 的 `but failed`、`server.properties` 的 `NoSuchFileException`、`No safe rocket arrival site`、設定檔修正與編譯 deprecation 都是警告或啟動訊息，不是失敗的測試。

命令列 `-PgameTestClasses` 列出的類別是 `AstroMinerSchematicGameTests`、`CargoRocketGameTests`、`MoonBuggyGameTests`、`NasaWorkbenchParityGameTests`、`Phase20StationGameTests`、`GSGearGameTests`、`M2MoonProgressionGameTests`、`M3dAdvancedRocketCraftGameTests`、`M3dTierThreeAssemblyGameTests`、`NasaPartsGameTests`、`NasaReviewGameTests`、`Phase20RocketTravelGameTests`、`Phase20SurvivalGameTests`（`gradle.log:72`）。日誌有確認啟用的 namespace（`gradle.log:247`），沒有確認這個 class 清單有被套用。

## 失敗紀錄

### 1. `dev.galacticraftlegacy.galacticraft.gametest.OxygenBubbleGameTests#bubbleShrinksWhenPowerLost`

- 例外：`net.minecraft.gametest.framework.GameTestAssertException: bubble radius did not shrink after power loss (expected 2.0, got 4.0)`（`gradle.log:148-149`）。
- 堆疊裡的 port 位置：`OxygenBubbleGameTests.java:88`，由 `GameTestHelper.assertTrue`（`GameTestHelper.java:612`）拋出（`gradle.log:150-151`）。堆疊在這一幀結束，沒有方塊實體幀。日誌能指出的責任行就是斷言本身。
- 先查這一句：氧氣分配器的伺服器 tick（原版 `func_73660_a`，對應 port 的方塊實體 server tick）在 `super.func_73660_a()` 之後，只要 `getEnergyStoredGC() > 0`、`hasEnoughEnergyToRun`、`getOxygenStored() > oxygenPerTick` 三者有一項不成立，就必須 `bubbleSize -= 0.1F`，再夾到 0 與 10 之間（`original/TileEntityOxygenDistributor.java` 左欄 181-189）；這次斷電後半徑仍是 4.0，斷言期望 2.0。

依據：成長條件與每 tick `+0.01F` / `-0.1F` 寫在左欄 183-186，上限夾取在左欄 189。左欄 196 的 `bubbleR = floor(size) + 4` 是掃描半徑，斷言裡的 2.0 與 4.0 是浮點泡泡大小。`example/GSMachineBlockEntity.java:224-231` 的泡泡步進屬於行星護盾（有電 `+0.1F`、沒電 `-0.5F`）與輻射穩定器（`+0.01F` / `-0.05F`），不是這台氧氣分配器。`example/OxygenSurvivalFixGameTests.java` 沒有 `bubbleShrinksWhenPowerLost`。

這段紀錄的時間戳落在 `astro_miner_schematic` 批次期間（`19:52:16` 到 `19:52:43`）。該類別不在 `-PgameTestClasses` 清單裡，整份日誌也沒有它的通過行。

### 2. `dev.galacticraftlegacy.galaxyspace.gametest.GSMachineGameTests#assemblerConsumesExactIngredients`

- 例外：`java.lang.NullPointerException: Cannot invoke "net.minecraft.world.item.ItemStack.getCount()" because "stack" is null`（`gradle.log:300-301`）。
- 堆疊裡的 port 位置：`dev.galacticraftlegacy.galaxyspace.common.blockentity.AssemblyMachineBlockEntity.consume(AssemblyMachineBlockEntity.java:214)`，呼叫端是 `GSMachineGameTests.java:131`（`gradle.log:302-303`）。責任行是 `consume` 的第 214 行，因為 NPE 在那裡對 null 呼叫 `getCount()`。
- 先查這一句：`consume` 在呼叫 `ItemStack.getCount()` 之前要先處理合成矩陣的 null 空格；原版 `func_70301_a`（`getStackInSlot`）對 `testCraftMatrix` 可以回傳 null（`original/TileEntityAssembler.java` 左欄 186 與 214），消耗路徑只在非空時每格移除 1 個，水桶（`Items.field_151131_as`）改放空桶（`Items.field_151133_ar`）（同檔左欄 138-144）。

依據：左欄 186 以 `testCraftMatrix.func_70301_a(var5) != null` 判斷合成格有物品，主物品欄則用 `func_190926_b`（`ItemStack.isEmpty`，左欄 177）。左欄 211-216 的 `func_70298_a` 只有在移除結果不是 null 時才 `updateInput()`。左欄 204-207 的 `func_70301_a` 在索引超出主物品欄時直接回傳合成矩陣的格子，空格可以是 null。題目對應：`func_70301_a` = `getStackInSlot`，`func_190926_b` = `ItemStack.isEmpty`；NPE 呼叫的 `getCount()` 是原版 `func_190916_E`。`example/GSMachineBlockEntity.java:336-339` 是在 `NonNullList` 上先 `isEmpty()` 再 `getCount()`，那個類別是氣體收集、流體與護盾機，不是 `AssemblyMachineBlockEntity`。

這段紀錄的時間戳落在 `defaultBatch:1` 期間（`19:52:43` 到 `19:53:16`）。`GSMachineGameTests` 同樣不在 `-PgameTestClasses` 清單裡，日誌沒有它的通過行。

## 修改內容

沒有改 port 程式。題目範圍只有 `ANSWER.md`。

## 不確定之處

- 兩段堆疊都只有兩幀。若原本還有更長的 `GameTestServer` 幀，檔案裡沒有留下。氧氣泡測試因此無法從堆疊指到某個方塊實體行號。
- 期望值 2.0 與實測 4.0 的差是 2.0，與原版每 tick 減少 0.1 連續 20 tick 的結果相同。日誌沒有寫出起始半徑與等待 tick 數，20 tick 只是與左欄 186 相符的推算。
- `-PgameTestClasses` 是否真的把執行限制在那 13 個類別，這份日誌沒有寫出來。namespace 清單有印出，class 篩選沒有。
- 看不到 `AssemblyMachineBlockEntity.java` 與 `OxygenBubbleGameTests.java` 本體，第 214 行與第 88 行的內容只能依堆疊與原版對照推斷。
