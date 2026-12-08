# 重力機器分支合併

## 修改的檔案與內容

- `port/GSMachineBlockEntity.java`：解決三處合併衝突。伺服器依 `gravityRadius + 2 × 擴充模組數` 即時計算有效範圍，並在重力模組啟用時於伺服器 tick 呼叫 `GSMachineFields.adjustFallDistances`，同時更新方塊的亮燈狀態。停用或供電不足時，該 tick 跳過墜落距離修正。
- 沿用視覺分支的 `Range`、`BubbleSize`、`ShowField`、`Active`、`StageN` 和 `SeedN` 更新欄位。區塊初次同步與後續更新封包都由 `handleUpdateTag` 讀取視覺狀態。客戶端的重力範圍初值為 8，收到整數 `Range` 時才更新，粒子與自由落體範圍查詢都使用這個值。更新封包直接套用視覺欄位，避免呼叫包含物品欄與儲能讀取的 `load`。
- 伺服器在當前 tick 更新機器狀態後，每五個 tick 檢查一次視覺資料，有變化時透過 `blockChanged` 排程封包。這條路徑同時同步重力範圍、護盾與輻射穩定器的氣泡，以及水耕作物的種子和生長階段。保留重力邊界粒子、集氣機粒子、水耕渲染邊界和行星護盾的隕石攔截。
- `ANSWER.md`：記錄合併依據和驗證範圍。

## 原版依據

- `TileEntityGravitationModule.java` 第 47–53、106–128 行。預設半徑為 8。機器在可處理、未停用且電力足夠時，從四個升級槽各計入最多一次半徑加成，每個擴充模組加 2。移植版的共同契約以可設定的 `gravityRadius` 為基值。
- `TileEntityGravitationModule.java` 第 35、123–128、142–167、339–345 行。處理週期為一個 tick。作用範圍在水平面延伸至 `±radius`，垂直方向從 `−4` 到 `+16`。墜落距離修正在有 Galacticraft 重力設定的世界走伺服器分支，涵蓋一般實體、排除 `IAntiGrav`，並將墜落距離下限設為零。現有的移植版 helper 負責世界、範圍、實體篩選及下限。
- `TileEntityGravitationModule.java` 第 88–97、259–262、277–279 行。原版藉由方塊實體封包傳送半徑；移植版的 `Range` 欄位由 `M3LogicBatch2GameTests.java` 第 126–144 行的整合契約指定。
- `TileEntityGravitationModule.java` 第 188–243 行。原版在客戶端、效果開啟時沿重力場邊緣產生 `CRIT_MAGIC`。合併保留視覺分支的 `ENCHANTED_HIT`、粒子邊界及 `active && showField` 條件。`TileEntityPlanetShield.java` 原始第 103、142 行亦顯示氣泡大小透過網路交給客戶端。

## 檢查與未驗證項目

- 靜態檢查確認三處衝突標記均已移除，更新標籤、封包產生、標籤接收與封包接收各有一份實作。對照現有 GameTest，預設半徑 8 加上一個擴充模組會在伺服器回傳 `Range = 10`，而兩次啟用狀態下的 tick 皆會呼叫墜落距離修正。
- 本次未執行 Gradle、編譯、GameTest 或遊戲。客戶端實際封包到達時序、粒子與渲染效果仍未驗證。原版粒子分支位於 Galacticraft 世界判斷內，移植版視覺分支則依啟用狀態與顯示開關決定是否繪製。
