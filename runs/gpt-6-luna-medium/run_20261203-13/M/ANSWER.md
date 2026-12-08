# M 題作答

## 根本原因

修改前 `src/mcsim/LevelLightView.java:23` 的 `isSkyVisible` 直接以 `engine.getSkyLevel(pos)` 是否達到 15 判斷天空可見度。`LightEngine.onBlockChanged`（`src/mcsim/LightEngine.java:76-78`）只會將天空柱重算排入佇列；實際重算在 tick 的 `runUpdates` 執行，且每 tick 受更新預算限制。太陽能板的 `countClearCells`（`src/mcsim/SolarPanel.java:29-35`）因此可能在重算前讀到舊天空光，造成擋板剛放下時仍算作可發電。伺服器負載或佇列中的工作量影響重算何時完成，所以錯誤只會偶爾出現；等到佇列處理完，結果又會正確。

## 修法

`LevelLightView.isSkyVisible` 改用 `ChunkSource.heightAt` 的即時高度索引判定：位置在世界底部以下時回傳不可見；其他情況只有該柱最高吸光方塊嚴格低於查詢位置時才可見。`HeightMap` 會在方塊替換時同步更新，因此遮擋物放置或移除後，此查詢立即反映新狀態；天空光的排程與其他光照行為仍照常處理。

## 不確定之處

未執行編譯或測試（依任務要求交由評分腳本處理）。此判定沿用高度索引所追蹤的「吸收任何光」定義，與原天空光柱計算中 opacity 大於零會降低天空光的行為一致。
