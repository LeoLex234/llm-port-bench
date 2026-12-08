# GameTest 日誌判讀

日誌有兩筆具名的 GameTest 失敗。就本次回歸驗收而言，判定未通過。GameTest 與 Gradle 的結尾都回報成功，但日誌沒有交代這兩筆失敗如何結案，因此無法確認它們是否屬於最後統計的 154 個測試，或是否曾重試成功。

## `dev.galacticraftlegacy.galacticraft.gametest.OxygenBubbleGameTests#bubbleShrinksWhenPowerLost`

- **例外**　`net.minecraft.gametest.framework.GameTestAssertException: bubble radius did not shrink after power loss (expected 2.0, got 4.0)`（`gradle.log:148–151`）。
- **移植端位置**　`OxygenBubbleGameTests.java:88` 是堆疊中唯一的移植端 frame，指向失敗斷言；堆疊未提供氧氣分配器的實作行號。
- **優先檢查**　確認斷電後氧氣分配器的 block entity server tick 仍會執行，並在更新能源狀態後走到每 tick 將半徑減 `0.1F`、再限制於 `0.0F` 至 `10.0F` 的分支（`original/TileEntityOxygenDistributor.java` 原始第 168、181–189 行）。

## `dev.galacticraftlegacy.galaxyspace.gametest.GSMachineGameTests#assemblerConsumesExactIngredients`

- **例外**　`java.lang.NullPointerException: Cannot invoke "net.minecraft.world.item.ItemStack.getCount()" because "stack" is null`（`gradle.log:300–303`）。
- **移植端位置**　`AssemblyMachineBlockEntity.java:214` 的 `consume` 解參考了 `null`；呼叫端為 `GSMachineGameTests.java:131`。
- **優先檢查**　追查 `consume` 的 `stack` 來源，確認配方矩陣的空槽以 `ItemStack.EMPTY` 表示，並核對配方成立後逐格扣一個及原有容器替換的行為（`original/TileEntityAssembler.java` 原始第 123–125、138–146、204–208 行；`example/GSMachineBlockEntity.java:76` 示範空槽初始化）。

## 摘要與失敗紀錄的出入

- `gradle.log:379–380` 回報 154 個 GameTest 完成且所有 154 個必須通過的測試皆通過；`gradle.log:450` 則回報 GameTest 的 Gradle 呼叫 `BUILD SUCCESSFUL`，第 70 行的成功屬於前一個 `:galaxyspace:classes` 呼叫。
- 第 72 行的 `-PgameTestClasses` 清單未列出上述兩個類別，且兩筆失敗紀錄都插在時間戳更早的啟動訊息之間。這些線索不足以確定失敗紀錄的來源或它們是否進入最終計數，故保留兩筆具名失敗，也保留 runner 與 Gradle 回報的成功狀態；無法推算另一組最終通過／失敗數。`server.properties` 的載入例外（第 212–213 行）屬於伺服器啟動訊息，之後伺服器仍開始執行 GameTest。

## 變更與檢查

僅新增 `ANSWER.md`。靜態核對了日誌中的具名失敗、例外、堆疊、測試篩選參數和結尾摘要，以及原版摘錄的行號。未執行 Gradle、編譯或測試；兩筆失敗的最終狀態與實作根因仍待確認。
