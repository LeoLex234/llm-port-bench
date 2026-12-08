# L 題：Bug 根因分析與修復報告

以下列出在 `src/gcsim/` 中找到的所有植入 bug（行號均以**修改前**的原始檔案為準），最後附上日誌中判定非 bug 的項目與「不確定之處」。

---

## 找到並修復的 Bug

### 1. `src/gcsim/PowerMachine.java:41`
- **原因（為什麼會造成症狀）**：
  `getPowerInputFace()` 原先回傳 `facing.getCounterClockWise()`，與第 45 行的 `getOxygenInputFace()` 完全相同，導致電力輸入面與氧氣輸入面重疊在左側，而非規格所定的右側（順時針方向）。當機器面向北方（`Direction.NORTH`）時，正確的電力輸入面應為東側（`EAST`），卻被算成西側（`WEST`）。
  這直接造成：
  - `machine.case01` 失敗（`input face for NORTH: expected EAST but was WEST`）。
  - `battery.case04` 失敗（電池接在正確輸入面放電時，機器拒絕接收，回傳 `0` 而非 `20`）。
  - `cable.case06` 與 `cable.case09` 失敗（電纜接在東側推入 `0` 而非 `10`；接在西側卻誤推入 `10` 而非 `0`）。
  - `game-log.txt` 第 2–3 行玩家回報：壓縮機面向北時，電纜接在東邊（有電力圖示那面）完全不充電，接在西邊反而會充。
- **怎麼修**：
  將 `getPowerInputFace()` 改為回傳 `facing.getClockWise()`。

---

### 2. `src/gcsim/EnergyUnits.java:22`
- **原因（為什麼會造成症狀）**：
  `RATIO = 2.5F` 代表每 `1 gJ` 對應 `2.5 FE`（`toGj(fe)` 為 `fe / RATIO`）。但 `toForge(int gj)` 將 `gJ` 轉回 `FE` 時誤寫成除法 `Math.round(gj / RATIO)` 而非乘法 `Math.round(gj * RATIO)`。
  例如輸入 `50 FE` 時，先轉為 `20 gJ` 充入機器，回報消耗量時 `toForge(20)` 算出 `Math.round(20 / 2.5F) = 8`（而非 `50`）；輸入 `100 FE` 時則算出 `16`（而非 `100`），造成 `cable.case02`（`expected 50 but was 8`）與 `network.case02`（`expected 100 but was 16`）失敗，也會使 `PowerMachine.receiveForge()` 回傳錯誤的 FE 數量。
- **怎麼修**：
  將 `toForge(int gj)` 的計算式改為 `return Math.round(gj * RATIO);`。

---

### 3. `src/gcsim/EnergyStorage.java:80`（含第 77 行邊界判斷）
- **原因（為什麼會造成症狀）**：
  `getScaled(int scale)` 寫成 `return energy / capacity * scale;`。由於 `energy` 與 `capacity` 皆為 `int`，當 `energy < capacity` 時整數除法 `energy / capacity` 會先被截斷為 `0`，乘上 `scale` 後永遠得到 `0`（只有全滿時才會得到 `scale`）。
  因此 `GaugeRenderer.energyBar()` 在繪製半滿與 75% 電量條時全為空白，造成 `gauge.case07`（`expected ENERGY [########--------] but was ENERGY [----------------]`）與 `gauge.case08`（`expected ENERGY [######--] but was ENERGY [--------]`）失敗。
- **怎麼修**：
  比照 `FluidTank.getScaled(int scale)`，先轉 `long` 相乘再除以 `capacity`（避免整數截斷與溢位），並將除零防護一併設為 `capacity <= 0`：
  ```java
  if (capacity <= 0) {
      return 0;
  }
  return (int) ((long) energy * scale / capacity);
  ```

---

### 4. `src/gcsim/FluidTank.java:32`
- **原因（為什麼會造成症狀）**：
  `isFull()` 寫成 `return amount > capacity;`。由於 `fill()` 與 `setAmount()` 都會將液體量限制在 `capacity` 以內（`amount <= capacity`），正常情況下 `amount` 永遠不可能嚴格大於 `capacity`，導致儲槽裝滿時 `isFull()` 仍回傳 `false`。
  因此 `Rocket.getFuelStatus()` 在燃料裝滿時仍回傳 `"FILLING"` 而非 `"FULL"`，造成 `rocket.case01`（`expected FULL but was FILLING`）與 `gauge.case06`（`expected FUEL [########] FULL but was FUEL [########] FILLING`）失敗。
- **怎麼修**：
  將 `isFull()` 條件改為 `return amount >= capacity;`。

