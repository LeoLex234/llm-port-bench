# L 題作答：bug 根因與修法

共找到 8 個 bug，對應 `evidence/test-output.txt` 裡全部 17 個 FAIL。
（行號皆為修改前的行號。）

---

## 1. 機器的電力輸入面接在左邊，不是右邊

**檔案:行號**：`src/gcsim/PowerMachine.java:41`（`getPowerInputFace()`）

**原因**
類別說明寫明「電力接在機器正面的右手邊、氧氣接在左手邊」，但 `getPowerInputFace()` 回傳
`facing.getCounterClockWise()`，那是左手邊（NORTH → WEST），和 `getOxygenInputFace()` 完全一樣。
於是 `canConnectPower()` 只認左側面，`receiveEnergy()` 對正確的右側面一律回 0：

- `machine.case01`：facing NORTH 時輸入面算成 WEST，期望 EAST。
- `cable.case06`（接右面推不進去，pushed 0）與 `cable.case09`（接左面居然推得進去，pushed 10 應為 0）互為鏡像。
- `battery.case04`：`Battery.discharge()` 透過 `receiveEnergy()` 餵前方機器，被擋掉 → moved 0。
- 玩家回報「壓縮機面向北，電纜接東邊不會充電、接西邊反而會充，跟說明書右手邊輸入相反」完全一致。

**怎麼修**
改成 `facing.getClockWise()`（NORTH → EAST，即面向正面時機器的右手邊）。
`getOxygenInputFace()` 維持 `getCounterClockWise()`（左手邊），不要動。

---

## 2. gJ → FE 的換算方向反了

**檔案:行號**：`src/gcsim/EnergyUnits.java:22`（`toForge()`）

**原因**
`RATIO = 2.5F` 的定義是「每 1 gJ 等於多少 FE」。`toGj()` 用 `fe / RATIO` 是對的，但 `toForge()`
也寫成 `Math.round(gj / RATIO)`，把乘變成除，回報的 FE 變成實際的 1/6.25：

- `cable.case02`：餵 50 FE → 20 gJ 全被吃掉，回報 `round(20 / 2.5) = 8`，期望 50。
- `network.case02`：100 FE 分給 2 條 FE 電纜，各回報 8 → 16，期望 100。

同一個錯誤也污染 `PowerMachine.receiveForge()` 的回傳值。

**怎麼修**
改成 `Math.round(gj * RATIO)`，讓 `toForge(toGj(fe))` 在整除的情況下能回到原值。

---

## 3. 能量計量條的縮放被整數除法歸零

**檔案:行號**：`src/gcsim/EnergyStorage.java:80`（`getScaled()`）

**原因**
寫成 `energy / capacity * scale`。`energy` 與 `capacity` 都是 int，只要沒滿，`energy / capacity`
先算出 0，再乘 scale 還是 0（滿的時候才會變 scale）。所以能量條永遠全空或全滿：

- `gauge.case07`：半滿應為 `[########--------]`，實際 `[----------------]`。
- `gauge.case08`：75% 應為 `[######--]`，實際 `[--------]`。

對照 `FluidTank.getScaled()`（第 71 行）就是正確寫法。

**怎麼修**
先乘後除，並用 long 避免 `energy * scale` 溢位：`return (int) ((long) energy * scale / capacity);`

---

## 4. `FluidTank.isFull()` 永遠不會成立

**檔案:行號**：`src/gcsim/FluidTank.java:32`（`isFull()`）

**原因**
`return amount > capacity;`。但 `fill()`／`setAmount()` 都把 `amount` 夾在 `capacity` 以內，
所以 `amount > capacity` 不可能為真，滿槽也回 false：

- `rocket.case01`：`Rocket.getFuelStatus()` 滿油仍回 `FILLING`，期望 `FULL`。
- `gauge.case06`：面板 `FUEL [########] FILLING`，期望 `FULL`。

**怎麼修**
改成 `amount >= capacity`（和 `EnergyStorage.isFull()` 的 `energy >= capacity` 一致）。

---

## 5. `FluidTank.drain()` 沒有標記 dirty，抽掉的量不會同步到客戶端

**檔案:行號**：`src/gcsim/FluidTank.java:55-63`（`drain()`，缺漏在第 61 行後）

**原因**
`setAmount()` 與 `fill()` 都會設 `dirty = true`，只有 `drain()` 忘了。`SyncHub.flush()` 只送
dirty 的值，所以「抽油」這個變化不會產生封包，客戶端畫面停在舊值：

- `sync.case05`：drain 後期望 1 個封包，實際 0。
- `fuel.case11`：地面油槽抽掉 100 後，客戶端仍顯示 500，期望 400。

**怎麼修**
在 `amount -= drained;` 後面補上 `dirty = true;`。

---

## 6. `Inventory.addItem()` 永遠用不到最後一個空格

**檔案:行號**：`src/gcsim/Inventory.java:97`（第二個 for 迴圈的邊界）

**原因**
填入空格的迴圈寫成 `i < slots.length - 1`，最後一格永遠被跳過。只要剩下的空位剛好只有最後一格，
物品就塞不進去而被當成 leftover 退回：

