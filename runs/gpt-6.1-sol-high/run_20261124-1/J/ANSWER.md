# 合併結果

已解決 `port/GSMachineBlockEntity.java` 的三處合併衝突，保留邏輯與視覺分支的獨立功能。除本說明外，只修改這個有衝突標記的工作檔；分支副本、原版、消費端與測試均未修改。

## 原因與依據

- `original/TileEntityGravitationModule.java:106–115`：作用受停用及供電條件控制，基本半徑為 8，每個擴展模組增加 2。合併後伺服器仍由 `gravityRadius + 2 * upgrades(...)` 計算範圍；客戶端使用伺服器同步值，避免依賴未同步的升級物品欄。
- 同檔 `142–165`：重力作用區域的垂直範圍為 Y−4 至 Y+16，查詢所有 Entity，於伺服器修正落距並將負值截為零。保留邏輯分支在重力機器 `active` 時呼叫 `GSMachineFields.adjustFallDistances`，不把這個作用綁到視覺同步的五 tick 節流。
- 同檔 `188–241`：客戶端粒子沿重力作用區域邊界繪製。保留視覺分支的客戶端 tick、顯示開關與粒子繪製，並讓粒子和 `GSMachineFields.inGravityField` 都透過同一個 `gravityRange()` 取得同步範圍。
- 同檔 `88–96`：原版具有更新封包及接收後套用資料的路徑。合併後保留明確的 `onDataPacket → handleUpdateTag` 路徑，區塊初始更新與後續封包共用解碼方法。
- `original/TileEntityPlanetShield.java` 原始行號 `103、125–142`：護盾氣泡大小也必須傳給客戶端。因此不能採用只允許重力機器產生更新封包的版本。
- `port/M3LogicBatch2GameTests.java:137–140` 明確要求擴展後 `getUpdateTag().getInt("Range") == 10`。採用既有視覺封包的 `Range` 鍵，移除分歧的 `GravityRange` 格式；未放寬或修改任何斷言。

## 修改內容

- 統一使用 `syncedGravityRange`（初始值 8），移除重複的 `clientRange`。伺服器端用它記錄最近通知的範圍，客戶端用它保存收到的範圍；伺服器的實際計算仍即時讀取升級。
- 保留一組 `getUpdateTag`、`getUpdatePacket`、`handleUpdateTag` 及 `onDataPacket`。所有機器均能傳送視覺封包，保留 `BubbleSize`、`ShowField`、`Active`、`Range`、`StageN`、`SeedN`。重力機器僅在封包含 `Range` 時更新範圍快取。
- 保留五 tick 的 `syncVisual`、氣體收集器效果、作物階段推算與水耕渲染包圍盒，以及原有氣泡追蹤生命週期。
- 每次伺服器 tick 計算 `active` 後仍執行視覺同步；重力機器另外保留亮燈狀態、範圍變更時的 `sendBlockUpdated(..., 2)`，以及啟用時的落距修正。範圍變更通知不必等待五 tick。

## 檢查與未驗證事項

- 僅進行必要行段的靜態檢閱與文字搜尋：確認三處衝突標記全數移除、更新方法各保留一份，且沒有殘留 `"GravityRange"` 鍵或 `clientRange` 欄位。
- 對照現有範圍同步、落距修正及截零測試的契約，並檢閱場域與渲染消費端；這是原始碼對照，不代表測試通過。
- 依指示未執行 Gradle、編譯、GameTest、回歸工具或遊戲，故編譯相容性及實際客戶端封包／畫面效果尚未動態驗證。
- 原版 `123–127` 透過 `processTicks` 驅動 `smeltItem`；本次保留邏輯分支及現有整合契約的啟用 tick 修正方式（測試 `191–200` 要求一次 tick 即修正落距），未額外重設整個機器的處理週期。不能據此宣稱整體排程與原版完全等價。