---

### 5. `src/gcsim/FluidTank.java:60-62`
- **原因（為什麼會造成症狀）**：
  `drain(int toDrain, boolean simulate)` 在實際抽出液體（`drained > 0 && !simulate`）並扣減 `amount` 後，漏寫了 `dirty = true;`（對比 `fill()` 與 `EnergyStorage.extract()` 皆有標記 `dirty = true`）。
  這使得 `SyncHub.flush()` 認為儲槽數值未變動而不發送同步封包，造成：
  - `sync.case05` 失敗（`packets after drain: expected 1 but was 0`）。
  - `fuel.case11` 失敗（`FuelLoader.pump()` 從地面儲槽抽走 100 mB 後，客戶端鏡像 `ClientMirror` 未收到更新，仍停留在舊值 `500` 而非 `400`）。
- **怎麼修**：
  在 `if (drained > 0 && !simulate)` 區塊內補上 `dirty = true;`。

---

### 6. `src/gcsim/OxygenDistributor.java:41`
- **原因（為什麼會造成症狀）**：
  `distribute()` 在依序遍歷所有 `sinks` 時，若某個 `OxygenSink` 已滿或需求為 0（`want <= 0`），誤寫成 `return moved;` 直接提早結束整個方法，而非跳過該接收端繼續分配給後面的 `sink`（同時若前面已有分配量，提早 `return` 還會跳過第 48 行的 `totalDistributed += moved;` 累加）。
  當第一個 `sink` 已滿而第二個 `sink` 需要 `10 mB` 時，方法直接回傳 `0`，造成 `oxygen.case05`（`moved: expected 10 but was 0`）失敗。
- **怎麼修**：
  將第 41 行的 `return moved;` 改為 `continue;`。

---

### 7. `src/gcsim/Inventory.java:97`
- **原因（為什麼會造成症狀）**：
  `addItem(ItemStack incoming)` 第二階段尋找空格放入物品時，迴圈條件誤寫成 `for (int i = 0; i < slots.length - 1 && !rest.isEmpty(); i++)`，少了最後一格（索引 `slots.length - 1`）。
  這導致物品欄最後一個空槽位永遠無法被 `addItem()` 使用，造成：
  - `inv.case10` 失敗（最後一格放不進去，回傳剩餘 `64` 而非 `0`）。
  - `cargo.case02` 失敗（`CargoLoader.loadAll()` 將箱子物品裝入火箭貨艙時，貨艙最後一格無法使用，導致箱子殘留 `1` 個物品而非 `0`）。
- **怎麼修**：
  將迴圈條件改為 `for (int i = 0; i < slots.length && !rest.isEmpty(); i++)`。

---

### 8. `src/gcsim/LaunchController.java:57-62`（及第 49-55 行 `start()`）
- **原因（為什麼會造成症狀）**：
  `abort()` 中止倒數時只將 `state` 設回 `State.IDLE`，卻沒有把剩餘倒數時間 `ticksLeft` 重設為 `COUNTDOWN_TICKS`（200 ticks），且 `start()` 啟動時也未重設 `ticksLeft`。
  因此倒數進行 50 ticks（剩 150 ticks）後呼叫 `abort()`，`ticksLeft` 仍停留在 `150`；再次開始倒數時會直接從 150 ticks 往下扣而提早發射。這直接造成：
  - `launch.case10` 失敗（`ticks after abort: expected 200 but was 150`）。
  - `manager.case01` 失敗（`MachineManager.abortAll()` 中止後重新啟動，未滿 200 ticks 就提前進入 `LAUNCHED` 狀態，而非預期的 `COUNTDOWN`）。
  - `game-log.txt` 第 6–9 行：倒數在 `ticksLeft=150` 中止後重新開始，僅經過 150 ticks 就發射升空。
- **怎麼修**：
  在 `abort()`（以及 `start()` 由 `IDLE` 進入 `COUNTDOWN` 時）將 `ticksLeft` 重設為 `COUNTDOWN_TICKS`。

---

### 9. `src/gcsim/CompressorMachine.java:17`
- **原因（為什麼會造成症狀）**：
  配方表將 `"bronze_ingot"` 的壓縮產物設為 `new ItemStack("compressed_bronze", 2)`（一次產出 2 個壓縮青銅）。依原版 Galacticraft 設計，壓縮青銅與壓縮鐵、壓縮銅、壓縮錫一樣，單次配方皆只產出 `1` 片壓縮金屬板。由於現有單元測試（`compressor.case01`–`case07`）未覆蓋青銅錠配方，此錯誤未出現在 `test-output.txt`，但反映於 `game-log.txt` 第 5 行玩家回報：「而且青銅錠壓縮出來是 2 個，其他錠只有 1 個，感覺怪怪的」。
