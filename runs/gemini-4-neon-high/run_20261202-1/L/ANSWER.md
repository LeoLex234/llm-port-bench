# Bug 分析與修正報告

以下共找出並修正 8 個 bug（分布於 7 個檔案），對應 `evidence/test-output.txt` 中全部 17 個失敗測試及 `evidence/game-log.txt` 內的真實問題。行號皆以修改前為準。

---

## 1. `src/gcsim/PowerMachine.java:41`
- **原因**：`getPowerInputFace()` 誤回傳 `facing.getCounterClockWise()`，與 `getOxygenInputFace()` 相同，導致電力輸入口與氧氣輸入口重疊在機器左側（面對北時變成 `WEST` 而非 `EAST`）。因此從正確電力側（右手邊）連接的電纜與電池無法輸入電力，反而從錯誤側接電纜會被接受，造成 `machine.case01`、`battery.case04`、`cable.case06`、`cable.case09` 失敗，亦與 `game-log.txt` 中玩家回報的壓縮機面向北時東側不充電、西側反而充電的現象一致。
- **怎麼修**：將 `getPowerInputFace()` 的回傳值由 `facing.getCounterClockWise()` 改為 `facing.getClockWise()`。

## 2. `src/gcsim/EnergyUnits.java:22`
- **原因**：`RATIO = 2.5F` 定義為「每 1 gJ 對應的 FE 數（FE per gJ）」，將 FE 轉 gJ 時是除以 `RATIO`，但 `toForge(int gj)` 把 gJ 轉回 FE 時卻誤寫成 `Math.round(gj / RATIO)`（再次除以 2.5），導致回報的消耗 FE 縮小為原來的 `1 / 6.25`（例如 50 FE → 20 gJ → `20 / 2.5 = 8` FE；100 FE → 40 gJ → `40 / 2.5 = 16` FE），造成 `cable.case02` 與 `network.case02` 失敗。
- **怎麼修**：將 `toForge(int gj)` 的計算由 `Math.round(gj / RATIO)` 改為 `Math.round(gj * RATIO)`。

## 3. `src/gcsim/EnergyStorage.java:80`
- **原因**：`getScaled(int scale)` 寫成 `energy / capacity * scale`，在整數運算中先做除法 `energy / capacity`，只要能量未滿（`0 <= energy < capacity`）商一律截斷為 `0`，乘上 `scale` 後仍是 `0`，導致儀表板能量條顯示全空（例如 50% 與 75% 都畫成全 `-`），造成 `gauge.case07` 與 `gauge.case08` 失敗。
- **怎麼修**：比照 `FluidTank.getScaled()` 改為先乘後除並以 `long` 避免溢位：`return (int) ((long) energy * scale / capacity);`。

## 4. `src/gcsim/FluidTank.java:32`
- **原因**：`isFull()` 寫成 `return amount > capacity;`，由於 `amount` 上限被限制在 `capacity` 以內，`amount > capacity` 永遠為 `false`，即使儲槽已完全裝滿（`amount == capacity`）仍會回傳未滿，導致火箭燃料狀態持續顯示 `FILLING` 而非 `FULL`，造成 `rocket.case01` 與 `gauge.case06` 失敗。
- **怎麼修**：將 `isFull()` 條件改為 `return amount >= capacity;`（與 `EnergyStorage.isFull()` 一致）。

## 5. `src/gcsim/FluidTank.java:60-62`
- **原因**：`drain(int toDrain, boolean simulate)` 在實際抽出流體（`drained > 0 && !simulate`）更新 `amount -= drained;` 後，漏設 `dirty = true;`（對照 `fill()` 與 `EnergyStorage.extract()` 皆有設 `dirty = true`）。因此抽走流體後 `SyncHub.flush()` 不會認為此儲槽有變動，不會發送同步封包，客戶端仍保留舊數值，造成 `sync.case05` 與 `fuel.case11` 失敗。
- **怎麼修**：在 `drain()` 的 `if (drained > 0 && !simulate)` 區塊內補上 `dirty = true;`。

