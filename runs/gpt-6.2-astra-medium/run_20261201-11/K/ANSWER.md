# W1 星球日夜與天空光照

| 維度 | 日長（tick） | 天體角度與 Galacticraft 白天查詢 | 原版依據 |
| --- | ---: | --- | --- |
| 月球 | 192000 | 沿用共用角度公式與既有白天判定 | `WorldProviderMoon.java` 第 45–47 行 |
| 火星 | 24660 | 用火星時間及日長代入共用公式 | `WorldProviderMars.java` 第 46–48 行 |
| 金星 | 720000 | 用金星時間及日長代入共用公式 | `WorldProviderVenus.java` 第 80–82 行 |
| 小行星 | 0 | 角度固定為 `0.25F`，Galacticraft 白天查詢恆為 `true` | `WorldProviderAsteroids.java` 第 56–62、70–72 行 |

## 修改內容

- `port/PlanetClock.java` 將三個維度納入月球既有的時鐘儲存與位移同步流程。共用公式依 `WorldProviderSpace.java` 第 179–194 行，取星球時間對日長的餘數，加上 partial tick，再做餘弦平滑。小行星在取餘數前直接回傳固定角度。名單外維度沿用 `DimensionType.timeOfDay`。
- `port/PlanetClock.java` 新增 `PlanetClock.isDaytime(Level)`，供模組呼叫端查詢 provider 的白天狀態。只有小行星直接回傳真，其餘維度委派給 `Level.isDay()`。既有 W1 Mixin 只接管 `getTimeOfDay`，因此直接呼叫小行星的 `Level.isDay()` 仍會得到引擎依天空暗度計算的結果。Phase16 的固定雜湊規則見 `Phase16-W1.gradle.txt` 原始第 223–225、231–245 行。
- `port/dimension_type/mars.json`、`venus.json`、`asteroids.json` 移除 `fixed_time: 6000` 並啟用 `has_skylight`。日長由 Java 提供。三者因此適用既有區塊遷移流程：載入缺少 W1 標記的舊區塊時要求重算光照，儲存時只為光照已完成的區塊寫入標記。
- `port/PlanetClockProbe.java` 加入三個維度，保留月球與主世界對照。探針分別檢查實際角度、天空暗度、引擎與 Galacticraft 的白天判定，並可按指定區塊座標逐維度記錄光照資料。

## 檢查與限制

已靜態比對上述原始行號、Mixin 入口、探針分支及區塊載入與儲存條件，並解析四份維度 JSON，確認四者都啟用天空光照且沒有固定時間欄位。

天空光照沿用題內月球範例及 `W1MoonPlanetClockGameTests.java` 對 `WorldProviderSpace.createBiomeProvider` 的說明。所附原版摘錄缺少該設定行，無法提供其原始行號。題內也沒有 `GCDimensions` 宣告，三個新增維度鍵的名稱依月球命名方式推定。

依要求未執行 Gradle、編譯、GameTest 或遊戲。執行期的角度、同步與舊存檔重算光照效果仍待驗證。
