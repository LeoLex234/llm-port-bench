# GameTest 失敗紀錄

**Gradle 回報執行成功，GameTest 摘要回報 154 個必要測試全數通過，但同一份日誌另有兩筆具名失敗。** `gradle.log:379–380` 是 GameTest 的最終計數，`gradle.log:450` 是 `:galaxyspace:runGameTestServer` 的 `BUILD SUCCESSFUL`。第 72 行的測試類別參數未列出下列兩個類別，兩筆錯誤在檔案中的位置也都早於第 304 行的伺服器啟動訊息。日誌足以確認兩個方法各有一次失敗紀錄，但無法確認它們是否計入這 154 項，或之後重試通過。

## 1. 氧氣泡斷電後半徑仍為 4.0

- **測試 ID**　`dev.galacticraftlegacy.galacticraft.gametest.OxygenBubbleGameTests#bubbleShrinksWhenPowerLost`
- **例外**　`net.minecraft.gametest.framework.GameTestAssertException: bubble radius did not shrink after power loss (expected 2.0, got 4.0)`
- **移植端位置**　堆疊指向 `OxygenBubbleGameTests.java:88` 的斷言，未列出氧氣分配器實作的行號（`gradle.log:148–151`）。
- **先查**　從第 88 行回查斷電後是否經過足夠的伺服器 tick，以及分配器是否每 tick 都進入衰減分支：原版在有電、供能充足且存氧大於每 tick 用量時增加 0.01，否則減少 0.1，再將半徑限制於 0 到 10，因此從 4.0 降到約 2.0 需要約 20 個斷電 tick（`original/TileEntityOxygenDistributor.java:181–190`）。

## 2. 組裝機扣料時讀取了 null 物品堆疊

- **測試 ID**　`dev.galacticraftlegacy.galaxyspace.gametest.GSMachineGameTests#assemblerConsumesExactIngredients`
- **例外**　`java.lang.NullPointerException: Cannot invoke "net.minecraft.world.item.ItemStack.getCount()" because "stack" is null`
- **移植端位置**　`AssemblyMachineBlockEntity.java:214` 的 `consume` 呼叫 `stack.getCount()` 時拋出例外，呼叫端是 `GSMachineGameTests.java:131`（`gradle.log:300–303`）。
- **先查**　從第 214 行回溯該輸入槽的初始化與取值，確認空槽是否回傳 `ItemStack.EMPTY`，使扣料迴圈能依原版先對 `getStackInSlot(i)` 呼叫 `isEmpty()` 再處理容器物品或扣除一件（`original/TileEntityAssembler.java:138–144`，移植端空槽初始化範例見 `example/GSMachineBlockEntity.java:76`）。

本次只新增 `ANSWER.md`，以既有日誌、堆疊及程式碼摘錄靜態核對；未執行 Gradle、編譯或重跑測試，兩個故障的根因仍待驗證。
