# ANSWER — O 題

## 1. 真正的 bug

### Bug 1：基礎太陽能板的遮蔽判斷改用非同步的天空光照引擎（`basicsolarmeasureseachblockedcellandbuildstenparts`，回歸 2：`Nine clear cells`）

- **根本原因**：`galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/blockentity/PowerMachineBlockEntity.java:279`（修改前），
  `measureSolarStrength()` 的 BASIC_SOLAR 分支呼叫 `level.canSeeSky(worldPosition.offset(x, 2, z))`。
  1.20.1 的 `LevelReader.canSeeSky` 讀的是天空光照值（`getBrightness(LightLayer.SKY, pos) >= 15`），來源是光照引擎。
  光照引擎是非同步的：方塊一變動，光照更新會排進光照執行緒，過一陣子才生效。
  剛清掉或剛放上方塊的那一刻，光照值還是舊的，所以某一格會被誤判為「被遮住」，9 格變成 8 格或更少。
- **為什麼只是偶爾出現**：結果取決於光照執行緒有沒有在測試呼叫前處理完更新。
  完整回歸負載很重（log 裡一直有 "Can't keep up"），光照更新落後時才會失敗，其他幾次回歸都過。
  實際遊戲中這會變成：剛搭好或剛清掉遮蔽物的板子，發電強度會暫時算錯。
- **原版對應位置**：`original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/tile/TileEntitySolar.java:119`（`world.canSeeSky(pos.add(x,2,z))`，混淆名 `func_175710_j`）。
  1.12.2 的 `canSeeSky` 讀的是同步更新的高度圖，並且只在同一個 tick 內依方塊的光不透明度計算；`:122-127` 再從 y+3 往上逐格檢查 `isOpaqueCube`。
  所以原版的結果不受光照延遲影響。

## 2. 判定不是 bug 的失敗

- **`tiertwomarsandhomepreservethirtysixslots`：`Mars pad entity sections never became ready`**（回歸 3，只出現一次）。
  這個訊息來自測試自己的等待迴圈（`Phase20RocketTravelGameTests.java:386-389`）：
  它在等 Mars 區塊的實體區段（entity section）非同步載入完成，超過 90 tick 就判失敗。
  同一次回歸有 5000～11000 tick 的落後，區塊與實體載入被拖慢，所以是負載造成的。
  另外 3 次回歸（1、4 全過）都沒有出現，重跑也沒有重現。正式程式碼沒有東西可以改。
- **`skeletonbosstargetsplayerbehindwall`（聚焦 A～G 全部出現，回歸 1、4 沒有）**：我判定為測試環境造成，沒有改程式碼。理由：
  - 測試用 `FakePlayer`，而且在同一個 server tick 內手動連續呼叫 `boss.tick()` 150 次。
    `Mob.serverAiStep` 是否完整執行目標/行為選擇器，取決於 `server.getTickCount() + entityId` 的奇偶，單一 server tick 內這個值固定。
    奇偶不對時，新目標永遠不會被選上（聚焦 F：`ground=false dist=8.0`，王根本沒動過）。
  - 偶數時，`NearestAttackableTargetGoal` 每次只有 1/10 機率進入尋找（原版 `EntityAINearestAttackableTarget` 也是一樣）。
  - 完整回歸中，其他測試留下的玩家可能更近，測試本身也接受「更近的外來玩家」，所以回歸比較容易過。
  - `SkeletonBossEntity.registerGoals()`（`SkeletonBossEntity.java:78-89`）與原版 `EntitySkeletonBoss.java:56-62` 的目標與優先順序一致，`tick()` 也沒有強制 `setTarget`，與原版一致。
- **`skeletoncaptiveswingsandpreventsarrows`（`Capture failed`）、`skeletonbosscapturesandthrowsitsplayertarget`**（聚焦 A、B，C 之後沒有再出現）：
  目前的 `tryCaptureTarget` 與 `tick()` 的 `captureTarget` 邏輯和原版 `EntitySkeletonBoss.java:114-120、171-179` 一致
  （含「最近玩家就是候選者時，下一個 tick 清空候選」的原版行為，所以測試要用 guard 迴圈）。這兩個失敗在後續執行中已不再出現，我沒有再動。
- **`refinerypipeloaderrocketchain`（聚焦 B，`getBlockEntity(...)` 回傳 null）**：只出現一次，之後的聚焦執行（C～G）沒有再出現。
  我檢查了 `FluidPipeBlock` / `FluidPipeBlockEntity`，沒有任何會移除管線方塊或其方塊實體的路徑（`PULL` 切換是同一個方塊的 `setBlock`，方塊實體會保留）。
  在 650 tick 的 `runAfterDelay` 之後才取方塊實體，我認為是當次負載/測試結構生命週期造成，沒有找到可修的原因。

## 3. 怎麼修

只改了 `PowerMachineBlockEntity.measureSolarStrength()` 的 BASIC_SOLAR 分支：
不再呼叫 `level.canSeeSky(...)`，改成同步掃描方塊欄位：
從 `worldPosition.getY() + 2` 往上到 `getMaxBuildHeight()`，只要某格 `getLightBlock(level, cell) > 0` 就視為被遮住（對應 1.12.2 高度圖依光不透明度判斷）。
同時保留原版 y+3 以上用 `canOcclude()`（對應原版 `isOpaqueCube`）的第二道檢查。
太陽能板零件（`SolarPanelPartBlock`）的 `getLightBlock` 為 0，不會遮住自己。
結果只看當下方塊狀態，不再受光照引擎進度影響。進階太陽能板（ADVANCED_SOLAR）本來就是逐格掃描，沒有改。

## 4. 不確定之處

- 聚焦執行裡的 `skeletonbosstargetsplayerbehindwall` 每次都失敗，而我只能靠讀程式判斷它是測試環境造成。我沒有找到確切的程式錯誤，也不能執行測試來確認。
  如果它其實是真的 bug，我最懷疑的是「目標選擇器為什麼在偶數奇偶時也選不到玩家」，但沒有證據，所以沒動。
- 原版 `EntitySkeletonBoss.java:174` 在更新候選玩家時還會呼叫 `getNavigation().tryMoveToEntityLiving(player)`（王會朝最近玩家走過去）。
  移植版的 `SkeletonBossEntity.tick()` 沒有這個呼叫，這是一個行為差異。我沒有加，因為沒有證據顯示它跟這次的失敗有關，且速度參數在原版並不明確，怕改壞其他測試。
- `refinerypipeloaderrocketchain` 的 null 方塊實體我沒有找到根本原因，只能歸為偶發。
- 除了 `canSeeSky`，我沒有全面檢查其他地方是否也有依賴光照引擎或區塊/實體載入時機的邏輯。
