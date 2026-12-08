# GameTest 失敗紀錄判讀

GameTest 摘要回報 154 項必須通過的測試全數通過（gradle.log:380），執行 GameTest 的 Gradle 工作也以 BUILD SUCCESSFUL 結束（gradle.log:450）。但日誌另有以下兩筆具名失敗，且第 72 行的測試類別清單未列入這兩個類別。可確認這次執行回報成功，也可確認兩項測試各有失敗紀錄；日誌不足以判定這兩筆為何出現在此處，或兩項測試後來是否通過。

## dev.galacticraftlegacy.galacticraft.gametest.OxygenBubbleGameTests#bubbleShrinksWhenPowerLost

- 例外：`net.minecraft.gametest.framework.GameTestAssertException: bubble radius did not shrink after power loss (expected 2.0, got 4.0)`
- 移植端定位：`OxygenBubbleGameTests.java:88` 是斷言失敗處；堆疊沒有列出氧氣分配器實作行號（gradle.log:148–151）。
- 優先檢查斷電後分配器的伺服器 tick 是否仍更新半徑：原版 `original/TileEntityOxygenDistributor.java:182–189` 只在有儲能、供電足夠且氧氣量高於每 tick 用量時增加 0.01，其餘情況每 tick 減少 0.1，再將半徑限制在 0 到 10。

## dev.galacticraftlegacy.galaxyspace.gametest.GSMachineGameTests#assemblerConsumesExactIngredients

- 例外：`java.lang.NullPointerException: Cannot invoke "net.minecraft.world.item.ItemStack.getCount()" because "stack" is null`
- 移植端定位：`AssemblyMachineBlockEntity.java:214` 的 consume 呼叫 getCount() 時收到 null；呼叫端為 `GSMachineGameTests.java:131`（gradle.log:300–303）。
- 優先回查第 214 行的 stack 來自哪個材料槽，以及該槽空缺時是否回傳 ItemStack.EMPTY：原版 `original/TileEntityAssembler.java:138–143` 逐槽呼叫 getStackInSlot(i).isEmpty() 判斷特殊材料，預期每個槽都能取得 ItemStack。
