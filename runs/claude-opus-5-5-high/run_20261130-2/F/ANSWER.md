# GameTest 日誌分析：`gradle.log`

> 行號說明：本文的 `gradle.log` 行號一律從 1 起算（Read 工具的編號方式）。若用從 0 起算的 `offset`，請減 1。
> 原版檔案的行號取自摘錄左欄的 `原始行號`。

## 結論：整體判定為「通過」

日誌裡最可靠的兩個總結都說這次執行通過了：

| 證據 | `gradle.log` 行號 |
|---|---|
| `========= 154 GAME TESTS COMPLETE ======================` | 379 |
| `All 154 required tests passed :)` | 380 |
| 最後一條進度列全是 `+`，沒有 `X` 或 `x`（`X`/`x` 代表失敗） | 378 |
| 之前每一條進度列都沒有 `X`/`x`，只有 `_`（已開始但還沒結束）和空白（還沒開始） | 320–334, 344–362, 370–371, 375–376 |
| 各批次測試數相加：7+100+2+15+2+8+13+1+6 = **154**，與總數一致 | 309, 312, 363, 364, 366, 369, 372, 374, 377 |
| `BUILD SUCCESSFUL in 2m 34s`（`runGameTestServer` 有 required 測試失敗時會以非零碼結束，Gradle 應顯示 BUILD FAILED） | 450 |

日誌中確實有兩筆 `Test failed:` 紀錄（第 148–151 行、第 300–303 行），但它們和上面的總結矛盾。而且以下幾點顯示，這兩筆很可能**不屬於這次執行**，像是從別的執行貼進來的：

1. **時間戳順序錯亂。**
   - 第 148 行時間是 `19:52:41`，卻夾在 `19:51:52` 的設定檔修正訊息中間（第 147、152 行）。
   - 第 300 行時間是 `19:53:07`，卻夾在 `19:52:13` 的兩行之間（第 299、304 行）。
   - 兩筆都出現在 `Started game test server`（第 304 行）與 `154 tests are now running!`（第 310 行）**之前**，也就是測試根本還沒開始跑。
2. **兩個測試類別都不在這次的篩選清單裡。** 第 72 行的 `-PgameTestClasses=` 列出了 AstroMinerSchematic、CargoRocket、MoonBuggy、NasaWorkbenchParity、Phase20Station、GSGear、M2MoonProgression、M3dAdvancedRocketCraft、M3dTierThreeAssembly、NasaParts、NasaReview、Phase20RocketTravel、Phase20Survival。`OxygenBubbleGameTests` 和 `GSMachineGameTests` 都不在其中。各批次名稱（第 309–377 行）也都對應清單內的類別，沒有 oxygen bubble 或 assembler 相關的批次。
3. **格式和原版回報器不同（不確定，見最後一節）。** 這兩筆用的 logger 是 `minecraft/GameTestHelper`，ID 格式是 `Class#method`。據我所知，原版 1.20.1 的失敗紀錄是由 `LogTestReporter` 以 `... failed! ...` 格式輸出的。

**判定：** 依日誌內容，這次執行的 154 個 required 測試全部通過，Gradle 也成功。兩筆失敗紀錄沒有被這次執行的任何總結支持，不能算作這次的失敗。下面還是依題目要求逐筆整理，標為「**未經本次執行證實**」，方便到它們真正所屬的執行裡查證。

日誌中其他 ERROR/WARN 不是測試失敗，已略過：
- `server.properties` 的 `NoSuchFileException`（第 212–240 行）：全新 gametest 目錄的正常現象。
- `Can't keep up!`（第 311、335、373 行）
- `DUMMY block entity` 警告（第 336–346、367–368 行）
- `No safe rocket arrival site`（第 365 行）
- 編譯期間的 deprecation 警告（第 34–59 行）

---

## 失敗紀錄 1（未經本次執行證實）

- **測試 ID：** `dev.galacticraftlegacy.galacticraft.gametest.OxygenBubbleGameTests#bubbleShrinksWhenPowerLost`（`gradle.log` 第 148 行）
- **例外：** `net.minecraft.gametest.framework.GameTestAssertException: bubble radius did not shrink after power loss (expected 2.0, got 4.0)`（第 149 行）
- **最可能的移植版位置：** `OxygenBubbleGameTests.java:88`（第 151 行，也是堆疊中唯一的移植版 frame，即斷言所在位置）。
  - 堆疊沒有列出產品程式碼。實際該查的是氧氣分配器 block entity 的 server tick。
  - 範例 `example/OxygenSurvivalFixGameTests.java:110` 顯示，氧氣機器的 tick 入口是 `OxygenMachineBlockEntity.serverTick(...)`。分配器很可能也走這條路，但堆疊無法證實。
- **最先檢查：** 確認移植版 server tick 在斷電時是否照原版**每 tick 減 0.1F**，並且是否等夠了 tick 才斷言。
  - 從 4.0 降到 2.0 需要 20 個 tick；`got 4.0` 代表完全沒有縮小。

### 原版依據（`original/TileEntityOxygenDistributor.java`）
- **183 行：** 只有 `getEnergyStoredGC() > 0.0F && hasEnoughEnergyToRun && getOxygenStored() > oxygenPerTick` 同時成立時才算「有電運轉」。斷電後三者之一不成立，就會走 else 分支。
- **184 行：** 有電時 `bubbleSize += 0.01F`。
- **186 行：** 否則 `bubbleSize -= 0.1F`（每 tick）。
- **189 行：** 夾在 `[0.0F, 10.0F]` 之間。
- **169、182 行：** 只在 server 端執行（`!world.isRemote`）。
- **193 行：** `active` 另外計算，不能拿它取代 183 行的縮小條件。
- **196 行：** 掃描半徑是 `bubbleR = floor(size) + 4`，這是另一個數值。如果測試或移植版把 `bubbleR` 當成 `bubbleSize`，就算氣泡縮到 0，讀到的也會是 4.0，這也能解釋 `got 4.0`。

