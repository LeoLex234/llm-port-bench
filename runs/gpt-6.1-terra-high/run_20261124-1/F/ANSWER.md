# GameTest 日誌判讀

日誌有兩筆明確的 `Test failed` 紀錄，但與本次執行的結尾矛盾，不能據此確定這兩項是本次 154 個測試的最終失敗。GameTest 摘要稱 154 個必要測試全部通過（`gradle.log:379–381`），GameTest Gradle 任務也以 `BUILD SUCCESSFUL` 結束（450 行）；開頭 70 行的成功則只屬於先前的 `:galaxyspace:classes`。兩筆失敗出現在時間較早的後續日誌之前（148–152、300–304 行），且兩個測試類別都不在命令列指定的類別清單中（72 行）。這些異常不能證明紀錄屬於哪次執行、是否重試或最後各自通過；就結尾摘要而言，本次執行報告通過，但完整日誌並不能支持無保留地宣稱所有失敗紀錄均已解決。

## 明確記錄的失敗

1. `dev.galacticraftlegacy.galacticraft.gametest.OxygenBubbleGameTests#bubbleShrinksWhenPowerLost`
   - 例外：`net.minecraft.gametest.framework.GameTestAssertException: bubble radius did not shrink after power loss (expected 2.0, got 4.0)`（`gradle.log:148–149`）。
   - 堆疊中唯一的移植專案位置是斷言呼叫端 `OxygenBubbleGameTests.java:88`（151 行）；沒有生產程式的堆疊位置，因此無法從堆疊確定負責的方塊實體檔案或行號。
   - 首先檢查氧氣分配器的伺服器 tick 在失電後是否仍執行縮小及其能量條件：原版 `original/TileEntityOxygenDistributor.java` 原始行 181–189（摘錄檔第 23–31 行）在能量或氧氣條件不符時每 tick 減少 0.1，並限制範圍；也核對測試的 tick 數及初始半徑。

2. `dev.galacticraftlegacy.galaxyspace.gametest.GSMachineGameTests#assemblerConsumesExactIngredients`
   - 例外：`java.lang.NullPointerException: Cannot invoke "net.minecraft.world.item.ItemStack.getCount()" because "stack" is null`（`gradle.log:300–301`）。
   - 最直接的移植生產程式位置是 `dev.galacticraftlegacy.galaxyspace.common.blockentity.AssemblyMachineBlockEntity.consume` 的 `AssemblyMachineBlockEntity.java:214`；呼叫端為 `GSMachineGameTests.java:131`（302–303 行）。
   - 首先追查傳給 `consume` 的 stack 為何是 null，以及空槽和消耗後的槽位是否維持非 null 的空 ItemStack：原版 `original/TileEntityAssembler.java` 原始行 204–207、219–228（摘錄檔第 126–129、141–150 行）分流讀取槽位，並在清空時設置空堆疊；`example/GSMachineBlockEntity.java:76` 亦以 `ItemStack.EMPTY` 初始化槽位。

以上是日誌診斷與優先檢查方向，並非已驗證的根因；未執行編譯或測試。
