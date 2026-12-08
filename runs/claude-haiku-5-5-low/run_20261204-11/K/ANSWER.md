# W1：火星、金星、小行星的星球日夜與天空光照

## 原因與依據

| 維度 | 原版依據 | 原版行為 |
|---|---|---|
| 月球 | `WorldProviderMoon.java` 45–47 行 `getDayLength` | 192000 |
| 火星 | `WorldProviderMars.java` 46–48 行 `getDayLength` | 24660 |
| 金星 | `WorldProviderVenus.java` 80–82 行 `getDayLength` | 720000 |
| 小行星 | `WorldProviderAsteroids.java` 56–58 行 `getDayLength` 回傳 0；70–72 行 `func_76563_a` 覆寫為常數 0.25F | 天體角度固定 0.25 |

- 原版共用實作 `WorldProviderSpace.java` 179–193 行 `func_76563_a`（即 `calculateCelestialAngle`）以 `getDayLength()` 計算角度。`PlanetClock.celestialAngle` 與之逐行相同。
- 小行星的 `getDayLength` 為 0，若走共用公式會除以零，因此原版以 `func_76563_a` 覆寫為常數 0.25F（`WorldProviderAsteroids.java` 70–72 行）。移植端以 `fixed_time: 6000` 保留此常數：1.20.1 的 `DimensionType.timeOfDay` 在固定時間下得到 6000/24000 = 0.25，與原版相同。
- 小行星 `isDaytime()` 原版恆為 true（`WorldProviderAsteroids.java` 60–62 行）。
- 天空光照：月球的 `has_skylight` 已為 true，且 `W1MoonPlanetClockGameTests.java` 註解指出 `WorldProviderSpace.createBiomeProvider` 設定 hasSkyLight。火星、金星、小行星原本都是 `has_skylight: false`，因此改為 true。

## 修改內容

1. `port/PlanetClock.java`
   - `DAY_LENGTHS` 由只含月球擴充為月球 192000、火星 24660、金星 720000。
   - 更新註解，移除「Step B 只有月球」的敘述。
   - 小行星不加入白名單：`dayLength` 為 0 時 `timeOfDay` 退回 `dimensionType().timeOfDay(dayTime())`，即固定 0.25。
   - 其他邏輯（時間偏移、存檔、指令跳轉、幻翼阻擋、光照修復）未改動，對月球與其他維度維持原行為。
2. `port/dimension_type/mars.json`：移除 `fixed_time: 6000`，`has_skylight` 改為 true。
3. `port/dimension_type/venus.json`：移除 `fixed_time: 6000`，`has_skylight` 改為 true。
4. `port/dimension_type/asteroids.json`：保留 `fixed_time: 6000`（對應原版常數 0.25 角度），`has_skylight` 改為 true。

未修改：`PlanetClockProbe.java`、Mixin 與白名單、`mixins.galacticraftcore.w1.json`、Phase16 閘門、測試檔。

## 不確定之處

- **未驗證 `GCDimensions.MARS` / `GCDimensions.VENUS` 常數存在**：`GCDimensions.java` 不在本題資料夾中。`PlanetClock.java` 中月球的 `GCDimensions.MOON` 已存在，但火星與金星的常數名稱是依慣例推定，需在編譯時確認。
- **小行星的 `isDaytime` 無法在本題允許的檔案中實作**：原版恆為 true，但移植版的 `Level.isDay()` 在 `fixed_time` 下為 false。且 0.25 的角度會使天空變暗值為 5，同樣判定為夜。若模組端的白天查詢需要與原版一致，需要在允許範圍外的程式碼處理，本題無法完成。
- **`has_skylight` 的依據**：原版 `WorldProviderSpace` 的 `hasSkyLight` 設定（對應 `func_191066_m`）不在本題摘錄中，火星、金星、小行星的 true 是依共用基底與題目「舊地形缺少天空光照」的敘述推定，未直接看到原版程式碼。
- **未執行任何編譯或測試**（依題目限制）。
- 現有的 `W1MoonPlanetClockGameTests.java` 仍只驗證月球；火星與金星的新行為沒有對應測試，依原版程式碼推導。
