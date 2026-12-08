# GameTest 執行日誌 Triage（gradle.log）

行號約定：以下 `gradle.log:N` 一律為 **1-based**（編輯器行號）。本機 `read_file` 回傳 0-based offset，故相減 1 即為該工具的行號（例：下方 `gradle.log:148` = runner offset 147）。

---

## 1. 失敗的測試（共 2 筆失敗記錄）

### (A) `dev.galacticraftlegacy.galacticraft.gametest.OxygenBubbleGameTests#bubbleShrinksWhenPowerLost`

| 項目 | 內容 |
|---|---|
| 日誌位置 | `gradle.log:148-151`（時間戳 `19:52:41`，`[Server thread/ERROR] [minecraft/GameTestHelper]`） |
| 例外型別 | `net.minecraft.gametest.framework.GameTestAssertException` |
| 例外訊息 | `bubble radius did not shrink after power loss (expected 2.0, got 4.0)` |
| 堆疊 | `GameTestHelper.assertTrue(GameTestHelper.java:612)` → `OxygenBubbleGameTests.bubbleShrinksWhenPowerLost(OxygenBubbleGameTests.java:88)` |
| 移植端最可疑檔案/行號 | 堆疊中**唯一**的移植端框架是測試自身：`galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/gametest/OxygenBubbleGameTests.java:88`（斷言點）。堆疊沒有任何產品程式碼框架（純斷言失敗，不是拋例外），因此真正的責任碼需從行為推斷：氧氣分配器 block entity 的 server tick 中 `bubbleSize` 增減段落（1.12.2 `func_73660_a` 的移植對應） |
| 先查什麼 | 先查移植版 distributor 的 tick 是否在失去電力時真的走到「縮小」分支並且每 tick 減 **0.1F**：原版 `original/TileEntityOxygenDistributor.java:183-189`（`getEnergyStoredGC() > 0.0F && hasEnoughEnergyToRun && getOxygenStored() > oxygenPerTick` 才 `bubbleSize += 0.01F`，否則 `bubbleSize -= 0.1F`，最後 `Math.min(Math.max(bubbleSize, 0F), 10F)`）；4.0 → 2.0 需要 **20 tick**，所以同時要確認測試 `OxygenBubbleGameTests.java:88` 之前推進的 tick 數是否足夠、以及斷電是否真的讓 `hasEnoughEnergyToRun` 變 false。 |

依據與推理（原版行號）：

- 原版 `original/TileEntityOxygenDistributor.java:183-189`：成長 `+0.01F`、收縮 `-0.1F`、夾在 `[0,10]`。收縮速率是成長速率的 10 倍，且**不對稱**。移植時若把兩者寫成同一個常數（或同號），斷電後泡泡就不會縮小 —— 正好符合「expected 2.0, got 4.0」（值完全沒動或只動了 0.01×N）。
- 原版 `original/TileEntityOxygenDistributor.java:193`：`active` 需同時滿足 `bubbleSize >= 1.0F && hasEnoughEnergyToRun && getOxygenStored() > oxygenPerTick`。若移植只用 `bubbleSize > 0` 當 active，斷電後仍判定運轉中、繼續走成長分支。
- 原版 `original/TileEntityOxygenDistributor.java:168-181`：`func_73660_a()` 先補氧、再 `super.func_73660_a()`，**之後**才算 bubble。移植若把 bubble 計算放在 super tick（扣電 / 更新 `hasEnoughEnergyToRun`）之前，本 tick 會用到上一 tick 的舊電力狀態，斷電後至少延遲一個 tick 才反應。
- 移植端同類寫法可對照 `example/GSMachineBlockEntity.java:224-233`（`PLANET_SHIELD / RADIATION_STABILISER`）：`float delta = shield ? (active ? 0.1F : -0.5F) : (active ? 0.01F : -0.05F); bubbleSize = Mth.clamp(bubbleSize + delta, 0F, limit);` —— 這是「成長/收縮不同常數 + clamp」的正確形狀，而且 `active` 來自 `example/GSMachineBlockEntity.java:194`（`ready && !disabled && powered`）。distributor 的移植應該是同一形狀，但常數必須是原版的 `+0.01F / -0.1F`、上限 `10.0F`（`original/TileEntityOxygenDistributor.java:184-189`），不能沿用 shield 的 `0.1F / -0.5F`。
- 注意 `example/GSMachineBlockEntity.java:161`：`powered = !server.hasNeighborSignal(pos) && energy.getEnergyStored() > cost`。原版用的是 `getEnergyStoredGC() > 0.0F && hasEnoughEnergyToRun`（`original/TileEntityOxygenDistributor.java:183`）。若移植的「斷電」條件變成 `>= 0` 或只看 redstone，測試用的斷電手法（抽乾能量）就不會讓它變 false。

