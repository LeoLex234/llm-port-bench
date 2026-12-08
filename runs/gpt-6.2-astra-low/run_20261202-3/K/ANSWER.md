# W1 星球日夜與天空光照

## 修改與原版依據

| 維度 | 原版副本與原始行號 | 移植行為 |
| --- | --- | --- |
| 月球 | WorldProviderMoon.java 45–47 | 保留每個週期 192000 tick，作為共用時鐘的對照。 |
| 火星 | WorldProviderMars.java 46–48 | 每個週期 24660 tick。 |
| 金星 | WorldProviderVenus.java 80–82 | 每個週期 720000 tick。 |
| 小行星 | WorldProviderAsteroids.java 56–62、69–72 | 日長為 0，天體角度恆為 0.25F，Galacticraft 的白天查詢恆為 true。 |

- `port/PlanetClock.java` 將三個維度接入既有時鐘。WorldProviderSpace.java 59–67 在伺服器端讀取時間與保存狀態，179–194 取星球時間對日長的餘數，納入 partial tick，再以餘弦平滑角度。火星與金星沿用月球的存檔、偏移同步及角度公式。小行星在進入公式前直接回傳常數，避免對零取餘數。未列入的維度沿用 DimensionType 的角度。
- `port/dimension_type/mars.json`、`port/dimension_type/venus.json`、`port/dimension_type/asteroids.json` 移除 fixed_time 並開啟 has_skylight。日長由 Java 提供。三者沿用月球的區塊修復流程：載入缺少 W1 標記的舊區塊時清除 lightCorrect，光照完成後才在儲存時寫入標記。天空光照依據為題附月球範例及 W1MoonPlanetClockGameTests.java 45–46 的說明；WorldProviderSpace.java 摘錄未收錄 createBiomeProvider 設定天空光照的原始行。
- `port/PlanetClockProbe.java` 對主世界與四個星球讀取實際角度、天空暗度及原生 isDay()，並記錄 Galacticraft 的 isDaytime()。小行星的預期角度與白天值直接取原版常數。指定區塊座標時，探針會在四個星球採樣天空光照，並以維度名稱區分紀錄。

## 限制與檢查

Phase16-W1.gradle.txt 原始行 223–225、231–235、238–244 固定既有 Mixin 與設定的雜湊。該 Mixin 的入口只涵蓋 getTimeOfDay。小行星的原生 Level.isDay() 仍按天空暗度判定，可能為 false；模組呼叫 PlanetClock.isDaytime(level) 才取得原版 provider 的 true。其他維度的模組查詢委派給 Level.isDay()。

已靜態核對日長常數、小行星分支與 JSON 欄位。本次未執行 Gradle、編譯、GameTest 或遊戲；伺服器與用戶端同步、舊區塊實際重照及重新載入後的結果均未實測。
