# 修正說明

以下行號均為修改前的行號。依既有 evidence 與來源碼靜態追查，共修正 8 個根因，可解釋既有輸出的 17 個失敗案例；未重新執行測試，不能宣稱測試已通過。

1. **電力輸入方向相反 — `src/gcsim/PowerMachine.java:41`。** `getPowerInputFace()` 使用逆時針旋轉，朝北時得到西面，與測試及玩家回報所需的東面相反，連帶使電池放電與電纜接線判定錯誤。改成 `facing.getClockWise()`；氧氣輸入仍使用逆時針。對應 `machine.case01`、`battery.case04`、`cable.case06`、`cable.case09`。

2. **gJ 轉 FE 的倍率方向錯誤 — `src/gcsim/EnergyUnits.java:22`。** `RATIO` 是每 gJ 對應的 FE，`toForge()` 卻除以倍率，導致 20 gJ 被回報為 8 FE 而非 50 FE，40 gJ 被回報為 16 FE 而非 100 FE。改為 `Math.round(gj * RATIO)`，保留原有取整方式與非正數處理。對應 `cable.case02`、`network.case02`。

3. **能量條先整除造成小數消失 — `src/gcsim/EnergyStorage.java:80`。** `energy / capacity` 在未滿電時整除為零，再乘刻度仍為零。改為先以 `long` 乘刻度再除容量，兼顧中間乘積溢位，保留零容量回傳零。對應 `gauge.case07`、`gauge.case08`。

4. **物品插入漏掉最後一格 — `src/gcsim/Inventory.java:97`。** 尋找空格的迴圈使用 `i < slots.length - 1`，因此單格容器無法插入，較大容器的最後一個空格也不會使用，貨物裝載便留下本來裝得下的物品。改為 `i < slots.length`，保留先合併堆疊、再使用空格的順序與堆疊上限。對應 `inv.case10`、`cargo.case02`。

5. **零需求氧氣接收端中斷整輪分配 — `src/gcsim/OxygenDistributor.java:40–41`。** 遇到滿槽或其他零需求接收端就 `return moved`，後續接收端拿不到氧氣，也會略過本輪 `totalDistributed` 的更新。改為 `continue`，跳過該接收端並繼續分配，最後統一累計。對應 `oxygen.case05`。

6. **中止倒數未重設剩餘時間 — `src/gcsim/LaunchController.java:57–62`。** `abort()` 只把狀態改回 `IDLE`，留下例如 150 ticks 的舊值，重新開始時就會提早發射，管理器的緊急停止也會繼承此問題。在有效中止時將 `ticksLeft` 重設為 `COUNTDOWN_TICKS`（200）；保留非倒數狀態下的無作用行為及存檔恢復邏輯。對應 `launch.case10`、`manager.case01`。

7. **滿槽判斷漏掉等於容量 — `src/gcsim/FluidTank.java:32`。** 槽內數量被限制在容量以內，`amount > capacity` 無法在正常裝滿時成立，火箭與面板因此仍顯示 `FILLING`。改成 `amount >= capacity`。對應 `rocket.case01`、`gauge.case06`。

8. **排出流體沒有標記同步更新 — `src/gcsim/FluidTank.java:60–62`。** `drain()` 實際減少數量後沒有設定 `dirty`，而 `SyncHub` 只送出髒資料，造成地面燃料槽已從 500 降至 400，客戶端仍顯示 500。僅在實際排出正數且非模擬時設定 `dirty = true`，保持模擬及零排出不改變同步旗標。對應 `fuel.case11`、`sync.case05`。

## 修改的檔案

- `src/gcsim/PowerMachine.java`：修正電力輸入方向。
- `src/gcsim/EnergyUnits.java`：修正 gJ 轉 FE 倍率。
- `src/gcsim/EnergyStorage.java`：修正能量刻度計算。
- `src/gcsim/Inventory.java`：讓最後一個空格可用。
- `src/gcsim/OxygenDistributor.java`：跳過零需求接收端而不終止分配。
- `src/gcsim/LaunchController.java`：中止時重設倒數時間。
- `src/gcsim/FluidTank.java`：修正滿槽邊界及排出後的同步旗標。
- `ANSWER.md`：新增本次交付說明。

## 已做的檢查

- 閱讀題目、既有測試輸出與玩家日誌，依失敗訊息追查相關方法及呼叫端。
- 靜態核對電池／電纜傳入的接觸面、FE 消耗回報、貨物插入、燃料泵送、同步與倒數管理流程。
- 修改後讀回相關段落，核對修改內容及原有條件分支。
- 依指示未執行 Gradle、編譯、GameTest、回歸腳本或任何測試，也未啟動遊戲或視窗程式。

## 不確定之處

- 未提供測試原始碼且禁止執行測試，因此案例與根因的對應是依失敗訊息及來源碼推論；修正後的完整回歸結果仍待評分腳本驗證。
- 玩家提到氧氣每週期上限 20 mB、青銅壓縮產出 2 個，分別符合現有明確常數與配方，且既有相關案例通過，沒有足夠證據視為 bug，未修改。
- 倒數顯示使用向上取整：200 與 199 ticks 均顯示 10 秒，符合剩餘秒數的顯示方式。日誌所述「停兩個 tick」不足以判定顯示錯誤，未修改此公式。
- FE 仍沿用現有浮點倍率及 `Math.round` 取整；未另行變更奇數 gJ 的半單位處理或極大數值邊界，既有證據不足以支持調整這些規則。
