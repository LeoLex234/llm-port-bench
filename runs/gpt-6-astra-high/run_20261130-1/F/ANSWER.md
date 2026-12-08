# GameTest 日誌判讀

`gradle.log` 共 451 行，分段讀取後找到 **2 個不同測試的明確失敗紀錄**。Gradle 回報成功，GameTest 摘要也宣稱全數通過，但它們與逐項失敗紀錄不一致，因此不能將這份日誌認定為無失敗的測試通過結果。

下列 `gradle.log` 行號為檔案實際行號；`original/` 引用的是摘錄左欄的原始行號。

## 1. 氧氣泡失去電力後沒有縮小

- 完整測試 ID：`dev.galacticraftlegacy.galacticraft.gametest.OxygenBubbleGameTests#bubbleShrinksWhenPowerLost`
- 失敗證據：`gradle.log:148–151`。
- 例外類型：`net.minecraft.gametest.framework.GameTestAssertException`
- 原始訊息：`bubble radius did not shrink after power loss (expected 2.0, got 4.0)`
- 堆疊中的移植端位置：`dev.galacticraftlegacy.galacticraft.gametest.OxygenBubbleGameTests.bubbleShrinksWhenPowerLost`，`OxygenBubbleGameTests.java:88`；上一層是 Minecraft 的 `GameTestHelper.java:612`。第 88 行是斷言失敗位置，**堆疊沒有氧氣機器的實作檔名或行號**，不能把它當作已定位的實作缺陷，亦不能虛構生產程式碼行號。
- 優先檢查（一句）：先檢查移植端氧氣分配器的 server tick 是否因斷電提前返回而跳過半徑衰減，並核對測試實際經過的 tick 數，因原版 `original/TileEntityOxygenDistributor.java:181–189` 在伺服器端每 tick 檢查能源、運作電力與氧氣，不滿足時仍將 `bubbleSize` 減 `0.1F`，最後限制於 `0.0F–10.0F`。

原版第 183–186 行只有在 `getEnergyStoredGC() > 0.0F`、`hasEnoughEnergyToRun`、`getOxygenStored() > oxygenPerTick` 三項皆成立時增加 `0.01F`，否則縮小；所以半徑維持 4.0 與應有的斷電衰減不符。不過，要確認測試期待 2.0 的時機是否正確，仍需實際測試內容與 tick 安排，現有堆疊未提供。

`example/GSMachineBlockEntity.java:224–231` 示範 inactive 狀態仍更新半徑並 clamp 的模式，但這段屬於行星護盾／輻射穩定器，數值不同，不能取代氧氣分配器原版的 `-0.1F` 規則；`example/OxygenSurvivalFixGameTests.java` 也不是本次堆疊中的失敗測試類別。

## 2. 組裝機消耗材料時解參考 null

- 完整測試 ID：`dev.galacticraftlegacy.galaxyspace.gametest.GSMachineGameTests#assemblerConsumesExactIngredients`
- 失敗證據：`gradle.log:300–303`。
- 例外類型：`java.lang.NullPointerException`
- 原始訊息：`Cannot invoke "net.minecraft.world.item.ItemStack.getCount()" because "stack" is null`
- 最直接的移植端故障位置：`dev.galacticraftlegacy.galaxyspace.common.blockentity.AssemblyMachineBlockEntity.consume`，`AssemblyMachineBlockEntity.java:214`；呼叫端為 `GSMachineGameTests.java:131`。這是 `stack.getCount()` 解參考 null 的位置，null 最初產生的位置尚未確定。
- 優先檢查（一句）：先追查 `consume` 第 214 行的 `stack` 從槽位初始化、讀取或消耗後回寫的哪一步變成 null，核對空槽是否保持 `ItemStack.EMPTY` 的契約及逐槽消耗流程，依據原版 `original/TileEntityAssembler.java:138–146` 直接對 `getStackInSlot(i)` 呼叫 `isEmpty()` 並逐槽處理、以及第 154 行以空 ItemStack 初始化 `NonNullList`。

原版第 139–142 行對指定物品先做替換，其餘分支每槽取走 1 個，最後第 146 行更新配方；不可只略過 null 而忽略應消耗的材料。移植範例 `example/GSMachineBlockEntity.java:76` 使用 `NonNullList.withSize(kind.slots, ItemStack.EMPTY)`，第 529–535 行展示容器移除與回寫，可作為核對空槽處理的參考；它不是堆疊中的 `AssemblyMachineBlockEntity`，無法據此宣稱已找到實際 null 來源。

此測試在 NPE 處失敗，日誌本身不能證明它已完成「材料消耗數量」的斷言，也不能直接判定多扣或少扣了多少材料。

## 與摘要的矛盾及整體結果

- `gradle.log:70–71` 的 `BUILD SUCCESSFUL in 42s` 屬於前一個 `:galaxyspace:classes` 命令，不代表 GameTest 結果。
- `gradle.log:72` 才開始 GameTest 命令；第 310 行回報 154 個測試執行中，第 379–380 行回報 `154 GAME TESTS COMPLETE` 與 `All 154 required tests passed :)`。
- 第 450–451 行回報該 GameTest Gradle 命令 `BUILD SUCCESSFUL in 2m 34s`、27 個 actionable tasks；這支持 Gradle 任務被判為成功，不能抹除第 148 與 300 行的具名失敗。
- 兩個失敗類別均不在第 72 行列出的 `-PgameTestClasses` 清單中；失敗紀錄的時間也與相鄰行不順序：19:52:41 的紀錄夾在 19:51:52 訊息之間，19:53:07 的紀錄出現在 19:52:13 的啟動訊息之前。這些是紀錄歸屬／彙總不一致的線索，不能單憑它們斷言曾有重跑、混入別次執行、或這兩項是選用測試。
- 日誌未提供這兩項隨後重試通過的具名證據，也未說明它們是否計入摘要的 154 項；因此不能推算成「154 項中 152 過、2 失敗」，亦不能把總數自行改成 156。

**判定：Gradle 執行結果為成功；逐項紀錄顯示上述兩個測試曾失敗；整體測試驗收不能判為全數通過。** 若必須作通過／失敗二分，本次驗收應判為未通過，直到釐清失敗紀錄的歸屬與摘要統計差異；這不等於聲稱日誌有 `BUILD FAILED`。需要後續核對測試篩選、報告收集與執行來源，現有檔案不足以確定矛盾原因。

第 212–240 行的 `java.nio.file.NoSuchFileException: server.properties` 是伺服器設定載入錯誤，沒有對應的具名測試失敗，且後續測試伺服器仍啟動，不列為第三個失敗測試；其餘警告亦不計入。

## 修改、檢查與限制

- 修改檔案：僅新增 `ANSWER.md`，整理兩筆失敗的 ID、例外、堆疊位置、原版依據、優先檢查方向及摘要矛盾。
- 已做檢查：分段閱讀 `gradle.log:1–451`，對照 GameTest／Gradle 摘要、原版摘錄及移植範例相關行；完成文件內容核對。
- 未執行 Gradle、編譯、GameTest、回歸報告器或其他測試；未修改程式碼或放寬斷言。
- 尚未確認：氧氣泡實作的具體故障行、組裝機 null 的來源，以及兩筆失敗與 154 項摘要的實際關係；本文檢查方向為依據現有證據提出的假設，並非已驗證修復。
