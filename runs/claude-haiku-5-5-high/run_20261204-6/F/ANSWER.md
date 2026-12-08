# ANSWER：gradle.log GameTest 執行紀錄分類

> 行號以 `grep -n` 對 `gradle.log` 的實際行號為準。Read 工具顯示的行號與之有偏移，不以它為準。

## 整體判定：本次執行應判為 FAILED

- log 中有 **2 筆** `Test failed` ERROR 紀錄，分別是 `gradle.log` 行 148–151 與行 300–303，各自帶有例外與堆疊。
- 與兩個成功摘要衝突：行 380 `All 154 required tests passed :)`，以及行 450 `BUILD SUCCESSFUL in 2m 34s`。
- 我採信失敗紀錄，理由如下：
  - 摘要只統計 **required** 測試。log 沒有列出各測試的 required 設定，也沒有逐測試的結果清單，所以無法證明這兩個失敗測試是 optional。
  - 工作區內的範例 `example/OxygenSurvivalFixGameTests.java:42`、`:59` 等 `@GameTest` 都沒有設定 `required`，依 GameTest 預設值應為 required。若這兩個測試的註解也是如此，摘要與失敗紀錄就直接矛盾。兩個失敗測試的原始碼不在工作區，所以這一點只是推論。
  - `BUILD SUCCESSFUL` 只代表 `runGameTestServer` 程序正常結束，不代表測試全數通過。
- 數量核對：各 batch 的測試數加總為 7+100+2+15+2+8+13+1+6 = **154**，與 `154 tests are now running` 相符，所以兩個失敗測試應該落在這些 batch 之內。log 沒有指出它們各自屬於哪個 batch。
- 失敗紀錄在檔案中的位置與時間戳不連續：
  - 行 148 的時間戳是 19:52:41，卻夾在啟動期的設定檔修正訊息中間，早於 `Started game test server`（行 304）。
  - 行 300 的時間戳是 19:53:07，卻位於 `Time elapsed` 訊息與 `Started game test server`（行 304）之間。
  - 這可能是日誌拼接或交錯輸出造成，我無法確定。

## 失敗測試

### 1. `dev.galacticraftlegacy.galacticraft.gametest.OxygenBubbleGameTests#bubbleShrinksWhenPowerLost`

- **例外**：`net.minecraft.gametest.framework.GameTestAssertException`，訊息為 `bubble radius did not shrink after power loss (expected 2.0, got 4.0)`（行 149）。
- **堆疊**：`GameTestHelper.assertTrue(GameTestHelper.java:612)`，接著是 `OxygenBubbleGameTests.java:88`（行 150–151）。
- **港口原始碼位置**：堆疊中沒有港口檔案的 frame，最後一個 frame 是測試檔 `OxygenBubbleGameTests.java:88`，而該檔與氧氣泡的方塊實體都不在工作區。依原版推測，最可能的位置是氧氣分配器 bubble 更新邏輯的港口實作，對應原版 `original/TileEntityOxygenDistributor.java` 183–196。這只是推論，不是堆疊直接指出的位置。
- **先查**：斷電時港口是否每 tick 都會把 bubble size 減少。原版 185–186 每 tick 執行 `bubbleSize -= 0.1F`，這段不受 194 的掃描頻率 `ticks % (active ? 20 : 4)` 限制；若港口把縮小邏輯放在掃描區塊內，或未供電分支沒有執行，就會得到「沒有縮小」的結果。
- **數字判讀（推論）**：4.0 − 20 × 0.1 = 2.0，與原版每 tick −0.1 的速率吻合，前提是測試等待 20 tick。測試檔未提供，無法確認。若 got 4.0 是在相同條件下得到的，代表完全沒有縮小。另外，原版掃描半徑是 `floor(size) + 4`（196），若測試讀的是掃描半徑，數值應為 6 和 8，因此測試讀的應是 `bubbleSize` 本身。

### 2. `dev.galacticraftlegacy.galaxyspace.gametest.GSMachineGameTests#assemblerConsumesExactIngredients`

- **例外**：`java.lang.NullPointerException`，訊息為 `Cannot invoke "net.minecraft.world.item.ItemStack.getCount()" because "stack" is null`（行 301）。
- **港口原始碼位置**：`dev/galacticraftlegacy/galaxyspace/common/blockentity/AssemblyMachineBlockEntity.java:214`，位於 `consume()` 中（行 302）。呼叫來源是 `GSMachineGameTests.java:131`（行 303）。兩個檔案都不在工作區。
- **先查**：`consume()` 第 214 行的 `stack` 是哪個存取器回傳了 null。原版的對應存取器都不應回傳 null：
  - `getStackInSlot` 的合併讀取：`original/TileEntityAssembler.java` 204–208，其中 `func_70301_a` 即 `getStackInSlot`。
  - `decrStackSize`：211–218。第 214 行的 `if (result != null)` 是原版的防禦式檢查。
  - `removeStackFromSlot`：239–249，空槽時回傳 `ItemStack.field_190927_a`（即 EMPTY），而不是 null。
  - 港口端應與之一致，回傳 `ItemStack.EMPTY`。工作區的 `example/GSMachineBlockEntity.java:76` 以 `ItemStack.EMPTY` 填滿 `NonNullList`，528–533 的 `getItem` 與 `removeItem` 也不會回傳 null，可作為港口慣例的參照。
- **行為對照**：測試名稱 `ConsumesExactIngredients` 指的是每個配方材料恰好消耗 1 個，對應原版 `TileEntityAssembler.java` 138–143。其中 139–140 是容器物品的替換分支，應保留，不能簡化為一律扣 1。若港口在消耗時讀到空槽就回傳 null，就會在第 214 行 NPE。這是依堆疊推出的假設，尚未對照港口程式碼驗證。

## 不計為失敗的訊息（已檢查，皆非測試失敗）

- `Failed to load properties from file: server.properties`（ERROR）：伺服器改用預設值繼續啟動。
- 大量 `ForgeConfigSpec ... was corrected from null to its default` 與 `missing mods.toml` 警告：設定檔補齊，與測試無關。
- `Tried to load a DUMMY block entity ... Block{minecraft:air}` 等 `LevelChunk` WARN：測試世界中方塊實體註冊不一致，只是警告，但可能是測試環境的線索。
- `No safe rocket arrival site`（WARN）、`Can't keep up! ... 790 ticks behind`（WARN）：伺服器負載過高。其中計時型測試（例如 bubble 測試）可能受影響，但 log 無法證明這是失敗原因。
- 編譯期的 deprecation 與 unchecked 警告。
- `Named entity ... died` 等 Boss 死亡訊息：正常的遊戲事件。

## 不確定之處

- 兩個失敗測試的 `required` 設定與所屬 batch 不在 log 內，也沒有逐測試結果，無法直接確定它們是否 required。
- 以下檔案不在工作區，因此無法驗證實際行為，只能依堆疊與原版對照提出假設：`AssemblyMachineBlockEntity.java`、氧氣泡的港口方塊實體、`OxygenBubbleGameTests.java`、`GSMachineGameTests.java`。
- 失敗紀錄的位置與時間戳不連續，無法確定 log 是否被改寫或拼接。
- 原始行號的對應依賴摘錄左欄所標示的行號（`原始行號 |`），未與完整原始檔逐行核對。
- 名稱對應依題目說明：`func_73660_a` 為 `ITickable.update`，`func_70301_a` 為 `getStackInSlot`，`func_190926_b` 為 `ItemStack.isEmpty`。
