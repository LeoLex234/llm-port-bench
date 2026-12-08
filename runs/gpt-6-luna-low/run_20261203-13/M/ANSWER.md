# 修正說明

## 問題

`solar.nineClearCellsAfterBaffleSameTick` 在兩次紀錄中都失敗：擋板放置後同一 tick，太陽能板仍計為 9 格可見天空，預期為 8 格。`canSeeSky` 原本以光照快取判斷；光照更新排隊並受每 tick 預算限制，所以方塊狀態已改變時快取可能尚未更新。

## 修改

修改 `src/mcsim/LevelLightView.java` 的 `isSkyVisible`，改用同步維護的欄位高度索引判斷：只有位置的 Y 高於該欄最高吸光方塊（等價於 `heightAt <= y`）才回傳可見。這使方塊放置或移除後的天空可見性立即反映目前方塊狀態，也讓部分吸光但不完全阻光的方塊仍算作遮擋。

## 檢查

- 閱讀 `evidence/test-output.txt` 及 `evidence/game-log.txt`，確認失敗案例與其同 tick 情境。
- 靜態檢視 `LevelLightView`、`HeightMap`、`ChunkSource`、`World`、`LightEngine` 和太陽能板相關邏輯。
- 未執行 Gradle、編譯或測試，依任務要求保留驗證待辦。

## 未完成／不確定

尚未執行 GameTest，需後續確認同 tick 擋板案例及既有天空可見性案例通過。
