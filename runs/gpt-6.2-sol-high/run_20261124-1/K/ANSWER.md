# W1 星球日夜與天空光照

## 原版依據

| 維度 | 原版行號與行為 |
| --- | --- |
| 月球 | `WorldProviderMoon.java` 45–47 行，日長 192,000 tick。 |
| 火星 | `WorldProviderMars.java` 46–48 行，日長 24,660 tick。56–58 行以世界天體角度計算星光。 |
| 金星 | `WorldProviderVenus.java` 80–82 行，日長 720,000 tick。96–98 行以世界天體角度計算星光。 |
| 小行星 | `WorldProviderAsteroids.java` 56–58 行，日長 0。60–62 行的 `isDaytime()` 固定回傳 `true`。70–72 行的天體角度固定為 `0.25F`。 |

`WorldProviderSpace.java` 59–67 行顯示共用更新會讀取世界時間，首次更新時嘗試取回已存 tick。179–194 行用星球自己的時間與日長計算天體角度，包含 partial tick、週期折回及餘弦平滑。火星與金星因此沿用月球已移植的共用時鐘。

## 修改檔案

- `port/PlanetClock.java` 將火星與金星納入旋轉時鐘，沿用時間存檔、伺服器與客戶端偏移同步及舊區塊補光。小行星由既有 `Level.getTimeOfDay(float)` 入口直接取得 `0.25F`，跳過日長取餘數及旋轉時鐘。模組端可用 `PlanetClock.isDaytime(Level)`，小行星固定回傳 `true`，其餘維度委派給 `Level.isDay()`。
- `port/dimension_type/mars.json` 與 `port/dimension_type/venus.json` 移除 `fixed_time` 並開啟 `has_skylight`。舊區塊載入時若沒有 `galacticraftcore:W1SkyLight`，既有載入事件會要求重新算光。已有正確光照的區塊在儲存時寫入標記。
- `port/PlanetClockProbe.java` 回報主世界與四個 W1 維度的日長、天體角度、天空暗度與兩種白天判定。月球沿用 `galacticraft.w1LightProbe`，火星與金星可分別用 `galacticraft.w1LightProbe.mars`、`galacticraft.w1LightProbe.venus` 指定取樣區塊。載入探針於補光事件處理後記錄標記與光照狀態。
- `ANSWER.md` 記錄原版依據、修改與驗證限制。

小行星沿用 JSON 的固定時間與無天空光照設定，因此引擎的 `Level.isDay()` 仍為 `false`，模組端查詢為 `true`。月球繼續走既有時鐘，主世界與其他維度沿用原版 `DimensionType` 的角度計算。既有 Mixin 已把角度查詢交給 `PlanetClock.timeOfDay`。其來源與設定的固定雜湊記載於 `Phase16-W1.gradle.txt` 原始 231–244 行。

## 檢查與限制

- 靜態核對原版摘錄、既有 Mixin 委派、計時與補光事件條件，以及維度 JSON 欄位。`W1MoonPlanetClockGameTests.java` 的註解指出 `WorldProviderSpace.createBiomeProvider` 會開啟天空光照。題附原版摘錄缺少該方法本體，天空光照這一點無法引用原版行號。
- 本題提供的模組端呼叫點只有探針。實際遊戲中的其他 Galacticraft 呼叫點是否需要接上 `PlanetClock.isDaytime(Level)`，無法從這些摘錄核對。
- 依題目要求，未執行 Gradle、編譯、GameTest 或遊戲。實際的客戶端同步、舊存檔補光與探針輸出尚未驗證。
