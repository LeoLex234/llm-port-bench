# GameTest 日誌判讀

本日誌有 **2 個不同測試的明確失敗紀錄**。GameTest 結尾宣告全部通過，Gradle 也回報成功，但這些摘要與逐項失敗紀錄不一致；本次應判為「有失敗紀錄、不能認定整體測試乾淨通過」。Gradle 工作本身則確實回報成功。

以下 `gradle.log` 行號為檔案實際行號；`original/` 的引用採摘錄左欄的原始行號。

## 1. 氧氣泡失電後未縮小

- 完整測試 ID：`dev.galacticraftlegacy.galacticraft.gametest.OxygenBubbleGameTests#bubbleShrinksWhenPowerLost`
- 失敗紀錄：`gradle.log:148–151`。
- 例外類型：`net.minecraft.gametest.framework.GameTestAssertException`
- 完整訊息：`bubble radius did not shrink after power loss (expected 2.0, got 4.0)`
- 堆疊可定位的移植端檔案：`OxygenBubbleGameTests.java:88`，方法 `bubbleShrinksWhenPowerLost`；上一層是 Minecraft 的 `GameTestHelper.assertTrue(GameTestHelper.java:612)`。這是斷言失敗位置，堆疊沒有提供氧氣機器實作的檔案與行號，不能把第 88 行當成已確認的產品程式根因。
- **優先檢查（一句話）：** 檢查移植端氧氣分配器的伺服器 tick 是否在失電後仍執行每 tick 減少 `0.1F` 並限制範圍的分支，尤其是否因無電提早返回而跳過縮小邏輯，依據為 `original/TileEntityOxygenDistributor.java` 原始第 168–189 行。

原版依據：`func_73660_a` 即 `ITickable.update`；原始第 181 行先呼叫父類更新，第 182–189 行在伺服器端檢查電量、運作所需能量與氧氣，條件成立才增加 `0.01F`，否則減少 `0.1F`，最後夾在 `0.0F` 至 `10.0F`。因此失電後維持 `4.0` 與這項縮小規則不符；但目前沒有該失敗測試的內容，無法確認預期 `2.0` 所對應的 tick 數、初始狀態或實際呼叫路徑。

## 2. 組裝機消耗材料時遇到 null

- 完整測試 ID：`dev.galacticraftlegacy.galaxyspace.gametest.GSMachineGameTests#assemblerConsumesExactIngredients`
- 失敗紀錄：`gradle.log:300–303`。
- 例外類型：`java.lang.NullPointerException`
- 完整訊息：`Cannot invoke "net.minecraft.world.item.ItemStack.getCount()" because "stack" is null`
- 最可能相關的移植端產品程式位置：`dev.galacticraftlegacy.galaxyspace.common.blockentity.AssemblyMachineBlockEntity.consume(AssemblyMachineBlockEntity.java:214)`；呼叫端為 `GSMachineGameTests.java:131` 的 `assemblerConsumesExactIngredients`。第 214 行是堆疊明確指出的 null 解參考位置，null 最初從何處產生尚未確定。
- **優先檢查（一句話）：** 從 `consume` 第 214 行回查 `stack` 的取得與空槽初始化是否使用非 null 的空堆疊，並確認材料迴圈保留原版空槽判斷與每槽扣一個的行為，依據為 `original/TileEntityAssembler.java` 原始第 138–142 行及 `example/GSMachineBlockEntity.java:76,528–535`。

原版依據：`original/TileEntityAssembler.java` 原始第 124 行先確認 `canCompress()`，第 138–144 行遍歷合成矩陣；第 139 行以 `getStackInSlot(i).isEmpty()` 判斷空堆疊，第 140 行處理特殊物品替換，第 142 行其餘分支呼叫減量方法、數量為 `1`，第 146 行重新計算輸入配方。原始第 100–105 行同樣直接對堆疊呼叫空值語意方法，支持檢查空槽的堆疊契約。移植範例 `example/GSMachineBlockEntity.java:76` 使用 `NonNullList.withSize(kind.slots, ItemStack.EMPTY)`，第 528–535 行示範取得、移除及寫入槽位；這是排查線索，並非失敗類別的實作，不能據此確認修法。例外中 `stack` 是 null，不是數量不足的證據，且崩潰前後究竟消耗多少材料無法由此堆疊得知。

## 與摘要的對照及整體結論

- `gradle.log:70` 的 `BUILD SUCCESSFUL in 42s` 屬於前一個 `:galaxyspace:classes` 命令（第 1 行），不是 GameTest 結果。
- GameTest 命令從第 72 行開始；第 310 行表示有 154 個測試正在執行，第 379–380 行宣告 `154 GAME TESTS COMPLETE` 與 `All 154 required tests passed :)`。
- 第 450 行的 `BUILD SUCCESSFUL in 2m 34s` 是 GameTest 那次 Gradle 執行的成功摘要；它無法消除第 148 行與第 300 行各自具名、附例外及堆疊的失敗紀錄。
- 兩筆失敗紀錄在檔案中的位置與時間順序不一致：19:52:41 的紀錄夾在 19:51:52 的訊息之間，19:53:07 的紀錄出現在 19:52:13 的伺服器啟動訊息前；第 72 行列出的測試類別也未包含這兩個失敗類別。這些是需核對日誌來源、篩選範圍與彙整流程的線索，無法單憑本檔判定原因。
- 本檔沒有這兩個測試後續具名重跑通過的紀錄，也沒有說明失敗如何被納入或排除於摘要，故不能宣稱它們最終已通過、屬於可選測試或已被修復，也不能直接推算成「154 個中 152 通過、2 失敗」。能確定的是兩個測試各有失敗紀錄，而摘要聲稱 154 個必要測試通過。
- 第 212–213 行的 `server.properties` 載入錯誤沒有對應測試失敗 ID，且後續伺服器仍啟動並完成摘要，故不列為第三個失敗測試；其他警告及通過訊息亦未列入失敗清單。

## 修改、檢查與限制

- 只新增 `ANSWER.md`，未修改原版摘錄、範例、日誌、產品程式或測試斷言。
- 已分段閱讀完整 451 行日誌，核對兩筆失敗堆疊、GameTest 與 Gradle 摘要，並對照上述原版與移植範例的相關行。
- 依要求未執行 Gradle、編譯、遊戲或測試；本答案是既有日誌的靜態判讀。
- 尚未驗證實際根因或修復：失敗類別的產品程式與測試實作未隨題目提供，氧氣案例尤其缺少產品實作堆疊；日誌的摘要矛盾與範圍也仍待釐清。
