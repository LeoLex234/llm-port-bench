# 太陽能板發電量修正

## 根本原因

- 修改前的 `src/mcsim/SolarPanel.java:33` 用 `world.canSeeSky` 判斷每格是否受遮擋。這個查詢經 `src/mcsim/World.java:105–106` 呼叫 `src/mcsim/LevelLightView.java:22–23`，讀取光照引擎儲存的天空光值（`src/mcsim/LightEngine.java:46–55`）。
- 放置擋板時，`src/mcsim/LightEngine.java:76–77` 將該欄的重算工作排入佇列。`src/mcsim/World.java:119` 在每個 tick 結束時按預算處理佇列。如果量測發生在該欄重算前，快取會保留原本的滿天空光，回報 9 格。該欄先重算的話就會回報 8 格。佇列積壓會拉長這段時間。

## 修法

- `src/mcsim/SolarPanel.java` 的 `countClearCells()` 逐一比較九格正上方的 Y 座標與各自欄位的 `World.getHeight(x, z)`。這個高度是最高吸光方塊上方的第一個 Y，且在寫入方塊時同步更新。因此緊貼電池格上方或更高處的吸光擋板都會立即影響該格，移除擋板也會立即反映下一個吸光方塊的位置。

## 檢查與不確定之處

- 靜態核對了方塊寫入、高度圖查詢及發電呼叫路徑，並檢查了透明方塊、直接相鄰的擋板與跨區塊查詢的判斷。依題目要求，未執行 Gradle、編譯或測試。
- 測試原始碼未提供，無法確認兩次執行在量測前各自處理了哪些光照工作。玩家回報中的作物生長與怪物生成延遲是否符合預期，也無法從這份紀錄判定。
