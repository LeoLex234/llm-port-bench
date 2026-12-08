# 合併結果

- `port/GSMachineBlockEntity.java`：解決三處衝突。伺服器繼續由基礎半徑及擴展模組計算範圍，客戶端使用視覺封包的 `Range`；保留範圍變更時立即通知、啟用時的墜落距離修正，以及五 tick 的視覺同步、粒子、作物與泡泡資料。所有機器仍可取得視覺更新封包，並由 `onDataPacket` 交給同一個 `handleUpdateTag` 處理。
- `ANSWER.md`：記錄依據與限制。

# 依據

- `original/TileEntityGravitationModule.java:106-128`：有能源且未停用時，基礎半徑為 8，每個擴展模組增加 2，處理週期結束時呼叫 `smeltItem`。
- `original/TileEntityGravitationModule.java:142-158`：作用範圍使用重力半徑，墜落距離修正在伺服器執行；第 188-194 行在客戶端顯示範圍粒子。
- `original/TileEntityGravitationModule.java:88-96`：更新封包攜帶資料並於接收時讀取；第 276-280 行寫入半徑和其他狀態。移植版現有整合契約 `port/M3LogicBatch2GameTests.java:137-140` 指定範圍欄位為 `Range`，因此保留視覺分支的封包格式。

# 檢查與不確定之處

- 靜態檢查已確認衝突標記移除，並對照兩分支、消費端與現有整合契約；依題目要求未執行 Gradle、編譯或測試。
- 原版在處理週期結束時透過 `smeltItem` 修正墜落距離；邏輯分支及現有測試則要求啟用後每次伺服器 tick 修正。本次保留既有分支及測試契約，兩者時機差異仍需後續釐清。
- 封包與渲染行為尚未經執行驗證。
