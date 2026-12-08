# L 題修復紀錄

以下行號均為修改前的位置。原始測試輸出中的 17 項失敗可追溯至 8 個根因。

1. **`src/gcsim/PowerMachine.java:41` 機器電力輸入面。** 電力與氧氣入口都取朝向的逆時針側，導致朝北的機器拒絕東側供電，卻接受西側供電。將電力入口改為順時針側，電池與電纜沿用同一個接收判定。對應 `battery.case04`、`cable.case06`、`cable.case09`、`machine.case01`。

2. **`src/gcsim/EnergyUnits.java:22` Forge Energy 換算。** 換算率為每 gJ 2.5 FE，回報 FE 消耗時卻再次除以 2.5，所以 20 gJ 被記為 8 FE。改為乘以 2.5 並四捨五入，得到 50 FE。雙向換算採用 `double`，避免大型整數先轉成 `float` 時失去精度，並將超出回傳型別範圍的 FE 結果限制在 `int` 上限。對應 `cable.case02`、`network.case02`。

3. **`src/gcsim/Inventory.java:97` 物品欄插入。** 尋找空格的迴圈上限少算一格，物品欄最後一格無法接收新堆疊，只有一格的物品欄也因此無法插入新堆疊。將迴圈改為掃過全部欄位，仍先合併相容堆疊，再填空格。對應 `inv.case10`、`cargo.case02`。

4. **`src/gcsim/FluidTank.java:32` 滿槽判定。** 加注最多只能達到容量，但 `isFull()` 要求液量超過容量，讓裝滿的火箭仍顯示 `FILLING`。液量達到容量時即回報滿槽。對應 `rocket.case01`、`gauge.case06`。

5. **`src/gcsim/FluidTank.java:60` 排液同步。** 實際排液只減少伺服器端液量，未設定 `SyncHub` 用來判斷是否送出更新的 `dirty` 標記，所以客戶端仍看到排液前的數值。只有實際排出正量液體時才將槽標記為待同步。對應 `fuel.case11`、`sync.case05`。

6. **`src/gcsim/EnergyStorage.java:80` 電量表縮放。** 整數除法先計算電量除以容量，使低於滿格的比例一律截斷為 0。改為先用 `long` 將電量乘上刻度，再除以容量，保留向下取整的行為並避免中間乘積溢位。對應 `gauge.case07`、`gauge.case08`。

7. **`src/gcsim/LaunchController.java:53`、`:61` 發射倒數重啟。** 中止倒數時只切回 `IDLE`，再次啟動會沿用上次的剩餘時間，造成提早升空。中止時恢復 200 ticks，每次成功啟動也從 200 ticks 開始，涵蓋先前可能存下的 `IDLE` 狀態和殘留倒數。讀回正在倒數的狀態仍會接續儲存的剩餘時間。對應 `launch.case10`、`manager.case01`。

8. **`src/gcsim/OxygenDistributor.java:41` 氧氣分配。** 遇到已滿或需求為 0 的接收端就結束整輪分配，使後面的接收端收不到氧氣，也可能漏計本輪已轉移的量。改為跳過該接收端，繼續依註冊順序分配，並在迴圈結束後累計本輪轉移量。對應 `oxygen.case05`。

## 檢查與不確定之處

- 靜態對照隨附的 `evidence/test-output.txt`、`evidence/game-log.txt` 與相關呼叫路徑。原始測試程式未提供，依題目要求未執行 Gradle、編譯或測試，修復結果仍待評分腳本驗證。
- 日誌提到的每輪 20 mB 產氧上限與兩個壓縮青銅產物分別來自明訂的常數和配方，因此保留。倒數秒數依剩餘 ticks 向上取整，從 200 ticks 起應在 180 ticks 時由 10 變為 9。現有日誌缺少逐 tick 畫面資訊，無法確認玩家看到的切換時機。