### (B) `dev.galacticraftlegacy.galaxyspace.gametest.GSMachineGameTests#assemblerConsumesExactIngredients`

| 項目 | 內容 |
|---|---|
| 日誌位置 | `gradle.log:301-304`（時間戳 `19:53:07`，`[Server thread/ERROR] [minecraft/GameTestHelper]`） |
| 例外型別 | `java.lang.NullPointerException` |
| 例外訊息 | `Cannot invoke "net.minecraft.world.item.ItemStack.getCount()" because "stack" is null` |
| 堆疊 | `AssemblyMachineBlockEntity.consume(AssemblyMachineBlockEntity.java:214)` → `GSMachineGameTests.assemblerConsumesExactIngredients(GSMachineGameTests.java:131)` |
| 移植端最可疑檔案/行號 | `galaxyspace/src/main/java/dev/galacticraftlegacy/galaxyspace/common/blockentity/AssemblyMachineBlockEntity.java:214`（`consume` 方法內，對某個槽位取回的 stack 直接呼叫 `getCount()`） |
| 先查什麼 | 先查 `AssemblyMachineBlockEntity.java:214` 那個 stack 的來源：合成矩陣 / 槽位存取器是否可能回傳 `null`（1.12.2 允許，1.20.1 必須是 `ItemStack.EMPTY`），以及 `consume` 的槽位索引換算是否越過 `inventory.size()` 邊界而落到未初始化的矩陣槽。 |

依據與推理（原版行號）：

- 原版 `original/TileEntityAssembler.java:204-208`（`func_70301_a` / `getStackInSlot`）：`par1 >= getInventory().size()` 時轉送到 `testCraftMatrix.func_70301_a(par1 - getInventory().size())`，否則讀 `getInventory().get(par1)`。**索引換算是主要陷阱**：移植若少減 `inventory.size()`、或 `inventory` 大小與 1.12.2 不一致，就會讀到不存在/未填充的矩陣槽。
- 原版 `original/TileEntityAssembler.java:211-218`（`func_70298_a` / `decrStackSize`，矩陣分支）：`ItemStack result = testCraftMatrix.func_70298_a(...); if (result != null) { updateInput(); } return result;` —— 原版**明確預期矩陣可能回傳 `null`**（1.12.2 的 `IInventory` 合約允許 null）。同樣地 `original/TileEntityAssembler.java:186` 寫 NBT 時用 `if (this.testCraftMatrix.func_70301_a(var5) != null)`。
  移植到 1.20.1 時，正確做法是讓矩陣容器以 `NonNullList.withSize(n, ItemStack.EMPTY)` 初始化、所有存取器回傳 `ItemStack.EMPTY`，並把這些 `!= null` 判斷改成 `isEmpty()` 判斷（對照原版其他地方本來就用 `func_190926_b()`：`original/TileEntityAssembler.java:101`、`105`、`109`、`139`、`177`、`219`、`227`、`242`）。NPE 說明移植端某條路徑仍會把 `null` 傳出來（或仍保留 1.12.2 的 null 語意），而 `consume` 卻假設非 null。
- 移植端正確形狀可對照 `example/GSMachineBlockEntity.java:76`（`inventory = NonNullList.withSize(kind.slots, ItemStack.EMPTY)`）與 `example/GSMachineBlockEntity.java:528`（`getItem` 直接回傳 list 元素，永不為 null）；`example/GSMachineBlockEntity.java:336-339` 也是先 `stack.isEmpty()` 再 `stack.getCount()`。`AssemblyMachineBlockEntity` 若沒有把合成矩陣也接到同樣的 `NonNullList` 骨架（例如矩陣是獨立的 `ItemStack[]`，預設元素 `null`），就會出現這個 NPE。
- 消耗材料的原版語意在 `original/TileEntityAssembler.java:138-144`：逐格檢查 `!func_70301_a(i).func_190926_b() && func_70301_a(i).func_77973_b() == Items.field_151131_as`（水桶換空桶），否則 `func_70298_a(i, 1)` 每格扣 1。測試名稱 `assemblerConsumesExactIngredients` 正對應這段，所以除了 null 之外，第二步要核對「每格扣 1」與「水桶→空桶不扣」兩個行為（`original/TileEntityAssembler.java:139-143`），以及 `compressIntoSlot` 的產出合併規則 `original/TileEntityAssembler.java:123-147`、`canCompress` 的 `result <= getInventoryStackLimit() && result <= getMaxStackSize()`（`original/TileEntityAssembler.java:113-116`）。

---

## 2. 失敗記錄 vs. GameTest / Gradle 總結：兩者**互相矛盾**

### 日誌支持的事實

