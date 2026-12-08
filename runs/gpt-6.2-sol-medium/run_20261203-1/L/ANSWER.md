# Bug 修正

以下位置皆為修改前的行號，案例編號取自 `evidence/test-output.txt`。

1. **電力輸入面反了**（`src/gcsim/PowerMachine.java:40–42`）。`getPowerInputFace()` 將方塊朝向逆時針旋轉，讓朝北的機器從西面收電。因此接在東面的電池或電纜送不進電力，接在西面卻能送電。改用順時針旋轉，讓朝北機器從東面收電，氧氣輸入維持逆時針側。對應 `machine.case01`、`battery.case04`、`cable.case06`、`cable.case09`。

2. **回報消耗的 FE 偏低**（`src/gcsim/EnergyUnits.java:11–22`）。比例是每 gJ 需 2.5 FE，但 `toForge()` 把已接收的 gJ 除以 2.5，讓 20 gJ 被回報成 8 FE。改為乘以 2.5 後四捨五入，結果上限為 `int` 最大值。FE 換成 gJ 仍採除法並截去小數，兩個方向都用 `double` 做中間運算以保留大整數的精度。對應 `cable.case02`、`network.case02`。

3. **滿槽火箭顯示加注中**（`src/gcsim/FluidTank.java:31–33`）。加注會受容量限制，液量恰好等於容量時，原本的嚴格大於判斷仍回傳 false，讓滿格燃料欄顯示 `FILLING`。把等於容量納入滿槽判定。對應 `gauge.case06`、`rocket.case01`。

4. **排液後客戶端仍顯示舊值**（`src/gcsim/FluidTank.java:59–63`）。實際排液扣減液量後漏設 `dirty`，已同步過的油槽因此不會送出新的液量。實際扣減正數液量時設 `dirty`，模擬排液仍只回傳可排出的量。對應 `fuel.case11`、`sync.case05`。

5. **未滿電時電量條整條空白**（`src/gcsim/EnergyStorage.java:75–81`）。先做整數除法會把所有未滿的電量比例截成 0，再乘格數仍是 0。改為先用 `long` 將電量乘上格數，再除以容量。對應 `gauge.case07`、`gauge.case08`。

6. **物品放不進最後一個空欄位**（`src/gcsim/Inventory.java:97–105`）。找空欄位的迴圈提早一格結束，單欄容器也會完全跳過這個迴圈。讓迴圈走到最後一格，仍優先合併既有堆疊。對應 `inv.case10`、`cargo.case02`。

7. **發射中止後沿用剩餘倒數**（`src/gcsim/LaunchController.java:49–62`）。`abort()` 只切回待命，`start()` 又沿用先前的剩餘 tick，於是重啟會提早發射。中止時將倒數重設為 200 tick。從待命開始新的倒數時也重設，以涵蓋舊存檔中帶有殘留 tick 的待命狀態。對應 `launch.case10`、`manager.case01` 與玩家回報的提早發射。

8. **無需求的氧氣接收端阻斷後續分配**（`src/gcsim/OxygenDistributor.java:39–49`）。遇到需求為零的接收端時直接回傳，後續接收端拿不到氧氣，之前已送出的量也可能漏記到累計。改為跳過該接收端並繼續分配，最後照常更新累計。對應 `oxygen.case05`。

## 檢查與不確定之處

- 已對照附件中的 17 筆失敗輸出、呼叫端與修改後的程式碼。依任務限制，未執行 Gradle、編譯或測試。實際通過情況仍待評分腳本驗證。
- 氧氣收集器的 20 mB 上限與青銅的兩件產量均由目前程式明確設定，現有證據不足以認定這兩項設定有誤。倒數顯示採秒數向上取整，起始的 10 秒會持續顯示到剩 180 tick 時才變成 9 秒。這三處均未修改。
