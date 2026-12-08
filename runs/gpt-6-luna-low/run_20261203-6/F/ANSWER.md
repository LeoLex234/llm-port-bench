# GameTest log triage

## 個別失敗記錄

1. **`dev.galacticraftlegacy.galacticraft.gametest.OxygenBubbleGameTests#bubbleShrinksWhenPowerLost`**（`gradle.log:148–151`）
   - 例外：`net.minecraft.gametest.framework.GameTestAssertException: bubble radius did not shrink after power loss (expected 2.0, got 4.0)`。
   - 最可能負責的 port 檔案：`galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/blockentity/OxygenDistributorBlockEntity.java`（此筆堆疊只指到 GameTest 的斷言行 `OxygenBubbleGameTests.java:88`，沒有列出 production stack frame；檔名依測試對象與 legacy 行為推定）。
   - 優先檢查失去供電後的 server tick 是否確實執行半徑遞減，以及測試觀察前是否有繼續增長/未更新的 tick；legacy `TileEntityOxygenDistributor.func_73660_a` 在缺少能量或氧氣時每 tick 減 `0.1F`，並將半徑限制在 0 到 10（`original/TileEntityOxygenDistributor.java:168–193`）。

2. **`dev.galacticraftlegacy.galaxyspace.gametest.GSMachineGameTests#assemblerConsumesExactIngredients`**（`gradle.log:300–303`）
   - 例外：`java.lang.NullPointerException: Cannot invoke "net.minecraft.world.item.ItemStack.getCount()" because "stack" is null`。
   - 最可能負責的 port 檔案與行號：`galaxyspace/src/main/java/dev/galacticraftlegacy/galaxyspace/common/blockentity/AssemblyMachineBlockEntity.java:214`（堆疊直接指向 `consume`）。
   - 優先檢查消耗材料時讀取槽位後是否可能得到 `null`，並以空堆疊語意處理後再讀取數量；legacy 使用 `func_70301_a` 取得槽位、以 `func_190926_b` 檢查空堆疊，逐格消耗材料（`original/TileEntityAssembler.java:138–146, 204–207`）。

## 摘要與判讀

log 記錄了以上兩項 `Test failed`，因此就完整 run log 而言，這次執行**有個別 GameTest 失敗，不能視為乾淨通過**。另一方面，GameTest 結尾寫的是 `All 154 required tests passed`（`gradle.log:379–381`），Gradle 也寫 `BUILD SUCCESSFUL`（`gradle.log:450`）。這些摘要只支持「154 個 required tests 通過」及「Gradle task 成功」；它們與兩筆明確失敗記錄並不矛盾到足以抹去失敗，應理解為失敗項目沒有使 required-test 計數或 Gradle task 失敗。`server.properties` 缺檔訊息是啟動時的設定警告/例外（`gradle.log:212–226`），不是額外的 GameTest 失敗。
