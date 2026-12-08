# 修復說明

## 1. 電力輸入面左右相反

- 檔案:行號：`src/gcsim/PowerMachine.java:41`
- 原因：說明寫電力在機台正面的右手邊、氧氣在左手邊。面向北時，右手邊是東（順時針）、左手邊是西（逆時針）。`getPowerInputFace()` 與氧氣一樣回傳 `getCounterClockWise()`，所以北向機器的電力面變成西。電纜或電池接到東邊（有電力圖示的那面）會被拒絕，接到西邊反而吃電。對應 `machine.case01`（北向應為 EAST 卻是 WEST）、`cable.case06`（該進的 10 變成 0）、`cable.case09`（不該進的卻進了 10）、`battery.case04`（往右手邊放電，moved 應為 20 卻是 0），以及日誌裡壓縮機朝北、東邊不充電。
- 怎麼修：電力面改為 `facing.getClockWise()`。氧氣面維持逆時針，不動。

## 2. gJ 換回 FE 時除錯了

- 檔案:行號：`src/gcsim/EnergyUnits.java:22`
- 原因：`RATIO` 是每 gJ 對應的 FE（2.5）。`toGj` 用 FE 除以 2.5 是對的，`toForge` 卻又除一次。機器吃下 20 gJ 時回報 `round(20/2.5)=8` FE，應為 `20*2.5=50`；40 gJ 回報 16，應為 100。對應 `cable.case02`、`network.case02`。
- 怎麼修：`Math.round(gj / RATIO)` 改為 `Math.round(gj * RATIO)`。

## 3. 能量量表整數除法先被截成 0

- 檔案:行號：`src/gcsim/EnergyStorage.java:80`
- 原因：`getScaled` 寫成 `energy / capacity * scale`。能量未滿時 `energy/capacity` 的整數商是 0，量表永遠是空的。半滿應為 `ENERGY [########--------]`、約 3/4 應為 `ENERGY [######--]`，實際都是全空。對應 `gauge.case07`、`gauge.case08`。滿槽時商為 1，所以滿格測試仍過。
- 怎麼修：改成與流體槽相同的 `(int) ((long) energy * scale / capacity)`。

## 4. 滿槽判定用了大於

- 檔案:行號：`src/gcsim/FluidTank.java:32`
- 原因：`isFull()` 為 `amount > capacity`。填充與 `setAmount` 都會把量夾在容量以內，所以剛好滿槽時永遠是 false。火箭燃料狀態因此一直是 FILLING，量表本身用 `getScaled` 卻已經畫滿。對應 `rocket.case01`、`gauge.case06`（`FUEL [########] FILLING` 應為 `FULL`）。
- 怎麼修：改為 `amount >= capacity`。

## 5. 抽流體沒有標成需要同步

- 檔案:行號：`src/gcsim/FluidTank.java:60`
- 原因：`fill` 與 `setAmount` 在真正改量時會把 `dirty` 設為 true，`drain` 只改 `amount`。抽完之後 `SyncHub` 看不到變更，封包數是 0，客戶端仍停在舊值。地面槽從 500 抽到 400 後，客戶端還顯示 500。對應 `sync.case05`、`fuel.case11`。
- 怎麼修：非模擬且實際抽出大於 0 時，一併 `dirty = true`。

## 6. 物品欄空格迴圈少了最後一格

- 檔案:行號：`src/gcsim/Inventory.java:97`
- 原因：合併進既有堆疊的迴圈走完整個欄位，接著把剩餘物品放進空格時條件卻是 `i < slots.length - 1`，最後一格永遠不會被放新堆疊。只有一格的容器整疊 64 都放不進去（`inv.case10` 剩餘應為 0 卻是 64）。火箭貨艙最後一格同樣被跳過，箱子會留下 1 個物品（`cargo.case02`）。
- 怎麼修：空格迴圈改為 `i < slots.length`。

## 7. 中止倒數沒有把剩餘 tick 歸零重設

- 檔案:行號：`src/gcsim/LaunchController.java:57`
- 原因：`abort()` 只把狀態改回 IDLE，`ticksLeft` 留在中止當下的值（日誌為 150）。`start()` 不會重設秒數，再開始就從 150 tick 接著數，約 7.5 秒後發射，而不是完整的 200 tick。`MachineManager.abortAll()` 也是呼叫這支，所以中止後再倒數會提前變成 LAUNCHED。對應 `launch.case10`（中止後 tick 應為 200 卻是 150）、`manager.case01`，以及日誌「中止後重新開始，倒數未滿就發射」。
- 怎麼修：中止成功時把 `ticksLeft` 設回 `COUNTDOWN_TICKS`。

## 8. 氧氣分配遇到不需要的接收端就整輪停掉

- 檔案:行號：`src/gcsim/OxygenDistributor.java:42`
- 原因：某個 sink 的 `demand()` 為 0（已滿或速率為 0）時，迴圈直接 `return`，後面的接收端本輪拿不到氧。前面的 sink 需求是 0、後面要 10 時，移動量是 0。對應 `oxygen.case05`。
- 怎麼修：改為 `continue`，跳過這個 sink，繼續分配給後面的接收端。

# 不確定之處

- 氧氣收集器 `MAX_OUTPUT_PER_CYCLE = 20`（`OxygenCollector.java:5` 與 `:33`）。日誌問樹葉再多也只產 20 mB 是不是壞了。這是寫死的上限，現有氧氣測試除了分配那題以外都過，沒有「應超過 20」的失敗。沒有改，避免把有意的上限拿掉。
- 壓縮機青銅錠產 2 個（`CompressorMachine.java:17`），其他錠產 1 個。日誌只說感覺怪。壓縮機 7 題全部通過，沒有斷言數量錯誤的失敗。若測試預期青銅就是 2，改成 1 會把通過的配方改壞。沒有改。
- 倒數一開始「10」會多留一下才變 9（日誌問是不是延遲）。`getSecondsLeft()`（`LaunchController.java:34`）是無條件進位：200 tick 顯示 10，要減到 180 才變 9，也就是完整的 1 秒，不是 2 tick。其餘倒數測試都過，看起來玩家把第一秒的進位當成卡頓。沒有改。
- `Hopper.tick()`（`Hopper.java:31`）第一個放不進去的物品會直接結束這一 tick，不試後面的格子。漏斗測試都過，也可能是刻意不跳過堵住的那一格。沒有改。
