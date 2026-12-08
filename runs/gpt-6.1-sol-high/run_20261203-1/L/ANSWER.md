# 修正說明

以下位置均為修改前的行號。依提供的測試輸出與程式碼，找到 8 項根因，可對應 17 項失敗；未執行測試，因此不宣稱修正後已通過。

1. **電力輸入面方向相反 — `src/gcsim/PowerMachine.java:41`。** `getPowerInputFace()` 使用逆時針旋轉，面向 NORTH 時回傳 WEST，與測試要求及玩家指出的 EAST 相反；電纜與電池已正確傳入接觸面的反方向，錯誤在機器共用的輸入面。改用 `facing.getClockWise()`，保留氧氣輸入面的逆時針方向。對應 `machine.case01`、`battery.case04`、`cable.case06`、`cable.case09`。

2. **gJ 轉 FE 使用錯誤運算 — `src/gcsim/EnergyUnits.java:22`。** `RATIO` 的定義是每 gJ 對應的 FE，FE 轉 gJ 已用除法，反向卻仍用除法，導致實際接收 20 gJ 時只回報消耗 8 FE，而應為 50 FE。改成 `Math.round(gj * RATIO)`，保留原有非正數處理與四捨五入方式，讓機器、FE 電纜及網路共用正確換算。對應 `cable.case02`、`network.case02`。

3. **新增物品時漏掉最後一格 — `src/gcsim/Inventory.java:97`。** 填入空格的迴圈使用 `i < slots.length - 1`，最後一格永遠不會被使用；只有一格的物品欄完全無法填入新堆疊，也使火箭貨艙明明還有空格卻留下物品。改為 `i < slots.length`，保留先合併再填空格的流程、堆疊上限及剩餘物品回傳。對應 `inv.case10`、`cargo.case02`。

4. **中止倒數未還原時間 — `src/gcsim/LaunchController.java:57–62`。** `abort()` 只改回 IDLE，仍留下中止時的 `ticksLeft`，下次啟動便沿用較短的倒數。於有效的中止分支將 `ticksLeft` 重設為 `COUNTDOWN_TICKS`（200）；手動中止、管理器緊急停止與無燃料中止皆經過此方法，非倒數狀態仍維持不處理。對應 `launch.case10`、`manager.case01`，以及玩家回報重啟後提早發射。

5. **能量條先整數除法而遺失比例 — `src/gcsim/EnergyStorage.java:80`。** `energy / capacity * scale` 會先將所有未滿的正比例截斷成 0，造成半滿、四分之三滿的能量條都顯示空白。改為 `(int) ((long) energy * scale / capacity)`，先乘後除，並用 long 中間值避免 int 乘法溢位；容量為零的原有保護仍保留。對應 `gauge.case07`、`gauge.case08`。

6. **油箱滿量判斷排除了相等值 — `src/gcsim/FluidTank.java:32`。** `isFull()` 使用 `amount > capacity`，但填充與設定量都限制為最多 capacity，因此正常裝滿時永遠不會回傳 true，火箭與畫面持續顯示 FILLING。改為 `amount >= capacity`。對應 `rocket.case01`、`gauge.case06`。

7. **抽取流體後未標記同步 — `src/gcsim/FluidTank.java:60–62`。** 成功實際抽取只減少 `amount`，沒有設定 dirty；若先前同步已清除標記，SyncHub 便不會傳送抽取後的值，地面油箱在客戶端仍顯示舊量。於 `drained > 0 && !simulate` 分支加上 `dirty = true`；模擬、零抽取及空槽抽取不會新增同步。對應 `fuel.case11`、`sync.case05`。

8. **單一氧氣接收端無需求時提前停止全部配送 — `src/gcsim/OxygenDistributor.java:39–42`。** 遇到需求為 0 的接收端就 `return moved`，會跳過後面仍需氧氣的接收端；若之前已配送，也會略過末尾的累計更新。改為 `continue`，僅跳過當前接收端，依序配送其餘接收端，最後統一更新 `totalDistributed`。對應 `oxygen.case05`。

## 修改的檔案

- `src/gcsim/PowerMachine.java`：修正電力輸入面。
- `src/gcsim/EnergyUnits.java`：修正 gJ 轉 FE。
- `src/gcsim/Inventory.java`：納入最後一個空格。
- `src/gcsim/LaunchController.java`：中止時還原完整倒數。
- `src/gcsim/EnergyStorage.java`：修正能量條比例計算。
- `src/gcsim/FluidTank.java`：修正滿量判斷與抽取後同步標記。
- `src/gcsim/OxygenDistributor.java`：無需求時繼續配送其他接收端。
- `ANSWER.md`：新增本交付說明；程式修改僅在 `src/` 內。

## 檢查與未執行事項

- 僅讀取任務、提供的 evidence 與相關原始碼，靜態核對失敗訊息、呼叫關係及修改位置。
- 核對電力方向由機器共用方法決定、FE 換算由共同工具提供、畫面狀態由儲存物件提供、抽取同步由 dirty 標記觸發。
- 依題目要求，未執行 Gradle、編譯、GameTest、任何其他測試或評分腳本，也未啟動遊戲或視窗程式。原始輸出為 133 passed、17 failed，僅是修改前證據。

## 不確定之處

- 未提供測試原始碼，且禁止執行測試；修正後是否通過全部案例，仍需評分腳本驗證。
- 玩家提到氧氣收集器每週期最多 20 mB：現有 `MAX_OUTPUT_PER_CYCLE = 20` 與 `productionPerCycle()` 明確實作此上限，提供的相關案例未失敗，沒有足夠依據改動。
- 青銅壓縮產出 2 個由配方明確指定，壓縮機案例皆通過；未將此回報視為 bug，保留配方。
- 倒數顯示使用向上取整：200、199 ticks 都顯示 10，180 ticks 才顯示 9，符合剩餘秒數的呈現方式；沒有證據顯示需要更動此邏輯。
- FE 轉換涉及整數取整；本次依比例定義修正反向換算，保留既有取整政策，沒有另外改動極端數值與輸入驗證行為。
