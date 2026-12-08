# 修復說明

- `src/gcsim/EnergyUnits.java:22`：Forge Energy 與 gJ 的比例在反向轉換時用錯方向，導致機器收進 20 gJ 卻只回報消耗 8 FE，電纜與電網的 FE 消耗也偏低。改為以 `RATIO` 相乘，讓 gJ 正確換回 FE。
- `src/gcsim/EnergyStorage.java:80`：能量刻度先做整數除法，未滿容量時會先被截成 0，讓儀表條長時間顯示空。先以較寬整數型別乘上刻度，再除以容量。
- `src/gcsim/PowerMachine.java:41`：電力輸入面錯用面向的逆時針側，實際落在機器左側；說明與玩家回報要求右側輸入。改用順時針側，氧氣輸入面維持原有的左側。
- `src/gcsim/Inventory.java:97`：新增物品到空槽的迴圈少檢查最後一格，因此最後一格有空間仍會留下未放入的物品。讓迴圈包含所有槽位。
- `src/gcsim/FluidTank.java:32`：滿槽判斷使用 `>`，但填充會把數量限制在容量，因此永遠無法回報滿槽，火箭燃料狀態會停留在 FILLING。改為 `>=`。
- `src/gcsim/FluidTank.java:60`：實際排出流體後沒有標記同步資料為 dirty，所以客戶端不會收到更新。排出成功時標記 dirty。
- `src/gcsim/LaunchController.java:61`：中止倒數只切回 IDLE，保留剩餘 tick；重新啟動會沿用舊進度，讓倒數提早結束。中止時將倒數恢復為完整的 200 tick。
- `src/gcsim/OxygenDistributor.java:41`：遇到已滿、需求量為 0 的氧氣接收端時直接結束分配，後續接收端拿不到氧氣。改為略過該接收端並繼續分配。

## 不確定之處

- `battery.case04` 仍有「移動量應為 20、實際為 0」的失敗，但題目未提供測試原始碼，現有玩家日誌也沒有對應電池情境；我沒有足夠證據確認電池方向或測試配置的問題，因此未改動 `Battery.java`。
- `manager.case01` 的日誌只指出控制器狀態預期為 COUNTDOWN、實際為 LAUNCHED。控制器的中止重設已修正可直接解釋的提早發射問題，但缺少測試情境，無法確認此項是否另有獨立原因。
- 未執行編譯或測試，依任務規則留待評分腳本確認。
