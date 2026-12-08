# ANSWER.md — `gradle.log` GameTest 失敗判讀

範圍：只寫本檔案（未修改任何程式、未執行 gradle/java）。所有結論來自 `gradle.log`、`original/`（1.12.2 原版摘錄，引用左欄「原始行號」）與 `example/`（移植版對照範例）。`gradle.log` 行號為 1-based。

## 0. 記錄結構（先分清兩次呼叫）

- 第 1–71 行：`gradlew ... :galaxyspace:classes`，只編譯，第 70 行 `BUILD SUCCESSFUL in 42s`，與測試無關。
- 第 72 行起：`gradlew ... :galaxyspace:runGameTestServer`，才是 GameTest run；第 124、139 行 `--launchTarget forgegametestserveruserdev`，第 207–209 行標明 `DEDICATED_SERVER`（獨立伺服器，沒有客戶端 tick）。
- 第 450 行 `BUILD SUCCESSFUL in 2m 34s`。

## 1. 失敗清單（共 2 筆，皆為 `[Server thread/ERROR] [minecraft/GameTestHelper]: Test failed:`）

### 失敗 1 — 氧氣泡斷言失敗

| 項目 | 內容 |
| --- | --- |
| Test id | `dev.galacticraftlegacy.galacticraft.gametest.OxygenBubbleGameTests#bubbleShrinksWhenPowerLost` |
| 例外 | `net.minecraft.gametest.framework.GameTestAssertException` |
| 訊息 | `bubble radius did not shrink after power loss (expected 2.0, got 4.0)` |
| 記錄位置 | `gradle.log:148`（ERROR）、`:149`（例外）、`:150-151`（堆疊） |
| 堆疊 | `GameTestHelper.assertTrue(GameTestHelper.java:612)` ← `OxygenBubbleGameTests.bubbleShrinksWhenPowerLost(OxygenBubbleGameTests.java:88)` |
| 時間戳 | 19:52:41（落在 `astro_miner_schematic:1` 與 `defaultBatch:1` 之間的執行窗口） |

**最可能的負責檔案/行號（依堆疊）**：堆疊裡**沒有任何產品碼框架**，只有原版 `GameTestHelper.java:612` 與測試檔本身 `dev/galacticraftlegacy/galacticraft/gametest/OxygenBubbleGameTests.java:88`（斷言點，非成因）。因此成因須由原版行為推定：氧氣分配器方塊實體的**伺服器 tick**（`func_73660_a` = `ITickable.update` 的移植版）。

**原版依據（`original/TileEntityOxygenDistributor.java`）**：

- `原始行號 168-190`：`func_73660_a()` 的氣泡大小更新。第 `183` 行條件 `getEnergyStoredGC() > 0.0F && hasEnoughEnergyToRun && getOxygenStored() > oxygenPerTick` → 第 `184` 行 `bubbleSize += 0.01F`；否則第 `186` 行 `bubbleSize -= 0.1F`；第 `189` 行 `Math.min(Math.max(bubbleSize, 0.0F), 10.0F)` 夾限。
- `原始行號 169、182、192`：三段都包在 `!world.isRemote`（移植版 = `!level.isClientSide`）守衛裡，即**只在伺服器端**更新。
- `原始行號 193-197`：`active = bubbleSize >= 1.0F && ...`，掃描半徑 `bubbleR = MathHelper.floor(bubbleSize) + 4`（第 `196` 行）。

**移植版對照（`example/`）**：`example/GSMachineBlockEntity.java:127-129`（`tick()` → `tickServer()`，伺服器 tick 進入點）、`:159-171`（註明 `TileBaseElectricBlock:55-87`：先檢查並扣除能量，再做 processing tick）、`:224-233`（`bubbleSize` 的 `active ? 加 : 減` + `Mth.clamp` + `setChanged` 正確模式）。

**先查什麼（一句話）**：先看 `OxygenBubbleGameTests.java:88` 斷言讀的是哪個量，再確認移植版氧氣泡方塊實體的伺服器 tick 在斷電後是否真的走到「否則」分支（原版 `原始行號 186` 的 `-0.1F`）——`got 4.0` 看起來就是初始值完全沒變，代表要嘛斷電分支沒執行、要嘛整段氣泡邏輯被放到 client-only 路徑或 `isClientSide` 守衛寫反（原版 `原始行號 169/182/192` 是 `!isRemote`）。

**附加檢查點（不要動斷言）**：若斷言讀的是原版 `原始行號 196` 的 `floor(bubbleSize) + 4`，該公式最小值就是 4，`4.0` 也可能是「已縮到 0 但讀錯量」；無論哪種，修正都應放在移植版的 tick（原版 `原始行號 183-189`），**禁止放寬 `OxygenBubbleGameTests.java:88` 的斷言**。

