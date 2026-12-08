# W1 星球日夜與天空光照

| 維度 | 原版依據（左欄原始行號） | 移植結果 |
| --- | --- | --- |
| 月球 | `WorldProviderMoon.java` 45–47 | 保留 192000 tick 的日長與既有時鐘。 |
| 火星 | `WorldProviderMars.java` 46–48 | 使用 24660 tick 的日長，解除正午固定時間並啟用天空光照。 |
| 金星 | `WorldProviderVenus.java` 80–82 | 使用 720000 tick 的日長，解除正午固定時間並啟用天空光照。 |
| 小行星 | `WorldProviderAsteroids.java` 56–62、70–72 | 日長為 0，角度固定為 `0.25F`，Galacticraft 的白天查詢固定回傳 `true`。 |

`WorldProviderSpace.java` 59–67 顯示共用 provider 在伺服器端以世界時間更新，首次更新會讀取保存的 tick。179–194 以 provider 時間和體別日長計算天體角度，再套用餘弦平滑。火星和金星沿用月球的存檔、偏移同步、時間跳躍處理及角度公式。開啟天空光照的依據是題目提供的月球移植範例與驗證參考（`W1MoonPlanetClockGameTests.java` 45–46），其中註解指向共用 provider 的 `createBiomeProvider`。提供的原版摘錄未包含該方法，無法引用其原始行號。

## 修改的檔案

- `port/PlanetClock.java` 將火星、金星加入有正日長的維度表。原有區塊載入處理會將尚無 W1 標記的舊區塊標為需要重算光照，光照正確後才在儲存時寫入標記。小行星在角度入口直接回傳常數，不經日長取模，也不建立週期時鐘。模組端可透過 `PlanetClock.isDaytime(Level)` 取得 provider 語意，其他維度沿用 `Level.isDay()`。
- `port/dimension_type/mars.json`、`port/dimension_type/venus.json` 移除 `fixed_time` 並啟用 `has_skylight`。
- `port/dimension_type/asteroids.json` 移除舊的正午固定值，由現有 W1 角度入口實作原版常數，保留既有的無天空光照設定。
- `port/PlanetClockProbe.java` 加入火星、金星與小行星的時間報告，同時列出原生 `Level.isDay()` 和模組端白天查詢。指定區塊時，比照月球採樣火星與金星的天空光照並記錄舊區塊標記。
- `ANSWER.md` 記錄依據、修改和驗證範圍。

## 檢查與限制

靜態對照四個 provider 的原始行號、時鐘和探針的呼叫路徑，以及維度 JSON 的時間與光照欄位。既有的 W1 Mixin 仍只委派 `getTimeOfDay(float)`，因此小行星的固定白天語意由模組端查詢提供。允許修改的檔案中，只有探針使用新查詢，摘要未能驗證完整專案內是否有其他呼叫端需要改用它。

依題目限制，未執行 Gradle、編譯、GameTest 或遊戲。舊存檔補光、客戶端偏移同步與執行期 Mixin 套用仍待實機驗證。
