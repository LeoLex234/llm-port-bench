# 修正說明

## 1. FE 回傳換算方向錯誤

`src/gcsim/EnergyUnits.java:22`（修改前）：`toForge` 把 gJ 除以每 gJ 所含的 FE，造成實際消耗量被縮小；例如 20 gJ 只回報 8 FE，而不是 50 FE。改為乘上 `RATIO` 後再四捨五入，讓 Forge 電纜與網路正確回報 FE 消耗量。

## 2. 機器電力輸入面左右顛倒

`src/gcsim/PowerMachine.java:41`（修改前）：電力接面使用逆時針方向，和「面向機器正面時位於右側」的設計相反；機器朝北時因此錯誤地接受西側、拒絕東側輸入，也連帶影響電纜與電池放電。將電力輸入面改為 `facing.getClockWise()`；氧氣接面仍保留在逆時針的左側。

## 3. 物品欄最後一格永遠不會被填入

`src/gcsim/Inventory.java:97`（修改前）：尋找空格的迴圈條件是 `i < slots.length - 1`，漏掉最後一個槽位，導致仍有可用空間時物品卻被當成剩餘物退回。迴圈改為走訪到 `i < slots.length`，讓貨物裝載與快速搬移能使用全部槽位。

## 4. 滿液槽判斷永遠無法成立

`src/gcsim/FluidTank.java:32`（修改前）：液量已被限制在不超過容量，但 `isFull()` 卻要求 `amount > capacity`，所以裝滿時仍顯示 `FILLING`。條件改為 `amount >= capacity`，使火箭燃料狀態與面板正確顯示 `FULL`。

## 5. 液槽排出後沒有標記同步資料已變更

`src/gcsim/FluidTank.java:61`（修改前）：實際 `drain` 只扣除液量，未設定 `dirty`，同步中心因此不會把來源液槽的新數值送到客戶端。成功且非模擬的排出現在會設定 `dirty = true`，修正地面燃料槽畫面與排液同步封包。

## 6. 能量刻度因整數除法總是過早歸零

`src/gcsim/EnergyStorage.java:80`（修改前）：先計算 `energy / capacity`，未滿時整數結果皆為 0，令半滿或部分充能的能量條完全空白。改為先以 `long` 計算 `energy * scale` 再除以容量，保留正確比例並避免中間乘法溢位。

## 7. 中止倒數沒有恢復完整倒數時間

`src/gcsim/LaunchController.java:61`（修改前）：`abort()` 只切回 `IDLE`，保留已消耗的 `ticksLeft`；再次啟動便從舊進度繼續，可能提早發射。中止時同步把 `ticksLeft` 重設為 `COUNTDOWN_TICKS`，使重新啟動一定從 10 秒開始。

## 8. 氧氣分配遇到已滿接收端便提前結束

`src/gcsim/OxygenDistributor.java:41`（修改前）：某個接收端需求為 0 時直接 `return`，使它後方仍缺氧的接收端完全拿不到氧氣。改為 `continue` 跳過無需求的接收端，繼續按註冊順序供應其餘接收端。

## 不確定之處

玩家提到的氧氣收集器每週期最多 20 mB、青銅錠配方產出 2 個，以及倒數顯示在開始時維持 10 秒一段時間，分別符合程式中的明確上限、配方與向上取整秒數設計；現有失敗證據也沒有指向它們，因此未修改。依任務限制未執行編譯或測試，最終結果由評分腳本驗證。