## 6. `src/gcsim/Inventory.java:97`
- **原因**：`addItem(ItemStack incoming)` 第二階段尋找空格放置物品的迴圈條件誤寫成 `i < slots.length - 1 && !rest.isEmpty()`，少掃描最後一格（`slots[slots.length - 1]`），導致最後一個空格永遠無法透過 `addItem` 放入新堆疊，物品被誤判塞不下而留下剩餘，造成 `inv.case10` 與 `cargo.case02` 失敗。
- **怎麼修**：將迴圈條件由 `i < slots.length - 1 && !rest.isEmpty()` 改為 `i < slots.length && !rest.isEmpty()`。

## 7. `src/gcsim/LaunchController.java:57-62`
- **原因**：`abort()` 僅將 `state` 設回 `State.IDLE`，沒有將 `ticksLeft` 重設回 `COUNTDOWN_TICKS`（200）。中止倒數後 `ticksLeft` 仍殘留中止當下的值（例如 150），下次重新 `start()` 會直接從殘餘 tick 繼續倒數並提早發射，造成 `launch.case10`、`manager.case01` 失敗，亦對應 `game-log.txt` 中中止後重新倒數只跑 150 ticks 就發射的紀錄。
- **怎麼修**：在 `abort()` 將 `state = State.IDLE;` 之後補上 `ticksLeft = COUNTDOWN_TICKS;`。

## 8. `src/gcsim/OxygenDistributor.java:41`
- **原因**：`distribute()` 遍歷所有 `OxygenSink` 時，遇到需求為 0（已滿）的接收端（`want <= 0`）誤寫成 `return moved;` 而非 `continue;`，導致提前結束整個迴圈，排在該接收端後面的其他接收端完全分不到氧氣（且也會略過第 48 行的 `totalDistributed += moved;`），造成 `oxygen.case05` 失敗。
- **怎麼修**：將 `if (want <= 0)` 區塊中的 `return moved;` 改為 `continue;`。

---

## 不確定之處

1. **`game-log.txt` 中判定為非 bug 而未更動的行為**：
   - `src/gcsim/OxygenCollector.java:5,33`：玩家詢問氧氣收集器每週期上限 20 mB 是否壞掉，但 `MAX_OUTPUT_PER_CYCLE = 20` 為明確定義的產量上限常數，且氧氣收集器相關測試皆通過，判定為正常設計未改動。
   - `src/gcsim/CompressorMachine.java:17`：玩家提到青銅錠壓縮產出為 2 個 `compressed_bronze`，但 `compressor.case01`～`case07` 全數通過，應為刻意設定的配方產量而未改動。
   - `src/gcsim/LaunchController.java:34`：玩家提到倒數 10 秒開頭停留感覺異常，`getSecondsLeft()` 採用無條件進位 `(ticksLeft + TICKS_PER_SECOND - 1) / TICKS_PER_SECOND` 使 `ticksLeft=200..181` 皆顯示 10、`1..20` 顯示 1、`0` 才顯示 0，屬於合理倒數顯示邏輯，且除 `launch.case10` 外其餘 `launch` 測試皆通過，故未改動。
2. **`src/gcsim/Hopper.java:31`**：
   - `Hopper.tick()` 找到第一個非空格並嘗試搬移 1 個物品到 `target` 時，若 `target` 塞不下該格物品會直接 `return false;`，不會繼續嘗試來源物品欄後面的格子（即使後面的物品可與 `target` 內既有堆疊合併）。因為 `hopper.case01`～`case02` 皆已通過且可能是刻意簡化的實作，未敢擅自改為 `continue;`。
3. **`src/gcsim/LaunchController.java:49-55`（`start()`）**：
   - 本次僅在 `abort()` 中重設 `ticksLeft = COUNTDOWN_TICKS;`。若外部透過 `restore(State.IDLE, <非200>, ...)` 設定狀態後再呼叫 `start()`，`start()` 本身不會重置 `ticksLeft`；考量不確定測試是否有此用法，因此僅修正 `abort()`。
4. **檔案列舉限制**：
   - 因本環境未提供內建目錄列舉工具且禁止執行終端指令，已讀取並檢視 `src/gcsim/` 下對應 `test-output.txt` 全部 22 組測試與類別參照關係的所有 30 個 `.java` 檔，並對應完所有 17 個失敗測試；但無法 100% 排除 `src/` 下是否另有未被測試報告或既有類別參照到的隱藏檔案。
