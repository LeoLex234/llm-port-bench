# W1｜星球日夜與天空光照

火星和金星已接入月球使用的星球時鐘、客戶端時間偏移同步與舊區塊補光流程。小行星的 `Level.getTimeOfDay(float)` 固定回傳 `0.25F`，Galacticraft 的 `PlanetClock.isDaytime(Level)` 在小行星固定回傳 `true`。

## 原版依據

| 維度 | 原版檔案與行號 | 移植行為 |
| --- | --- | --- |
| 月球 | `WorldProviderMoon.java` 44–47 | 日長維持 192,000 tick。 |
| 火星 | `WorldProviderMars.java` 45–48 | 日長為 24,660 tick。 |
| 金星 | `WorldProviderVenus.java` 79–82 | 日長為 720,000 tick。 |
| 小行星 | `WorldProviderAsteroids.java` 55–62、69–72 | 日長為 `0L`，provider 判定永遠是白天，天體角度固定為 `0.25F`。 |

`WorldProviderSpace.java` 原始第 59–67 行顯示伺服端讀取共用時間並在第一個 tick 讀取已儲存的計數。第 179–194 行從 provider 時間對各自日長取餘數，納入 partial tick，再用餘弦調整角度。火星和金星沿用月球已移植的公式與存檔流程。天空光照部分依據 `W1MoonPlanetClockGameTests.java` 第 45–46 行對原版 `WorldProviderSpace.createBiomeProvider` 的說明及月球設定。題附原版摘錄缺少該方法，無法引用其原始行號。

## 修改的檔案

- `port/PlanetClock.java` 加入火星與金星日長。兩者載入舊區塊時，既有 W1 流程將缺少標記的區塊標為需要重新計算光照，並在光照正確後寫入標記。小行星走固定角度分支，不參與時鐘儲存、同步或補光。`PlanetClock.isDaytime(Level)` 提供模組端查詢，其他維度委派給 `Level.isDay()`。
- `port/dimension_type/mars.json` 和 `port/dimension_type/venus.json` 移除 `fixed_time` 並啟用 `has_skylight`。
- `port/PlanetClockProbe.java` 核對主世界及四個太空維度的日長，並回報角度、天空暗度與白天判定。舊區塊探針可透過 `galacticraft.w1LightProbeDimension` 指定 `mars` 或 `venus`，預設為 `moon`。
- `ANSWER.md` 記錄原版依據、變更與驗證範圍。

小行星保留維度 JSON 的固定時間旗標及無天空光照設定。實際天體角度由既有 W1 Mixin 委派給 `PlanetClock.timeOfDay` 取得。`Level.isDay()` 仍遵循 Minecraft 的固定時間規則。題附檔案中只有探針可接上新的模組端查詢。Mixin、Phase 16 與 GameTest 檔案維持原樣。

## 檢查與待驗證項目

已靜態比對四個 provider 的日長、共用角度公式、小行星的兩個覆寫、既有 Mixin 的委派、補光條件及維度 JSON 欄位。依任務限制未執行 Gradle、編譯、GameTest 或遊戲。客戶端同步、舊存檔實際補光及完整專案內的模組端呼叫仍待執行驗證。