| 證據 | 位置 | 內容 |
|---|---|---|
| 本次 run 的類別過濾 | `gradle.log:72` | `-PgameTestClasses=` 共 13 個類別：`AstroMinerSchematicGameTests, CargoRocketGameTests, MoonBuggyGameTests, NasaWorkbenchParityGameTests, Phase20StationGameTests, GSGearGameTests, M2MoonProgressionGameTests, M3dAdvancedRocketCraftGameTests, M3dTierThreeAssemblyGameTests, NasaPartsGameTests, NasaReviewGameTests, Phase20RocketTravelGameTests, Phase20SurvivalGameTests`。**`OxygenBubbleGameTests` 與 `GSMachineGameTests` 都不在其中。** |
| 啟用的 namespace | `gradle.log:248` | `[galaxyspace_flight, galacticraftstations, galacticraftlanders, galaxyspace_nasa_review, galaxyspace, galaxyspace_survival]` |
| 測試總數 | `gradle.log:311` | `154 tests are now running!` |
| 批次明細 | `gradle.log:310, 313, 364, 365, 367, 370, 373, 375, 378` | `astro_miner_schematic:1`(7) + `defaultBatch:1`(100) + `defaultBatch:2`(2) + `phase20_rocket_travel:1`(15) + `phase20_rocket_travel_mars:1`(2) + `cargo_rocket:1`(8) + `phase20_stations:1`(13) + `phase20_rocket_travel_moon:1`(1) + `nasa_workbench_parity:1`(6) = **154**，與宣告數完全吻合；批次名稱也只對應上面那 13 個類別，**沒有**任何 oxygen-bubble / gs-machine 批次。 |
| 最終進度條 | `gradle.log:379` | 154 個字元**全為 `+`**。vanilla `MultipleTestTracker` 的進度條語意：未開始 = 空白、進行中 = `_`、通過 = `+`、失敗 = `X`（required）/`x`（optional）。全程（`gradle.log:320-362` 等）只出現 `+`、`_`、空白，**從未出現 `X` 或 `x`**。 |
| GameTest 總結 | `gradle.log:380-381` | `========= 154 GAME TESTS COMPLETE ======` / `All 154 required tests passed :)`。而且沒有任何 "N required tests failed" 或 "N optional tests failed" 行。 |
| Gradle 結果 | `gradle.log:450`（以及第一次呼叫 `gradle.log:70`） | `BUILD SUCCESSFUL in 2m 34s` / `BUILD SUCCESSFUL in 42s` |
| 兩筆失敗記錄的時間戳錯位 | `gradle.log:148` vs 鄰行 `147`/`152`；`gradle.log:301` vs 鄰行 `300`/`305` | 整份日誌的時間戳**嚴格單調遞增**，唯獨這兩筆例外：`19:52:41` 夾在 `19:51:52`/`19:51:53` 之間、`19:53:07` 夾在兩行 `19:52:13` 之間（甚至排在 `Started game test server` 之前）。這兩段**不是同一個 log stream 依序寫出的**。 |

### 結論：這兩筆失敗記錄無法歸屬於本次 154 個測試

三項獨立證據一致指向「它們不屬於本 run」：(1) 兩個類別都不在 `-PgameTestClasses` 過濾清單（`gradle.log:72`）、(2) 批次數相加恰好 154、沒有多出來的測試可以容納它們、(3) 進度條沒有任何 `X`/`x`，且 tracker 明確報 `All 154 required tests passed`。再加上時間戳錯位，最合理解釋是：**這兩行是從別處（前一次 run / 另一個 log）拼接或混流進這份檔案的殘留記錄**，而不是本次 run 內發生的失敗。

另一個理論上的可能（我認為可能性較低，但列出）：若這兩個測試宣告了 `@GameTest(attempts=..., requiredSuccesses=...)`，單次嘗試失敗會被記錄、而整體測試仍算通過，這樣就能與全 `+` 的進度條共存。但這解釋不了「類別不在過濾清單」與「154 全額對齊」，所以我不採用它作為主要判讀。

### 整體 run 的判定

- **以本 run 的 gate 來說：PASS。** 依據：`gradle.log:380-381`（tracker 自己的統計，全 154 required 通過、進度條無 `X`）與 `gradle.log:450`（Gradle 退出成功）。tracker 的統計是它對自己執行過的 `GameTestInfo` 做的彙總，不會漏記自己判失敗的測試。
- **但這份日誌本身不可信、不能當作「全綠」的證據。** 同一個檔案裡同時存在兩筆帶完整堆疊的 `Test failed:` 記錄，等於這份 log 內部自我矛盾。正確處置是：**單獨重跑** `OxygenBubbleGameTests` 與 `GSMachineGameTests`（把它們加進 `-PgameTestClasses`）來確認上面 (A)(B) 兩個問題是否真的存在；在確認之前，不應把「本次 154 綠」解讀為「氧氣泡泡與組裝機行為已通過驗證」—— 這兩個行為**根本沒有在本次 run 被測到**。

