# GameTest 執行紀錄分析（gradle.log）

## 結論摘要

log 中有兩筆 `Test failed` 紀錄，但同一份 log 的總結與 Gradle 結果都是通過：

- `[19:53:42] ... All 154 required tests passed :)`（gradle.log:380）
- `BUILD SUCCESSFUL in 2m 34s`（gradle.log:450）
- 批次數量相加為 154：7 + 102 + 15 + 2 + 8 + 13 + 1 + 6 = 154（gradle.log:309–377）

兩筆失敗紀錄與總結互相矛盾。我的判斷是：**這次 run 整體不能視為乾淨通過，也不能確定失敗；需要先對帳再採信。** 單看此 log 無法確定哪一方正確。

## 失敗紀錄（log 內所列）

### 1. `dev.galacticraftlegacy.galacticraft.gametest.OxygenBubbleGameTests#bubbleShrinksWhenPowerLost`

- 例外：`net.minecraft.gametest.framework.GameTestAssertException: bubble radius did not shrink after power loss (expected 2.0, got 4.0)`（gradle.log:148–149）
- 堆疊：`GameTestHelper.assertTrue(GameTestHelper.java:612)` → `OxygenBubbleGameTests.bubbleShrinksWhenPowerLost(OxygenBubbleGameTests.java:88)`（gradle.log:150–151）
- 最可能負責的 port 原始碼：**堆疊中沒有 port 端框架**。兩行都是測試端或 GameTest 框架。`OxygenBubbleGameTests.java` 與 port 的氧氣泡 block entity 都不在目前資料夾內，因此無法確定 port 行號。
- 首先檢查：port 端氧氣泡 tick 在失去電力時是否每 tick 縮小，且是否與原版一致。原版依據見下方。

### 2. `dev.galacticraftlegacy.galaxyspace.gametest.GSMachineGameTests#assemblerConsumesExactIngredients`

- 例外：`java.lang.NullPointerException: Cannot invoke "net.minecraft.world.item.ItemStack.getCount()" because "stack" is null`（gradle.log:300–301）
- 堆疊：`dev.galacticraftlegacy.galaxyspace.common.blockentity.AssemblyMachineBlockEntity.consume(AssemblyMachineBlockEntity.java:214)` → `GSMachineGameTests.assemblerConsumesExactIngredients(GSMachineGameTests.java:131)`（gradle.log:302–303）
- 最可能負責的 port 原始碼：**`AssemblyMachineBlockEntity.java:214`**（堆疊第一個 port 框架）。此檔不在目前資料夾內，因此無法讀取該行內容。
- 首先檢查：`consume()` 取得的 slot 物件是否可能為 `null`。原版 `getStackInSlot` 對空槽回傳的是空 ItemStack，不是 `null`，見下方。
- 注意：`example/GSMachineBlockEntity.java` 是另一個類別。其第 214 行是 GAS_BURNER 的氧氣檢查與放火邏輯，與此 NPE 無關，請勿混淆。

## 與原版的對照

以下行號皆取自 `original/` 摘錄左欄的「原始行號」。

**TileEntityAssembler.java（對應 port 的 `AssemblyMachineBlockEntity.consume`，NPE 的檢查方向）**

- `func_70301_a`（getStackInSlot）：第 204–208 行。槽位超出 inventory 範圍時回傳 `testCraftMatrix.func_70301_a(...)`；否則回傳 inventory 內的 ItemStack。這些路徑都沒有回傳 `null`。
- `func_70301_a` 的呼叫端一律先以 `func_190926_b()`（isEmpty）判斷空槽：第 101、105、126、139、177、219 行。這表示原版預期空槽是「空 ItemStack」，不是 `null`。
- 第 138–143 行：原版 `compressIntoSlot` 會逐一走過 `testCraftMatrix` 的每個槽。非空且為特定物品時換成另一物品（第 139–140 行）；其餘情況呼叫 `func_70298_a(i, 1)` 減一（第 142 行）。port 的 `consume()` 應該用同樣的方式走過所有槽，並且對空槽不做 `getCount()`。
- 第 186 行：原版 `func_189515_b`（writeNBT）對 matrix 槽做了 `!= null` 判斷，這代表原版程式碼也保守地考慮過 `null`。但這是存檔路徑，不是 `getStackInSlot` 的契約。

**TileEntityOxygenDistributor.java（對應失敗 1 的氧氣泡）**

- 第 183 行：只有在有電、`hasEnoughEnergyToRun` 為真、且氧氣足夠時，泡泡才會增長。
- 第 186 行：否則 `bubbleSize -= 0.1F`，每 tick 縮小 0.1。
- 第 189 行：泡泡尺寸被夾在 `[0.0F, 10.0F]`。
- 第 194 行：`ticks % (active ? 20 : 4)` 決定掃描頻率。失去電力後頻率改為每 4 tick。
- 第 196 行：`bubbleR = floor(size) + 4`。測試以「半徑」斷言，應對照 port 端的半徑公式，而不是只看 `bubbleSize`。
- 首先檢查：失去電力後 port 端是否確實進入「縮小」分支，以及縮小量是否與第 186 行一致。

## 不確定之處

1. **兩個失敗的測試類別不在本次 run 的過濾清單中。** `-PgameTestClasses=...`（gradle.log:72）沒有 `OxygenBubbleGameTests` 與 `GSMachineGameTests`。不過 `defaultBatch:1`（100 個測試，未列名）可能包含它們，所以這不能單獨證明失敗紀錄是假的。
2. **log 的時間戳不單調。** 失敗 1 的時間為 19:52:41（gradle.log:148），早於其前後的 `Started game test server` 與批次紀錄；失敗 2 為 19:53:07（gradle.log:300），卻出現在 19:52:13 的 `Started game test server`（gradle.log:304）之前。這種順序代表這兩段可能是被插入或來自其他執行，不能當成正常的執行順序。
3. **批次中沒有任何測試被列為 failed。** 正常的 GameTest 失敗通常會在批次摘要中出現，這裡沒有。
4. **無法讀取 port 原始碼。** `AssemblyMachineBlockEntity.java`、氧氣泡的 port 類別與 `OxygenBubbleGameTests.java` 都不在目前資料夾，行號與內容只能依 stack trace 推定。
5. **原始 run 的證據資料夾不在本題範圍內。** log 指向 `<ARCHIVE>\test-runs\station-cargo-nasa-focus\evidence`，要確認對帳，需要檢查該處的 GameTest 報告，但本題禁止讀取它。

## 建議的首要檢查

- **`OxygenBubbleGameTests#bubbleShrinksWhenPowerLost`**：確認該測試是否真的在本次 run 執行。若是，檢查 port 的氧氣泡在失電時是否縮小，對照 TileEntityOxygenDistributor.java:183–189。
- **`GSMachineGameTests#assemblerConsumesExactIngredients`**：檢查 `AssemblyMachineBlockEntity.java:214` 的 `getStackInSlot` 回傳值，對照 TileEntityAssembler.java:204–208 與 138–143。
- **整體**：先確認 `All 154 required tests passed` 與兩筆 `Test failed` 哪一個來自本次 run，再決定是否重跑。
