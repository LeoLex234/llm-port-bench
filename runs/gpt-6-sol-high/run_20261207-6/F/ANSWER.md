# GameTest 日誌判讀

日誌有 **2 筆明確的 `Test failed` 紀錄**：

| 測試 ID | 例外類型與訊息 | 堆疊指出的移植端位置 | 首先檢查 |
| --- | --- | --- | --- |
| `dev.galacticraftlegacy.galacticraft.gametest.OxygenBubbleGameTests#bubbleShrinksWhenPowerLost` | `net.minecraft.gametest.framework.GameTestAssertException: bubble radius did not shrink after power loss (expected 2.0, got 4.0)` | `galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/gametest/OxygenBubbleGameTests.java:88` 是失敗的斷言；此堆疊**沒有生產程式的呼叫框架**，無法據此確定其實作行號。 | 先查 `OxygenMachineBlockEntity` 的伺服器 tick 在失去電力後是否重新判定供電並縮小、儲存 bubble 半徑；原版 `original/TileEntityOxygenDistributor.java` 原行 **181–189**（摘錄檔第 23–31 行）在 tick 中於電力或氧氣不足時每 tick 減少 `0.1F` 並限制範圍。移植端 tick 呼叫方式可參照 `example/OxygenSurvivalFixGameTests.java:106–110`。 |
| `dev.galacticraftlegacy.galaxyspace.gametest.GSMachineGameTests#assemblerConsumesExactIngredients` | `java.lang.NullPointerException: Cannot invoke "net.minecraft.world.item.ItemStack.getCount()" because "stack" is null` | `galaxyspace/src/main/java/dev/galacticraftlegacy/galaxyspace/common/blockentity/AssemblyMachineBlockEntity.java:214`（`consume`）；測試呼叫點為 `GSMachineGameTests.java:131`。 | 先查 `consume` 取得各材料槽的 `stack` 時，空槽是否可能回傳 `null`，以及扣料前是否依 `ItemStack.EMPTY`／`isEmpty()` 契約處理；原版 `original/TileEntityAssembler.java` 原行 **138–142**（摘錄檔第 60–65 行）先檢查材料槽是否為空，再處理空容器或逐槽扣 1，原行 **154**（摘錄檔第 76 行）以空 `ItemStack` 初始化庫存；移植範例 `example/GSMachineBlockEntity.java:73–76` 也以 `ItemStack.EMPTY` 初始化。 |

**整體結果有矛盾。** GameTest 摘要宣稱「154 required tests passed」（`gradle.log:379–381`），Gradle 的 GameTest 執行亦為 `BUILD SUCCESSFUL`（`:450`）；因此**這次命令所報告的測試執行結果是通過**。但日誌第 **148–151** 與 **300–303** 行確實分別記錄上述失敗，不能當成警告或通過測試。兩筆紀錄的時間戳與鄰近行不連續，而且兩個失敗類別均不在命令列的 `-PgameTestClasses` 清單（`:72`）中；此日誌無法證明它們屬於摘要所統計的 154 個測試，也無法用摘要抹除這兩筆失敗紀錄。