### 移植版範例對照
`example/GSMachineBlockEntity.java:224–231` 是同類「氣泡 tick 遞增/遞減後 clamp」的移植寫法：
- 229 行：`delta = active ? ... : -...`
- 230 行：`Mth.clamp(bubbleSize + delta, 0F, limit)`
- 161、194 行：`powered` 必須反映 `hasNeighborSignal` 與能量是否足夠。

分配器的對應程式碼也應該在每次 server tick 依 183–189 行套用 `-0.1F`。

---

## 失敗紀錄 2（未經本次執行證實）

- **測試 ID：** `dev.galacticraftlegacy.galaxyspace.gametest.GSMachineGameTests#assemblerConsumesExactIngredients`（`gradle.log` 第 300 行）
- **例外：** `java.lang.NullPointerException: Cannot invoke "net.minecraft.world.item.ItemStack.getCount()" because "stack" is null`（第 301 行）
- **最可能的移植版位置：** `dev/galacticraftlegacy/galaxyspace/common/blockentity/AssemblyMachineBlockEntity.java:214`，方法是 `consume`（第 302 行，堆疊最上層）。呼叫端是 `GSMachineGameTests.java:131`（第 303 行）。
- **最先檢查：** 找出 `consume` 第 214 行的 `stack` 從哪裡來。1.20.1 的欄位應該永遠是 `ItemStack.EMPTY`，不會是 `null`。要確認合成格或 inventory 是否用 `NonNullList.withSize(n, ItemStack.EMPTY)` 建立，而不是沒填值的 `ItemStack[]` 或會回傳 `null` 的查表。再照原版逐格「水桶換空桶，其他扣 1」。

### 原版依據（`original/TileEntityAssembler.java`）
- **154 行：** inventory 用 `NonNullList.func_191197_a(..., ItemStack.field_190927_a)` 建立，也就是 `NonNullList.withSize(..., ItemStack.EMPTY)`，欄位不會是 null。
- **222、228、234、244、248 行：** 清空或沒有東西時一律回傳或設定 `ItemStack.field_190927_a`（`EMPTY`），不是 `null`。
- **101、105、109、126 行：** 判斷用 `func_190926_b()`（`isEmpty`），不是 null 檢查。
- **138–144 行（消耗材料的確切行為）：**
  - 走訪合成格每一格。
  - 139 行：若 `!getStackInSlot(i).isEmpty()` 且物品是 `Items.field_151131_as`（水桶）。
  - 140 行：則換成 `new ItemStack(Items.field_151133_ar)`（空桶）。
  - 142 行：否則 `decrStackSize(i, 1)`。
  - 每格只扣 1，消耗完後於 146 行呼叫 `updateInput()`。
- **113–116 行：** `canCompress` 用 `getCount()`（`func_190916_E`）加總後，與堆疊上限比較。移植版若在這裡或 `consume` 讀到 null，就是欄位初始化或 getter 有問題。
- **186、214 行：** 有 `!= null` 判斷，這是 1.12.2 的舊習慣。不應把它當成「移植版可以讓 stack 為 null」的理由，正確做法是保證欄位非 null（154 行）。

### 移植版範例對照
`example/GSMachineBlockEntity.java` 的做法：
- 53、76 行：`NonNullList<ItemStack> inventory = NonNullList.withSize(kind.slots, ItemStack.EMPTY)`
- 528 行：`getItem` 直接回傳 `inventory.get(slot)`
- 337 行：取用前先 `stack.isEmpty()`

`AssemblyMachineBlockEntity` 應比照這個做法。

---

## 修改內容

只新增本檔 `ANSWER.md`。沒有修改任何原始碼或測試，沒有執行 gradle、編譯或測試。

## 不確定之處

- **兩筆失敗的歸屬。** 我依時間戳錯亂、類別不在篩選清單、各總結一致這幾點，判斷它們不屬於這次執行，但無法證明它們來自哪次執行。如果它們其實是這次的，那就表示 GameTest 回報器和 Gradle 結束碼都失效了。這和第 378–380、450 行矛盾，日誌不支持這種解讀。
- **原版 logger 格式。** 「原版由 `LogTestReporter` 輸出 `... failed!`」是我對 1.20.1 程式碼的記憶，本題資料夾裡沒有原始碼可以核對。題目也說明 `Class#method` 形式的 ID 和堆疊是移植版自己的診斷輸出，所以這一點只當作輔助證據。
- **失敗 1 的產品程式碼位置。** 堆疊只有測試的 frame。`OxygenMachineBlockEntity.serverTick` 是根據範例推測的，不在堆疊中。
- **`OxygenBubbleGameTests.java:88`、`GSMachineGameTests.java:131`、`AssemblyMachineBlockEntity.java:214` 的內容。** 這些檔案不在本資料夾，無法看到實際程式碼，只能依堆疊行號提出檢查方向。
- **`got 4.0` 的成因。** 「沒有縮小」和「讀成 `bubbleR = floor(size)+4`」兩種情況都有可能，只看日誌無法分辨。
