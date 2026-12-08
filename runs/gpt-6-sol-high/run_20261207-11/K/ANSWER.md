# W1：星球日夜與天空光照

## 原因與原版依據

- 原版 `WorldProviderMars.java` 第 45–48 行的日長是 24660 tick；`WorldProviderVenus.java` 第 79–82 行是 720000 tick。兩者繼承 `WorldProviderSpace.java` 第 179–193 行的天體角度公式；移植版先前只讓月球使用星球時鐘，火星、金星又被維度 JSON 的 `fixed_time` 鎖在固定時間。
- `WorldProviderAsteroids.java` 第 55–62 行將日長設為 0 並令 `isDaytime()` 恆為 true，第 69–72 行直接將天體角度設為 `0.25F`。因此小行星不能用共用公式除以日長，也不能用一般的 `Level.isDay()` 代表 Galacticraft provider 的白天查詢。
- `WorldProviderMoon.java` 第 44–47 行的 192000 tick 日長與既有月球實作一致，保留不變。天空光照設定沿用已完成的 `port/dimension_type/moon.json` 範例；三個待修維度原本的 JSON 都關閉 `has_skylight`，舊區塊則需走既有的重照明標記機制。

## 修改內容

- `port/PlanetClock.java`：加入火星、金星和小行星的日長及時鐘管轄；小行星角度固定回傳 `0.25F`；新增 `isDaytime(Level)`，在小行星回傳 true，其餘維度沿用 `Level.isDay()`。既有月球角度、時鐘恢復、跳時與區塊重照明邏輯不變；不在名單內的維度仍走原有時間路徑。
- `port/PlanetClockProbe.java`：將時間與光照觀察擴及四個星球，並分別記錄原生 `isDay()` 與 Galacticraft 白天查詢；小行星以原版固定角度作為預期值。
- `port/dimension_type/{mars,venus,asteroids}.json`：移除 `fixed_time`，將 `has_skylight` 設為 true；其他維度設定未改。

## 檢查與不確定之處

- 已重新檢視修改後的 Java 相關段落，並確認三份目標 JSON 均為 `has_skylight: true` 且不再有 `fixed_time`。
- 依本題限制，沒有執行 Gradle、編譯、GameTest 或遊戲。`GCDimensions` 中三個新引用的名稱及執行時天空光照結果仍待在完整專案中驗證。
- 本題只允許修改指定檔案；新增的 `PlanetClock.isDaytime(Level)` 提供模組端查詢入口，其他模組端呼叫點若仍直接使用 `Level.isDay()`，需在完整專案中另行接入。
