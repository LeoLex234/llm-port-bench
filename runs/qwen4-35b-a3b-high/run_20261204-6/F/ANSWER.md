# ANSWER — gradle.log 失敗測試 triage

## 日誌中失敗的测试（共 2 個）

日誌中只有兩筆 `[Server thread/ERROR] [minecraft/GameTestHelper]: Test failed:` 記錄，其餘 ERROR/WARN
（例如 L212–240 的 `server.properties` 缺失、L336–346 的 DUMMY block entity 警告、L34–58 的編譯 deprecation
警告）都不是測試失敗。

### 1. `dev.galacticraftlegacy.galacticraft.gametest.OxygenBubbleGameTests#bubbleShrinksWhenPowerLost`

- **例外與訊息**（gradle.log L148–149）：
  `net.minecraft.gametest.framework.GameTestAssertException: bubble radius did not shrink after power loss (expected 2.0, got 4.0)`
- **堆疊中的移植檔**（gradle.log L150–151）：
  `net.minecraft.gametest.framework.GameTestHelper.assertTrue(GameTestHelper.java:612)`
  ← `dev.galacticraftlegacy.galacticraft.gametest.OxygenBubbleGameTests.bubbleShrinksWhenPowerLost(OxygenBubbleGameTests.java:88)`。
  堆疊只到測試本身的斷言（OxygenBubbleGameTests.java:88），代表是斷言條件不成立，而非產品檔拋出例外；
  真正負責的移植程式是氧氣泡方塊實體的 server tick（`func_73660_a` = `ITickable.update`）。
- **先查什麼**：對照 `original/TileEntityOxygenDistributor.java` 原始行號 168（`func_73660_a`）與
  182–190：原版在 `getEnergyStoredGC() > 0 && hasEnoughEnergyToRun && getOxygenStored() > oxygenPerTick`
  不成立時，**每 tick 執行 `this.bubbleSize -= 0.1F`**（原始行號 186），並 clamp 到 0–10（原始行號 189），
  半徑由 `MathHelper.floor(size) + 4` 推出（原始行號 196）。半徑完全沒縮（4.0 = 初始值）表示斷電後的
  縮小分支根本沒執行。優先檢查移植版的 oxygen distributor / bubble block entity tick：
  (a) 斷電（能量為 0 或 `hasEnoughEnergyToRun=false`）時 else 分支是否被反轉、遗漏或被其他條件短路；
  (b) 原版以 `!world.isRemote`（原始行號 169、182 的 `field_72995_K`）守衛，移植版是否在 dedicated server
  上根本沒呼叫該 tick；(c) 縮小速率是否被寫成 example/GSMachineBlockEntity.java L229 中輻射穩定器的
  `-0.05F`（那是另一種機器的數值），而原版 distributor 是 `-0.1F`（原始行號 186）。

### 2. `dev.galacticraftlegacy.galaxyspace.gametest.GSMachineGameTests#assemblerConsumesExactIngredients`

- **例外與訊息**（gradle.log L300–301）：
  `java.lang.NullPointerException: Cannot invoke "net.minecraft.world.item.ItemStack.getCount()" because "stack" is null`
- **堆疊中的移植檔**（gradle.log L302–303）：
  `dev.galacticraftlegacy.galaxyspace.common.blockentity.AssemblyMachineBlockEntity.consume(AssemblyMachineBlockEntity.java:214)`
  ← `dev.galacticraftlegacy.galaxyspace.gametest.GSMachineGameTests.assemblerConsumesExactIngredients(GSMachineGameTests.java:131)`。
  最可能的責任檔是 **AssemblyMachineBlockEntity.java 第 214 行**（`consume`）。
- **先查什麼**：對照 `original/TileEntityAssembler.java` 原始行號 123–148（`compressIntoSlot`）：原版在消耗
  合成矩陣每個 slot 前，先用 `func_70301_a(i)`（=`getStackInSlot`）搭配 `func_190926_b()`（=`isEmpty`）
  守衛空 slot（原始行號 139），非玻璃 slot 才呼叫 `func_70298_a(i, 1)` 扣 1 個（原始行號 142）；且原始碼
  明確顯示 matrix 的 `getStackInSlot` 可能回傳 **null**（原始行號 108 有 `func_70301_a(var5) != null` 的
  null 檢查；`func_70298_a` 對空 slot 回傳 `ItemStack.field_190927_a` 而非 null，見原始行號 211–236）。
  因此優先檢查 consume() 第 214 行附近：是否在遍历合成矩陣 slot 時，把某個可能為 null／空的 stack
  直接呼叫 `getCount()`，漏掉了原版 `isEmpty`（原始行號 139）或 null（原始行號 108、186）守衛——
  可參考 example/GSMachineBlockEntity.java L336–337 `transferContainer` 先 `stack.isEmpty()` 再操作的写法。

## 整體判定：失敗記錄與 summary 不一致

- **GameTest summary 說全過**：L379–381 `154 GAME TESTS COMPLETE` / `All 154 required tests passed :)`；
  Gradle L450 `BUILD SUCCESSFUL`。各批次總數 7+100+2+15+2+8+13+1+6（L309、312、363、364、366、369、372、374、377）
  恰好 = 154，與 summary 一致。
- **但有兩筆明確的失敗記錄**（L148、L300），且 L310 也回報 `154 tests are now running!`。
- **日誌支持的解讀**：兩個失敗測試的類別（`OxygenBubbleGameTests`、`GSMachineGameTests`）**都不在**
  L72 指令列 `-PgameTestClasses=...` 選取的 13 個類別清單中；批次總和 154 只由選取類別構成且全部通過，
  所以「required 154 tests」的 summary 與 BUILD SUCCESSFUL 對「required 集合」而言是自洽的。
  這兩筆 `Test failed:` 是選取範圍之外的失敗記錄，未被計入 required summary，因此 run 整體
  「依 runner 契約」判定為通過；但記錄本身是真實的失敗（有完整斷言／NPE 堆疊），代表移植碼有兩處
  實際 bug，應照上文修補，不能因 summary 說全過而忽略。
- 另一處時間軸矛盾：L148 的失敗時間戳 19:51:52 早於 L304 `Started game test server`（19:52:13）與
  L310 `154 tests are now running!`（19:52:17），L300 的失敗（19:53:07）則落在批次執行期間；
  這支持「這些失敗來自不同於（或早於）正式批次流程的執行」，與上述「非 required 集合」的解讀一致。

## 不確定之處

- 兩筆失敗記錄確切由哪個執行路徑觸發（required 批次外的 smoke test？先前殘留輸出？）日誌未直接說明，
  只能由 gameTestClasses 清單與批次總數間接推論。
- L320–344 進度條中的 `_` 字元語義（成功／失敗／進行中）無法自日誌本體確認；最終 L378 進度條全為 `+`。
- 期望半徑 2.0 的換算方式（bubbleSize 還是 floor(size)+4 的半徑）需看 OxygenBubbleGameTests.java:88
  的實際斷言與移植版半徑公式才能完全確定，日誌只給出 4.0 未變的事實。