# W1 星球日夜與天空光照

火星與金星原先同時受兩個設定影響：維度 JSON 把時間固定在 6000，移植版時鐘也只登錄月球。現在火星每 24,660 tick、金星每 720,000 tick 完成一個日夜週期。小行星使用原版獨立定義的固定角度與白天判定。

## 原版依據

| 維度 | 1.12.2 原始檔與行號 | 移植行為 |
| --- | --- | --- |
| 月球 | `WorldProviderMoon.java` 第 45–47 行 | 日長 192,000 tick，沿用既有時鐘。 |
| 火星 | `WorldProviderMars.java` 第 46–48、55–67 行 | 日長 24,660 tick。原版星光亮度也讀取世界的天體角度。 |
| 金星 | `WorldProviderVenus.java` 第 80–82、95–107 行 | 日長 720,000 tick。原版星光亮度同樣隨天體角度變化。 |
| 小行星 | `WorldProviderAsteroids.java` 第 56–62、69–72 行 | 日長為 0，`isDaytime()` 恆為真，天體角度恆為 `0.25F`。三者可獨立查詢。 |

`WorldProviderSpace.java` 第 47 行由各天體提供日長，第 179–194 行以 `getWorldTime()` 對日長取餘數，加上部分 tick，再以餘弦平滑角度。火星和金星因此共用月球已有的行星時間、偏移存檔和客戶端同步流程。小行星在取餘數前直接回傳角度，避開零日長運算。

## 修改檔案

| 檔案 | 修改內容 |
| --- | --- |
| `port/PlanetClock.java` | 登錄火星、金星的日長。既有 Mixin 經由 `timeOfDay` 取得三個週期天體的角度或小行星的固定角度，其餘維度沿用 `DimensionType.timeOfDay`。新增 `isDaytime(Level)` 供 Galacticraft 查詢，小行星回傳真，其餘委派給 `Level.isDay()`。四個天體共用舊區塊重照與幻翼生成防護。 |
| `port/dimension_type/mars.json` | 移除 `fixed_time`，啟用 `has_skylight`。 |
| `port/dimension_type/venus.json` | 移除 `fixed_time`，啟用 `has_skylight`。 |
| `port/dimension_type/asteroids.json` | 啟用 `has_skylight`，保留既有 `fixed_time: 6000`。遊戲取得的精確角度由 `PlanetClock.timeOfDay` 提供。 |
| `port/PlanetClockProbe.java` | 以主世界為對照，分別核對四個天體的角度、天空暗度、原生與模組白天判定。指定光照座標時，逐維度記錄舊區塊標記、天空光層與地表上下的亮度。取樣後只解除探針新增的強制載入。 |
| `ANSWER.md` | 記錄本次修改、原始行號與驗證範圍。 |

舊區塊可能已存有 `isLightOn=true`，卻缺少天空光層。載入啟用天空光的 W1 區塊時，若缺少 `galacticraftcore:W1SkyLight` 標記，便呼叫 `setLightCorrect(false)` 讓光照引擎重算。只有光照正確時才在存檔寫入標記，之後載入即可跳過這次遷移。

## 已核對與未驗證事項

- 已以靜態閱讀核對原版數值、固定角度分支、其他維度的回退路徑、三份 JSON 的設定，以及區塊標記的讀寫條件。`W1MoonPlanetClockGameTests.java` 的月球範例也明列天空光與非固定時間的要求。
- `Phase16-W1.gradle.txt` 歷史摘錄第 223–235、238–249 行記載 W1 Mixin 原始碼與設定的雜湊限制。既有 Mixin 只接管 `getTimeOfDay`。小行星直接呼叫原生 `Level.isDay()` 仍會因固定時間而得到假；需要原版 provider 語意的模組呼叫端應使用 `PlanetClock.isDaytime(level)`。本題提供的檔案中，探針已接用此入口。
- 原版摘錄未包含 `WorldProviderSpace.createBiomeProvider` 設定天空光的原始行號。天空光處理以題目所附月球驗證範例及其對共用 provider 的註解為依據。
- 依題意僅做靜態核對，未執行 Gradle、編譯、GameTest、探針或遊戲。題目副本未提供 `GCDimensions` 宣告或實際舊存檔，維度常數的編譯整合與舊地形重照後的實測亮度仍待驗證。