- `inv.case10`：leftover 期望 0，實際 64（整疊退回）。
- `cargo.case02`：貨艙最後一格沒用到，箱子裡剩 1 個，期望 0。

（第一個「合併到已有堆疊」的迴圈用的是 `i < slots.length`，可見正確邊界為何。）

**怎麼修**
把邊界改成 `i < slots.length`。

---

## 7. 氧氣分配遇到已滿的 sink 就整批中斷

**檔案:行號**：`src/gcsim/OxygenDistributor.java:41`（`distribute()` 裡的 `return moved;`）

**原因**
`if (want <= 0) { return moved; }`——某個 sink 已滿（demand 0）時直接 return，後面註冊的 sink
這一 tick 全部拿不到氧氣，而且因為是提早 return，連 `totalDistributed += moved` 都被跳過。
文件說的是「依註冊順序送進每個 sink」，已滿的那個只該被略過：

- `oxygen.case05`：第一個 sink 已滿，moved 期望 10、實際 0。

**怎麼修**
把 `return moved;` 改成 `continue;`。

---

## 8. 中止倒數沒有把倒數歸位

**檔案:行號**：`src/gcsim/LaunchController.java:57-62`（`abort()`）

**原因**
`abort()` 只把 `state` 設回 `IDLE`，沒有復原 `ticksLeft`。於是中止後殘留的 `ticksLeft` 被下一次
`start()` 沿用（`start()` 本身也不設定 `ticksLeft`），下一次倒數變短：

- `launch.case10`：abort 後 ticksLeft 期望 200（10 秒），實際 150。
- `manager.case01`：中止後重新開始再跑 150 tick，期望還在 `COUNTDOWN`，實際已 `LAUNCHED`。
- 遊戲日誌正好對上：`aborted at T-7 (ticksLeft=150)` → 重新開始 → `LAUNCHED after 150 ticks`，
  玩家說「中止後重新開始，才倒數三秒半火箭就飛走」（150 tick = 7.5 秒，玩家感覺到的是剩餘秒數跳動）。
  `reset()`（發射後歸位）就有 `ticksLeft = COUNTDOWN_TICKS;`，`abort()` 漏了。

**怎麼修**
在 `abort()` 設 `state = State.IDLE;` 之後補 `ticksLeft = COUNTDOWN_TICKS;`。

---

## 不確定之處

1. **`abort()` 修 vs. `start()` 修**：我把倒數歸位放在 `abort()`，因為測試訊息是「ticks after abort:
   expected 200」，顯然中止當下就該是 200。更保險的做法是 `start()` 在通過檢查後也強制
   `ticksLeft = COUNTDOWN_TICKS`，但那會影響「從存檔還原成 IDLE + 非滿倒數後再開始」的行為
   （`restore()` 允許 IDLE 帶任意 ticksLeft），我不確定有沒有測試依賴那個路徑，因此沒有動。

2. **玩家說「氧氣收集器每週期最多只產 20 mB，樹葉再多也一樣」——判斷為非 bug**：
   `OxygenCollector.MAX_OUTPUT_PER_CYCLE = 20` 是明確宣告的上限，`productionPerCycle()` 的
   `Math.min` 是刻意的，而且 `oxygen.case01~04`、`06~11` 全部通過，只有「多個 sink」那題失敗。
   原版收集器本來就有每週期產量上限，所以沒有改。

3. **玩家說「青銅錠壓縮出來是 2 個」——判斷為非 bug**：`RECIPES` 裡 `bronze_ingot → 2`
   是配方資料本身，`compressor.case01~07` 全部通過，改動反而會弄壞。

4. **玩家說「倒數一開始 10 秒會停兩個 tick 才變 9」——判斷為非 bug**：
   `getSecondsLeft()` 用向上取整 `(ticksLeft + 19) / 20`，所以 ticksLeft=200 顯示 10、199~181 也
   顯示 10；玩家把「尚未 tick 的初始畫面」也算進去才覺得多停一個 tick。每個秒數實際各佔 20 tick，
   且全部 `launch.*` 秒數相關測試都通過，所以沒有改。

5. **沒有動但略有疑慮的地方（測試目前都通過，不敢亂改）**：
   - `EnergyUnits.toGj()` 用截斷（`(int)(fe / RATIO)`），所以 7 FE → 2 gJ，FE→gJ→FE 不是無損往返。
     若有「零散 FE 不該被吞掉」的需求，這裡還有改進空間。
   - `Hopper.tick()` 在第一個非空格子推不進去時直接 `return false`，不會嘗試後面的格子。
   - `PowerMachine` 的建構子把 `maxExtract` 設成 `usePerTick * 4`，若 `usePerTick` 為 0 會變成 0
     （`maxReceive` 那側有 `Math.max(..., 1)` 保護，`maxExtract` 沒有）。
   - `PowerMachine.tick()` 在電力不足時保留 `progress` 不歸零（只有 `canWork()` 失敗才歸零），
     這看起來是刻意設計，但沒有測試可以確認。
   - `Rocket` tier 1 的貨艙是 0 格（`tier == 1 ? 0 : 18 * (tier - 1)`），符合原版「一階火箭沒有貨艙」，
     但數字來源無從驗證。
