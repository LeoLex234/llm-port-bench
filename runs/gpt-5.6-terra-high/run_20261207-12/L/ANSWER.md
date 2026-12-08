# 修正說明

1. `src/gcsim/EnergyUnits.java`
   - 原因：`toForge` 將 gJ 除以「每 gJ 的 FE」比率，方向與 `toGj` 相反，造成回報的 FE 消耗過小。
   - 修正：改為將 gJ 乘以 `RATIO` 後四捨五入。

2. `src/gcsim/PowerMachine.java`
   - 原因：機器面向正面時，電力端應位於右側，程式卻回傳左側（逆時針）面。
   - 修正：電力輸入面改為順時針方向；氧氣輸入面仍保留左側。

3. `src/gcsim/EnergyStorage.java`
   - 原因：能量儀表先做整數除法，使未滿的能量都先變成零。
   - 修正：先乘上刻度並以 `long` 計算，再除以容量。

4. `src/gcsim/FluidTank.java`
   - 原因：滿槽判斷只接受超過容量的值；合法的「剛好等於容量」會被當成未滿。
   - 修正：改用 `>= capacity` 判斷。

5. `src/gcsim/FluidTank.java`
   - 原因：實際抽取流體後沒有設為 dirty，導致同步中心不會將更新後的槽量傳給客戶端。
   - 修正：在非模擬且有實際抽取量時設置 `dirty`。

6. `src/gcsim/Inventory.java`
   - 原因：新增物品至空槽的迴圈少跑了最後一格，因此明明有尾端空槽仍會留下物品。
   - 修正：迴圈改為涵蓋所有 `slots.length` 個槽位。

7. `src/gcsim/LaunchController.java`
   - 原因：中止或重新開始倒數時保留舊的剩餘 tick，會使下一次發射倒數縮短甚至立即發射。
   - 修正：`start()` 與 `abort()` 都將 `ticksLeft` 重設為完整倒數長度。

8. `src/gcsim/OxygenDistributor.java`
   - 原因：遇到第一個已滿、需求為零的氧氣槽就直接結束分配，後續有需求的槽無法取得氧氣。
   - 修正：略過該槽並繼續走訪其他 sink。

## 不確定之處

未執行編譯或測試，因題目明確要求不要執行 Gradle、編譯或測試；修正係依 `evidence/test-output.txt`、`evidence/game-log.txt` 與對應原始碼的控制流程判定。未發現其他未對應到失敗證據、且可在不改變既有行為下安全修正的問題。
