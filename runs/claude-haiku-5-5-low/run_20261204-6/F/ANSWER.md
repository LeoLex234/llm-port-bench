# GameTest 執行紀錄分析（gradle.log）

## 結論

log 中有 **2 筆** `Test failed` 紀錄（line 148、line 300）。但 log 的總結是 `All 154 required tests passed :)` 且 `BUILD SUCCESSFUL`（line 380、450）。兩者互相矛盾，所以**整體結論是無法確定，不能判為通過**：

- 只看失敗紀錄：本次 run 有 2 個測試失敗。
- 只看總結：154 個測試全部通過。
- 從 log 內部來看，兩筆失敗紀錄有以下疑點，使它們的可信度存疑：
  1. **測試類別不在本次執行的過濾清單內。** `-PgameTestClasses=...`（line 72）列出的類別沒有 `OxygenBubbleGameTests`，也沒有 `GSMachineGameTests`。
  2. **時間順序不合理。** line 148 的失敗紀錄時間是 19:52:41，但它夾在 19:51:52 的設定檔警告之間；`defaultBatch:1` 要到 19:52:43 才開始（line 312）。line 300 的失敗紀錄時間是 19:53:07，卻排在 `Started game test server`（line 304，19:52:13）之前，順序也錯。
  3. **堆疊指向的檔案不在本次 port 的程式範圍內。** `AssemblyMachineBlockEntity.java` 在本次 log 的 `GSMachineBlockEntity` 之外，沒有對應的原始碼可核對。

因此建議先確認這兩個測試 ID 是否真的被註冊進本次執行的 batch，再決定是否修正程式。

## 失敗紀錄

### 1. `dev.galacticraftlegacy.galacticraft.gametest.OxygenBubbleGameTests#bubbleShrinksWhenPowerLost`

- **例外型別與訊息：** `net.minecraft.gametest.framework.GameTestAssertException: bubble radius did not shrink after power loss (expected 2.0, got 4.0)`（line 148–149）
- **最可能負責的 port 位置：** 測試本身在 `OxygenBubbleGameTests.java:88`，但該檔不在工作資料夾中，無法檢查。泡泡半徑的更新邏輯應該對應氧氣分配器（oxygen distributor）的 server tick。
- **應先檢查什麼：** 確認失去電力後，泡泡是否真的每 tick 減少。原版依據如下：
  - `TileEntityOxygenDistributor.java` 183–187 行：只有在「有電、足以運轉、氧氣足夠」時才 `bubbleSize += 0.01F`，否則走 `else` 分支 `bubbleSize -= 0.1F`（原始行號 185–187）。
  - 原版 189 行把半徑夾在 `[0.0, 10.0]`。
  - 所以斷電後應每 tick 減 0.1。若 port 沒有減少，或測試的 tick 數不足以讓半徑從 4 降到 2，就需要區分是程式錯誤還是測試時間不夠。
- **補充：** `example/GSMachineBlockEntity.java` 的泡泡邏輯（228–231 行）用的是 galaxyspace 機器的數值（護盾 `-0.5F`、輻射穩定器 `-0.05F`），與氧氣分配器的 `-0.1F` 不同，兩者不能直接套用。

### 2. `dev.galacticraftlegacy.galaxyspace.gametest.GSMachineGameTests#assemblerConsumesExactIngredients`

- **例外型別與訊息：** `java.lang.NullPointerException: Cannot invoke "net.minecraft.world.item.ItemStack.getCount()" because "stack" is null`（line 300–301）
- **最可能負責的 port 位置：** `dev/galacticraftlegacy/galaxyspace/common/blockentity/AssemblyMachineBlockEntity.java:214`，呼叫端為 `GSMachineGameTests.java:131`。
- **應先檢查什麼：** `GSMachineBlockEntity.getItem()`（`example/GSMachineBlockEntity.java` 528 行）回傳的是 `NonNullList` 內的元素，永遠不會是 `null`，所以 `null` 必定來自 `AssemblyMachineBlockEntity` 內另一條路徑。原版 `TileEntityAssembler.java` 的對應處理如下：
  - 204–208 行：`func_70301_a` 在矩陣槽位時回傳 `testCraftMatrix` 的值，原版 186 行還特別檢查 `!= null`，表示原版也預期可能遇到 `null`。
  - 213–217 行：`func_70298_a` 回傳值先判斷 `!= null` 才呼叫 `updateInput()`。
  - 所以 port 應該像 `GSMachineBlockEntity` 一樣回傳 `ItemStack.EMPTY`，而不是 `null`。
- **補充：** 這筆紀錄的時間順序也有問題（見上文），因此即使堆疊指向的程式碼確實有問題，也要先確認這個測試真的在本次執行中跑過。

## 其他紀錄（非失敗，已忽略）

- `Tried to load a DUMMY block entity ... but found not block entity block Block{minecraft:air}`：區塊載入時的警告，不是測試失敗。
- `Can't keep up! Is the server overloaded?`：效能警告。
- Forge 設定檔「Incorrect key ... corrected」與 `server.properties` 不存在：啟動期的警告，與測試無關。
- 編譯器的 `[removal]` 與 deprecation 警告：與測試無關。

## 不確定之處

- 無法確認兩筆失敗紀錄是否為真實的測試執行結果；總結行與失敗紀錄互相矛盾。
- `OxygenBubbleGameTests.java`、`AssemblyMachineBlockEntity.java`、`GSMachineGameTests.java` 都不在工作資料夾中，因此無法核對原始碼；上述行號只能依堆疊資訊推定。
- 原版 `TileEntityAssembler.java` 的 consume 流程只摘錄了部分行號，無法完整對應 port 的 `consume()`。
- 未執行 gradle、未編譯、未跑測試（依題目要求）。
