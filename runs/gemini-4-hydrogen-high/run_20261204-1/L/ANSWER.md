# Bug 分析與修正說明

## 1. `src/gcsim/PowerMachine.java:41`
1. **檔案:行號**：`src/gcsim/PowerMachine.java:41`
2. **原因**：`getPowerInputFace()` 回傳 `facing.getCounterClockWise()`，與氧氣輸入面 `getOxygenInputFace()`（第 45 行）相同。當機器面向 `NORTH` 時，正確的電力輸入面（機器右側 / 東面）應為 `EAST`（`facing.getClockWise()`），但原本回傳 `WEST`。這導致玩家接在東側無法充電、接在西側反而充電（對應 `game-log.txt` 第 2–3 行），同時造成 `machine.case01`（期待 `EAST` 卻得 `WEST`）、`battery.case04`（放電到東側機器失敗，moved=0）、`cable.case06`（東側電纜推電為 0）及 `cable.case09`（西側電纜誤推入 10）失敗。
3. **怎麼修**：將 `getPowerInputFace()` 改為 `return facing.getClockWise();`。

## 2. `src/gcsim/EnergyUnits.java:22`
1. **檔案:行號**：`src/gcsim/EnergyUnits.java:22`
2. **原因**：`RATIO = 2.5F` 的定義是「每 1 gJ 對應 2.5 FE」（`toGj(fe)` 也確實用 `fe / RATIO`）。但 `toForge(int gj)` 寫成 `Math.round(gj / RATIO)`，誤將乘法寫成除法，使換算後的 FE 少算了 $2.5^2 = 6.25$ 倍（例如 50 FE 轉成 20 gJ 後，轉回 FE 變成 $20 / 2.5 = 8$ FE，100 FE 轉成 40 gJ 後變成 $40 / 2.5 = 16$ FE），導致 `cable.case02`（期待 50 實得 8）與 `network.case02`（期待 100 實得 16）失敗。
3. **怎麼修**：將第 22 行改為 `return Math.round(gj * RATIO);`。

## 3. `src/gcsim/Inventory.java:97`
1. **檔案:行號**：`src/gcsim/Inventory.java:97`
2. **原因**：`addItem(ItemStack incoming)` 在尋找空槽位放入剩餘物品時，迴圈條件寫成 `i < slots.length - 1`，漏掉了最後一個槽位（索引 `slots.length - 1`）。當物品只能靠最後一個空槽位容納時（例如單格容器或前面的槽位已滿），該格永遠不會被使用，導致 `inv.case10`（leftover 期待 0 實得 64）與 `cargo.case02`（火箭貨艙最後一格沒用到，箱子剩 1 個物品）失敗。
3. **怎麼修**：將第 97 行迴圈條件改為 `for (int i = 0; i < slots.length && !rest.isEmpty(); i++)`。

## 4. `src/gcsim/FluidTank.java:32`
1. **檔案:行號**：`src/gcsim/FluidTank.java:32`
2. **原因**：`isFull()` 寫成 `return amount > capacity;`。由於儲罐水量被限制在 `[0, capacity]` 之間，`amount` 不可能大於 `capacity`，導致儲罐滿了（`amount == capacity`）時 `isFull()` 依然回傳 `false`。`Rocket.getFuelStatus()` 依賴 `fuel.isFull()` 判斷顯示 `"FULL"` 或 `"FILLING"`，因此造成 `rocket.case01` 與 `gauge.case06` 在燃料已滿時仍顯示 `FILLING`。
3. **怎麼修**：將第 32 行改為 `return amount >= capacity;`。

## 5. `src/gcsim/FluidTank.java:60-62`
1. **檔案:行號**：`src/gcsim/FluidTank.java:60-62`
2. **原因**：`drain(int toDrain, boolean simulate)` 在實際抽出流體（`drained > 0 && !simulate`）更新 `amount -= drained;` 後，漏掉設定 `dirty = true;`（對比 `fill` 第 50 行與 `setAmount` 第 39 行皆有設定）。這使 `SyncHub.flush()` 無法得知儲罐水量減少，不會發送同步封包給 `ClientMirror`，導致 `sync.case05`（drain 後封包數為 0）與 `fuel.case11`（地面油槽抽出 100 mB 後客戶端仍停在 500 而非 400）失敗。
3. **怎麼修**：在 `if (drained > 0 && !simulate)` 區塊內補上 `dirty = true;`。