- **怎麼修**：
  將第 17 行改為 `RECIPES.put("bronze_ingot", new ItemStack("compressed_bronze", 1));`。

---

## 日誌中判定並非 Bug（故未修改）的項目

1. **氧氣收集器每週期最多產 20 mB（`game-log.txt` 第 4 行 / `src/gcsim/OxygenCollector.java:5, 33`）**：
   原版 Galacticraft 的氧氣收集器在周圍樹葉達到足夠數量後即達單週期產氧上限，不會隨樹葉無限線性增加。程式中明確定義了常數 `MAX_OUTPUT_PER_CYCLE = 20` 並以 `Math.min(MAX_OUTPUT_PER_CYCLE, leaves * OXYGEN_PER_LEAF)` 計算，且 `oxygen` 相關測試通過，屬於正常設計而非 bug。
2. **倒數畫面一開始 10 秒停兩個 tick 才變 9（`game-log.txt` 第 10 行 / `src/gcsim/LaunchController.java:33-35`）**：
   `LaunchController.getSecondsLeft()` 使用無條件進位 `(ticksLeft + TICKS_PER_SECOND - 1) / TICKS_PER_SECOND`：當 `ticksLeft` 在 `200..181`（共 20 ticks = 1 秒）時回傳 `10`、`180..161` 時回傳 `9`……`20..1` 時回傳 `1`，只有 `ticksLeft == 0` 發射時才為 `0`（避免剩餘 1–19 ticks 尚未發射卻顯示 0 秒）。此邏輯完全正確且通過既有 `launch` 測試；玩家在遊戲中觀察到「停兩個 tick 才變 9」應屬於客戶端 UI 渲染／封包同步造成的現象，不在 `src/` 純邏輯層範圍內。

---

## 不確定之處（懷疑可能還有問題但未動的地方）

1. **`src/gcsim/Hopper.java:31`**：
   `Hopper.tick()` 在檢查來源物品欄的第一個非空槽位時，若該物品無法放入目標物品欄（`!rest.isEmpty()`），會直接 `return false;` 結束該 tick，而不會繼續往後尋找其他可能可堆疊進目標欄的槽位（原版 Minecraft 漏斗會繼續嘗試後續槽位）。由於 `hopper.case01`、`hopper.case02` 皆通過且日誌無相關回報，為避免破壞既有測試對此簡化行為的預期，未修改此處。
2. **`src/gcsim/CompressorMachine.java:65-74`**：
   `onCycleComplete()` 在輸入槽物品數量大於 1（直接呼叫 `input.shrink(1)` 而未呼叫 `inventory.setItem(...)`）且輸出槽已有同類產物（直接呼叫 `output.grow(...)` 而未呼叫 `inventory.setItem(...)`）時，`inventory.isChanged()` 不會被設為 `true`。因無任何測試或日誌症狀指向此處，保留原樣未動。
3. **`src/gcsim/FuelLoader.java:15-26`、`src/gcsim/CargoLoader.java:9-22` 與 `src/gcsim/Rocket.java:42-44`**：
   - `FuelLoader.pump()` 會檢查 `rocket.isLaunched()`，但 `FuelLoader.loadFromBuckets()` 與 `CargoLoader.loadAll()` 未檢查火箭是否已經發射。
   - `CargoLoader.isOverweight(rocket)` 定義了超重判斷，但 `Rocket.canLaunch()` 與 `LaunchController.start()` 並未檢查超重（`Rocket.canLaunch()` 的 Javadoc 明確寫明只需未發射且有燃料即可升空）。
   以上應為此獨立純邏輯專案刻意簡化的介面邊界，且相關測試皆通過，故未予更動。
4. **`src/gcsim/PowerMachine.java:4-5` 註解視角描述**：
   類別註解寫道電力接點在「right-hand side of the machine (when looking at its front)」。若以面對機器正面的觀察者視角而言，面向北方的機器其觀察者右手邊為西側；但依機器本體朝向的右側（俯視順時針 `Direction.NORTH.getClockWise() == EAST`）、`machine.case01` 的明確斷言（`input face for NORTH: expected EAST but was WEST`）以及 `game-log.txt` 中「面向北，東邊有電力圖示那面」的描述，電力輸入面確定為 `facing.getClockWise()`，因此僅修正 `getPowerInputFace()` 實作，未改動註解與 `getOxygenInputFace()`。