### 失敗 2 — 組裝機消耗材料時 NPE

| 項目 | 內容 |
| --- | --- |
| Test id | `dev.galacticraftlegacy.galaxyspace.gametest.GSMachineGameTests#assemblerConsumesExactIngredients` |
| 例外 | `java.lang.NullPointerException` |
| 訊息 | `Cannot invoke "net.minecraft.world.item.ItemStack.getCount()" because "stack" is null` |
| 記錄位置 | `gradle.log:300`（ERROR）、`:301`（例外）、`:302-303`（堆疊） |
| 堆疊 | `dev.galacticraftlegacy.galaxyspace.common.blockentity.AssemblyMachineBlockEntity.consume(AssemblyMachineBlockEntity.java:214)` ← `GSMachineGameTests.assemblerConsumesExactIngredients(GSMachineGameTests.java:131)` |
| 時間戳 | 19:53:07（落在 `defaultBatch:1`（19:52:43，`gradle.log:312`）與 `defaultBatch:2`（19:53:16，`gradle.log:363`）之間） |

**最可能的負責檔案/行號（依堆疊）**：`galaxyspace/src/main/java/dev/galacticraftlegacy/galaxyspace/common/blockentity/AssemblyMachineBlockEntity.java:214`，方法 `consume(...)`；測試呼叫點 `GSMachineGameTests.java:131`。

**原版依據（`original/TileEntityAssembler.java`）**：

- `原始行號 204-208`：`func_70301_a(int)`（＝`getStackInSlot`）在 `par1 >= getInventory().size()` 時轉調 `testCraftMatrix.func_70301_a(...)`，否則回傳 inventory 格位——這條路徑在 1.12.2 可能回傳 null。
- `原始行號 186`：`writeToNBT` 對 matrix 格先判 `if (this.testCraftMatrix.func_70301_a(var5) != null)`，原版已知它可能為 null。
- `原始行號 138-144`：`compressIntoSlot` 消耗材料前，逐格先判 `!testCraftMatrix.func_70301_a(i).func_190926_b()`（`isEmpty`）才呼叫 `func_70298_a(i, 1)` 扣 1 個。
- `原始行號 219-220`：`func_70298_a`（移除堆疊）先判 `!getInventory().get(par1).func_190926_b()` 才呼叫 `func_190916_E()`（`getCount`）——原版在 `getCount()` 前一律有 `isEmpty()` 防護。
- `原始行號 364-366`：`isItemCompressorInput` 也是先 `func_70301_a(id + 3)` 再判 `func_190926_b()`。

**移植版對照（`example/`）**：`example/GSMachineBlockEntity.java:76` 用 `NonNullList.withSize(kind.slots, ItemStack.EMPTY)` 初始化庫存；1.20.1 的 `getItem/getStackInSlot` 對合法格位回傳 `ItemStack.EMPTY` 而**不是 null**，所以 `stack == null` 代表讀到了「非容器格位」的來源。

**先查什麼（一句話）**：看 `AssemblyMachineBlockEntity.java:214` 上方那個 `stack` 的來源（哪一個配方輸入格／原始 list／是否可能越界或來自未初始化的合成矩陣），並照原版補上 `isEmpty()`（`原始行號 138-144`、`原始行號 219-220`）與 null 防護（`原始行號 186`）、格位以 `ItemStack.EMPTY` 初始化（`example/GSMachineBlockEntity.java:76`），**不要放寬 `GSMachineGameTests.java:131` 的斷言**。

## 2. 失敗記錄 vs. 摘要：分歧在哪、記錄支持什麼

