# 修復說明

## 根本原因

修改前 `src/mcsim/SolarPanel.java:33` 的 `countClearCells()` 透過
`world.canSeeSky(...)` 判斷遮擋；該呼叫在修改前會走到
`src/mcsim/LevelLightView.java:23`，讀取 `LightEngine` 尚未必完成的天空光快取。

放置擋板時，`src/mcsim/World.java:78` 會通知光照引擎，而修改前的
`src/mcsim/LightEngine.java:77` 只把天空欄位加入佇列；佇列要等世界 tick 結尾，且受每 tick
更新預算限制才處理。因此若讀取發電量時該任務尚未處理，快取仍是 9 格全開；若任務已被
處理，則會看到正確的 8 格。伺服器卡頓或佇列負載改變了這個時序，所以錯誤是偶發的。

## 修法

`src/mcsim/SolarPanel.java` 的 `countClearCells()` 改用 `World.getHeight()` 判斷每格上方是否
有吸光方塊。高度索引會在 `Chunk.setState()` 同步更新，因此擋板放下的同一 tick 就會反映
在太陽能板輸出；一般光照引擎仍可依原本的預算分批更新，不會被迫同步清空整個光照佇列。

## 不確定之處

- 依任務規則未執行編譯或測試；本次只根據提供的輸出與原始碼完成修正。
- 未修改其他使用 `World.canSeeSky()` 的系統；本題要求的是太陽能板的同 tick 發電判定，若
  其他系統也需要同 tick 的天空可見性，可能需要另行決定是否把該 API 一併改成同步判定。