## 6. `src/gcsim/EnergyStorage.java:80`
1. **檔案:行號**：`src/gcsim/EnergyStorage.java:80`
2. **原因**：`getScaled(int scale)` 寫成 `return energy / capacity * scale;`。在 Java 中 `energy / capacity` 會先進行整數除法，只要尚未滿電（`energy < capacity`），結果就會無條件截斷為 `0`，再乘以 `scale` 仍是 `0`。這使 `GaugeRenderer.energyBar` 永遠畫出全空的進度條，導致 `gauge.case07`（半滿卻畫成全空）與 `gauge.case08`（應該 6/8 格卻畫成全空）失敗。
3. **怎麼修**：改為先轉 `long` 乘法再除：`if (capacity <= 0) { return 0; } return (int) ((long) energy * scale / capacity);`（與 `FluidTank.getScaled` 一致，同時避免整數溢位）。

## 7. `src/gcsim/LaunchController.java:57-62`
1. **檔案:行號**：`src/gcsim/LaunchController.java:57-62`
2. **原因**：`abort()` 只將 `state` 設回 `State.IDLE`，沒有將 `ticksLeft` 重設為 `COUNTDOWN_TICKS`（200）。因此中止倒數後，`ticksLeft` 仍停留在中止當下的剩餘 tick 數（如 150）；重新呼叫 `start()` 繼續倒數時會接著上次的殘餘時間直接發射，對應 `game-log.txt` 第 6–9 行的異常，也導致 `launch.case10`（abort 後期待 ticksLeft=200 實得 150）與 `manager.case01`（期待仍在 `COUNTDOWN` 卻已 `LAUNCHED`）失敗。
3. **怎麼修**：在 `abort()` 中加入 `ticksLeft = COUNTDOWN_TICKS;`。

## 8. `src/gcsim/OxygenDistributor.java:40-42`
1. **檔案:行號**：`src/gcsim/OxygenDistributor.java:40-42`
2. **原因**：`distribute()` 遍歷所有 `sinks` 時，遇到任一接收端不需氧氣（`want <= 0`，例如已滿）就執行 `return moved;`。這不僅會提前中止函式、使後續仍有需求的接收端完全分不到氧氣，還會跳過第 48 行的 `totalDistributed += moved;`。因此當排在前面的接收端已滿時，後面的接收端完全拿不到氧氣，導致 `oxygen.case05`（moved 期待 10 實得 0）失敗。
3. **怎麼修**：將第 41 行的 `return moved;` 改為 `continue;`。

---

## 不確定之處

1. **`src/gcsim/CompressorMachine.java:17`（`bronze_ingot` 產出 2 個 `compressed_bronze`）**：
   `game-log.txt` 第 5 行玩家回報青銅錠壓縮產出 2 個覺得怪怪的。但現有測試 `compressor.case01`–`compressor.case07` 全部通過，且 `canWork()`（第 55 行）特地撰寫了 `output.getCount() + result.getCount() <= output.getMaxStackSize()` 來檢查多產出堆疊上限。無法確認「青銅錠產出 2 個」是刻意設計（對應部分 Galacticraft 配方行為或用來測多產出邏輯、並作為日誌干擾項）還是測試未覆蓋的 bug，為避免破壞現有通過的測試，未作修改。

2. **`src/gcsim/LaunchController.java:33-35`（`getSecondsLeft()` 倒數秒數顯示）**：
   `game-log.txt` 第 10 行玩家提到「倒數畫面一開始 10 秒會停兩個 tick 才變 9」。程式使用 `(ticksLeft + TICKS_PER_SECOND - 1) / TICKS_PER_SECOND`（無條件進位），在 `ticksLeft = 200`（發射剛啟動）與 `199..181` 都會顯示 `10`、`180..161` 顯示 `9`、`20..1` 顯示 `1`、`0` 顯示 `0`，是常見且合理的倒數顯示方式，且 `launch` 其餘 13 個測試皆通過，故判斷為非 bug（日誌干擾項）而未修改。

3. **`src/gcsim/OxygenCollector.java:5,32-34`（每週期最多產出 20 mB）**：
   `game-log.txt` 第 4 行玩家詢問樹葉再多也最多只產 20 mB 是否壞了。程式明確定義 `MAX_OUTPUT_PER_CYCLE = 20` 且相關測試全數通過，判斷為原設計上限而非 bug，未修改。

4. **`src/gcsim/Hopper.java:31`（漏斗遇到第一個非空槽位無法輸出就停止）**：
   `Hopper.tick()` 找到第一個非空槽位並嘗試放入目標容器，若放不進去便直接 `return false;` 而不繼續檢查來源容器的後續槽位（與原版 Minecraft 漏斗可嘗試後續槽位略有不同）。但目前 `hopper.case01`–`case02` 均通過，無法確定是否刻意如此設計，因此未修改。
