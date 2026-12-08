# GameTest 執行結果

**整體執行回報成功，但日誌有兩筆具名的測試失敗紀錄。** `gradle.log:379–380` 記載測完 154 項，且 154 項必要測試全部通過；第 450 行也顯示這次 `:galaxyspace:runGameTestServer` 的 Gradle 建置成功。第 72 行命令的 `-PgameTestClasses` 清單未列出下述兩個類別。日誌足以確認兩個案例各自報錯，但無法確認它們是否納入這 154 項統計，或解釋失敗紀錄為何出現在同一份日誌中。

## 1. 氧氣泡斷電後未縮小

- **完整測試 ID**　`dev.galacticraftlegacy.galacticraft.gametest.OxygenBubbleGameTests#bubbleShrinksWhenPowerLost`
- **例外**　`net.minecraft.gametest.framework.GameTestAssertException: bubble radius did not shrink after power loss (expected 2.0, got 4.0)`
- **移植端位置**　堆疊指向 `OxygenBubbleGameTests.java:88` 的斷言。這是觀察到半徑仍為 4.0 的位置，堆疊未提供氧氣分配器實作的行號（`gradle.log:148–151`）。
- **優先檢查**　從第 88 行回查斷電到讀值之間的伺服器 tick 數，以及分配器是否在每個無電 tick 仍將半徑減少 `0.1F` 並限制在 0 至 10 之間（原版 `TileEntityOxygenDistributor.java:181–189`）。

## 2. 組裝機扣料時讀到 null

- **完整測試 ID**　`dev.galacticraftlegacy.galaxyspace.gametest.GSMachineGameTests#assemblerConsumesExactIngredients`
- **例外**　`java.lang.NullPointerException: Cannot invoke "net.minecraft.world.item.ItemStack.getCount()" because "stack" is null`
- **移植端位置**　`AssemblyMachineBlockEntity.java:214` 的 `consume` 對 null 呼叫了 `getCount()`，呼叫端是 `GSMachineGameTests.java:131`（`gradle.log:300–303`）。
- **優先檢查**　沿第 214 行的 `stack` 回查配方格索引及空格回傳值，確認空格以 `ItemStack.EMPTY` 表示，因為原版會直接對取出的格子呼叫 `isEmpty()`，且配方格索引須扣除機器自身的庫存格數（原版 `TileEntityAssembler.java:138–143、204–207`；移植範例 `GSMachineBlockEntity.java:76`）。

本次僅新增 `ANSWER.md`，靜態核對失敗堆疊、執行摘要及原版摘錄。未執行 Gradle、編譯或重跑測試，兩處行為的根因仍待驗證。