- GameTest 摘要（`gradle.log:379-381`）：`========= 154 GAME TESTS COMPLETE ==========`、`All 154 required tests passed :)`；Gradle 摘要（`gradle.log:450`）：`BUILD SUCCESSFUL`。
- 但同一份主控台有兩筆 `GameTestHelper` 的 `Test failed:` ERROR（`gradle.log:148`、`gradle.log:300`），各自帶真實例外與堆疊（其一直指移植版 `AssemblyMachineBlockEntity.java:214`）。這不是警告也不是噪音：**兩筆都是貨真價實的測試失敗記錄**。
- 記錄支持的解釋：這次 run 的「required」集合由 `-PgameTestClasses`（`gradle.log:72`）指定的 13 個類別構成，其中**不包含** `OxygenBubbleGameTests`，也**不包含** `GSMachineGameTests`；實際跑的批次總數 7+100+2+15+2+8+13+1+6 = **154**（`gradle.log:309、312、363、364、366、369、372、374、377`），與 `154 tests are now running!`（`gradle.log:310`）及摘要數字一致。也就是說：綠色的「154 全過」只涵蓋被選為 required 的測試，兩個失敗類別落在計數之外，所以閘門（BUILD SUCCESSFUL / exit code）仍然放行。
- 因此**整體判定：這趟 run 應視為「未通過／不乾淨」**。以移植品質而言有 2 個真實回歸待修；`BUILD SUCCESSFUL` 與 `All 154 required tests passed :)` 只在「被選取的 required 測試」這個狹義範圍成立，不能用來宣稱移植正確。
- 必須誠實標註的限制：失敗 2 的時間戳（19:53:07）落在 `defaultBatch:1` 的執行窗口內，而 `defaultBatch` 通常收未標 batch 的測試；單憑 log 無法完全確定「未被 required 計數」的機制（可能是 filter 只影響 required 計數與回報，也可能是失敗被外層包住而測試實例仍回報成功，或該 ERROR 是交錯進主控台的舊記錄）。要定案請查 `-PfullRegressionEvidenceDir`（`gradle.log:72`）的 evidence 檔與 `regressionReporter` 任務（`gradle.log:116-119`），或把這兩個類別明確加進 `-PgameTestClasses` 重跑。
- 另注意 log **不是時間順序**：`gradle.log:148`（19:52:41）夾在 19:51:52–53 的 WARN 之間，`gradle.log:300`（19:53:07）後面接的是 19:52:13 的 `Started game test server`（`gradle.log:304`）。所以「BUILD SUCCESSFUL 在最後」不能當作沒有失敗的依據，逐行順序讀會漏掉這兩筆。

## 3. 不是失敗、但容易被誤判的噪音

- `gradle.log:212-240`：`[main/ERROR] [minecraft/Settings]: Failed to load properties from file: server.properties` + `NoSuchFileException`。獨立伺服器在新鮮 game dir 首次啟動缺檔的啟動噪音，不屬於任何測試。
- `gradle.log:336-346、367-368`：`Tried to load a DUMMY block entity ... but found not block entity block`（含 `gradle.log:342` 的 `galaxyspace:io_floor` 不符）。WARN 等級，來自重用 `-PfullRegressionGameDir`（`gradle.log:72`）world 的殘留 NBT；若重跑仍出現，建議改用乾淨的 game dir 再判讀。
- `gradle.log:311、335、373`：`Can't keep up!`（含 39512ms 落後）效能警告，不影響判定，但會拉長 tick 間距——若氧氣泡測試對 tick 數敏感，這是次要變因。
- `gradle.log:34-59`：7 個編譯警告（`ItemBlockRenderTypes.setRenderLayer`、`ResourceLocation` 建構函數等 deprecation），與失敗無關。

## 4. 建議修改（本題僅出範圍，未套用）

1. `AssemblyMachineBlockEntity.java:214`：在 `consume(...)` 取得格位後先做 `stack != null && !stack.isEmpty()`（對照原版 `原始行號 138-144`、`原始行號 219-220`）；並確認庫存以 `ItemStack.EMPTY` 填滿（`example/GSMachineBlockEntity.java:76`），避免任何路徑回傳 null。
2. 氧氣泡方塊實體的伺服器 tick：確保斷電後走「縮小」分支並維持原版語意——`bubbleSize -= 0.1F`、夾限 0..10（`original/TileEntityOxygenDistributor.java` `原始行號 183-189`）、且只在 `!level.isClientSide` 執行（`原始行號 169/182/192`）；能量扣除順序照 `example/GSMachineBlockEntity.java:159-171` 的 `TileBaseElectricBlock:55-87` 註解。
3. 測試選擇：把 `OxygenBubbleGameTests`、`GSMachineGameTests` 納入 `-PgameTestClasses`（`gradle.log:72`），讓 required 計數能擷到這兩個回歸，避免綠色摘要掩蓋失敗。

## 5. 不確定之處

- 失敗 1 的「負責產品檔」是**推論**（log 未給產品碼框架），依原版 `TileEntityOxygenDistributor.java:168-190` 與 `example/GSMachineBlockEntity.java` 的模式推定；實際檔名需以移植版原始碼確認。
- `expected 2.0 / got 4.0` 的量測單位無法從 log 判定（`bubbleSize` 本體 vs. 原版 `原始行號 196` 的 `floor(size)+4` 半徑）；兩者都指向「斷電後沒有縮小或讀錯量」，但修正點需先看 `OxygenBubbleGameTests.java:88`。
- 兩個失敗測試為何能在不在 `-PgameTestClasses` 的情況下被執行並記錄失敗，log 資訊不足（見第 2 節）。
- 未執行 gradle/java（題目限制），因此無法用重跑驗證；所有行號引用來自 `gradle.log` 與 `original/` 摘錄左欄。
