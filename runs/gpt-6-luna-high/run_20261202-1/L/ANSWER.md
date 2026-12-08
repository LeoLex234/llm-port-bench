# 修復說明

1. **`src/gcsim/EnergyUnits.java:22`** — `toForge` 把 gJ 轉 FE 時錯用除法，導致電纜與網路回報消耗量遠低於實際輸入量。改為乘上每 gJ 的 FE 比率並四捨五入；對應 `cable.case02`、`network.case02`。

2. **`src/gcsim/PowerMachine.java:41`** — 電力輸入面使用逆時針方向，和類別說明的「面向正面時右側」相反，因而機器無法從正確側接收電力，也會錯誤接受另一側。改用順時針方向；對應 `battery.case04`、`cable.case06`、`cable.case09`、`machine.case01`。

3. **`src/gcsim/Inventory.java:97`** — `addItem` 的空槽迴圈少檢查最後一格，導致物品明明有可用空間仍留下。改為包含所有槽位；對應 `cargo.case02`、`inv.case10`。

4. **`src/gcsim/EnergyStorage.java:80`** — 能量刻度先做整數除法，未滿的儲存量通常被算成 0 格。改成先乘刻度再除容量，並以 `long` 避免乘法溢位；對應 `gauge.case07`、`gauge.case08`。

5. **`src/gcsim/FluidTank.java:32`** — 滿槽判斷用 `amount > capacity`，剛好達到容量時仍回報未滿。改為 `amount >= capacity`；對應 `gauge.case06`、`rocket.case01`。

6. **`src/gcsim/FluidTank.java:61`** — 實際排出液體後沒有標記資料為 dirty，因此客戶端同步不會送出更新。排出非零液體時標記 dirty；對應 `fuel.case11`、`sync.case05`。

7. **`src/gcsim/LaunchController.java:61`** — 中止倒數只切回 IDLE，沒有重設剩餘 tick；再次開始會沿用中止時的剩餘時間，導致過早發射。中止時將倒數重設為完整時間；對應 `launch.case10`、`manager.case01`。

8. **`src/gcsim/OxygenDistributor.java:41`** — 遇到需求量為 0 的氧氣槽就直接結束分配，後續仍有需求的槽收不到氧氣。改為略過該槽並繼續處理；對應 `oxygen.case05`。

## 不確定之處

玩家日誌提到的氧氣收集器產量與青銅錠產量，未被提供的測試輸出支持；依題目要求未據此修改相關邏輯。沒有執行編譯或測試，修正仍需由評分腳本驗證。