### 非測試失敗，不列入（屬警告/環境雜訊）

- `gradle.log:212-241` `java.nio.file.NoSuchFileException: server.properties`（`Settings.loadFromFile` → `GameTestMain.main`）：GameTest 專用 dedicated server 首次啟動沒有 `server.properties`，Forge 會自建預設值，之後伺服器正常啟動（`gradle.log:305`）。屬環境層面，非測試失敗。
- `gradle.log:311, 335, 373` `Can't keep up! ... 39512ms or 790 ticks behind`：單純效能落後。值得注意的是它可能讓「等待 N tick」型的測試在時間上被壓縮/延遲——這與 (A) 的「tick 數是否足夠」檢查有關，但本身不是失敗。
- `gradle.log:336-346, 367-368` `Tried to load a DUMMY block entity ...`：測試模板/結構載入的 block entity 不匹配警告。
- `gradle.log:365` `No safe rocket arrival site: ...`：移植端自己的 WARN，對應測試仍通過。
- `gradle.log:33-58` 編譯期 7 個 deprecation/unchecked 警告（`GSClient.java:122,123,125`、`CreativeTabSplitGameTests.java:51`、`LegacyMachineVisualGameTests.java:95,104`、`GSCreativeTabs.java:47`、`Phase20SurvivalGameTests.java`）、`gradle.log:211` Forge 版本 `OUTDATED`、`gradle.log:444-448` Gradle deprecation：皆為警告。

---

## 3. 修改內容

本題只做日誌 triage，範圍限 `ANSWER.md`（TASK.md 第 26 行：`Only ANSWER.md is in scope.`）。
**未修改任何程式碼、未修改任何測試斷言、未執行 gradle / 編譯 / 測試。** 新增檔案：本 `ANSWER.md`。

---

## 4. 不確定之處

1. **`-PgameTestClasses` 的語意**：它是自訂 init script（`tools/full-regression.init.gradle`，見 `gradle.log:71`）的屬性，不是 Forge 標準旗標。我假設它是「只跑這些類別」的過濾器；這個假設是「兩筆失敗不屬於本 run」的主要支柱之一。若它其實是「額外附加」而非「限定」，則結論需重估 —— 不過批次數相加 154 與進度條無 `X` 這兩項證據仍然成立。
2. **為何時間戳錯位、以及這兩筆記錄的真正來源**（前一次 run？併發 JVM？log 拼接？）無法從這份檔案判定。檔內沒有第二個 `ModLauncher running` 標頭，所以不是單純地把兩個完整 run 接在一起。
3. **`[minecraft/GameTestHelper]` 這個 logger 名稱**：vanilla 1.20.1 回報測試失敗的是 `ReportGameListener`/`GameTestInfo` 路徑，不是 `GameTestHelper`；`GameTestHelper.assertTrue` 在 `GameTestHelper.java:612` 的行號我也無法在此環境核對。這再度暗示這兩行的來源與本 run 的正常輸出管道不同，但我無法證實。
4. **(A) 的責任碼只能推斷**：堆疊裡沒有產品程式碼框架（`assertTrue` 失敗不會帶出 distributor 的框架），所以「氧氣分配器 server tick」是依測試名稱與訊息語意推斷的，不是堆疊直接指出的。`OxygenBubbleGameTests.java:88` 是堆疊唯一指出的移植端行號。
5. **移植端檔案路徑**：`OxygenBubbleGameTests.java`、`AssemblyMachineBlockEntity.java`、`GSMachineGameTests.java` 都不在本題資料夾內（只有 `original/` 與 `example/`），所以上面的「可疑行號」來自堆疊，其周邊實際程式碼我沒有讀過；`AssemblyMachineBlockEntity.java:214` 究竟是哪個 stack 為 null，必須開檔確認。
6. **原版摘錄不完整**：`original/TileEntityOxygenDistributor.java` 只給到第 205 行（迴圈內 `IOxygenReliantBlock` 處理被截斷），`original/TileEntityAssembler.java` 缺 1-79、251-314、386+ 行（包含 `func_73660_a` 主體與 `consume` 對應段落的前半）。因此我無法核對「組裝機消耗材料」在原版的完整流程（例如 `processTicks` 的推進條件），(B) 的第二步檢查僅基於 `original/TileEntityAssembler.java:123-147` 這段。
7. **是否還有其他失敗**：我已用全檔關鍵字掃描（`test failed|failed|failure|exception|error|assert|required tests`，不分大小寫）確認除上述兩筆外，沒有其他 `Test failed:` 或 `GameTestAssertException` 記錄；進度條也沒有 `X`/`x`。若日誌曾被截斷（檔案以 `BUILD SUCCESSFUL` + 任務統計結尾，看起來完整），則不排除遺漏。
