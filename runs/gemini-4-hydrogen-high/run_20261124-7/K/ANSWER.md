# W1：星球日夜與天空光照 — 解答說明

## 一、原因與依據（原版檔名與原始行號）

### 1. 原版共用實作與四個維度比較

- **`original/WorldProviderSpace.java`**
  - 第 `47` 行：`public abstract long getDayLength();` 定義各星球的日長。
  - 第 `59–67` 行：`updateWeather()` 在伺服器端追蹤並保存星球時間（吸收共用世界時間的跳躍）。
  - 第 `179–194` 行：`func_76563_a(long par1, float par3)`（`calculateCelestialAngle`）使用 `this.getWorldTime()` 與 `this.getDayLength()` 計算天體角度。
  - 預設不覆寫 `isDaytime()`（`func_72935_r`）與 `hasSkyLight()`（`func_191066_m`），即擁有天空光照，且白天判定依天體角度對應的天空暗度（`< 4`）。

- **月球 `original/WorldProviderMoon.java`（已完成範例）**
  - 第 `44–47` 行：`getDayLength()` 回傳 `192000L`，沿用 `WorldProviderSpace.func_76563_a` 與預設 `isDaytime()`、`hasSkyLight()`。
  - 移植對照：`port/dimension_type/moon.json` 不含 `"fixed_time"` 且 `"has_skylight": true`；`port/PlanetClock.java` 登錄 `GCDimensions.MOON -> 192000L`。

- **火星 `original/WorldProviderMars.java`**
  - 第 `45–48` 行：`getDayLength()` 回傳 `24660L`。
  - 第 `55–68` 行：`getStarBrightness` 依 `this.field_76579_a.func_72826_c(par1)` 隨日夜變化，未覆寫 `func_76563_a` 或 `isDaytime()`。
  - **原問題**：`port/dimension_type/mars.json` 原本設有 `"fixed_time": 6000`（導致時間固定、且 `DimensionType.hasFixedTime()` 為 `true` 使 `Level.isDay()` 恆為 `false`）與 `"has_skylight": false`（導致無天空光照層，且 `PlanetClock.chunkLoad`/`chunkSave` 不會觸發舊地形重算光照）；`PlanetClock.java` 也未收錄火星。

- **金星 `original/WorldProviderVenus.java`**
  - 第 `79–82` 行：`getDayLength()` 回傳 `720000L`。
  - 第 `95–108` 行：`getStarBrightness` 同樣隨天體角度變化，未覆寫 `func_76563_a` 或 `isDaytime()`。
  - **原問題**：`port/dimension_type/venus.json` 原本設有 `"fixed_time": 6000` 與 `"has_skylight": false`，且 `PlanetClock.java` 未收錄金星。

- **小行星 `original/WorldProviderAsteroids.java`**
  - 第 `55–58` 行：`getDayLength()` 回傳 `0L`。
  - 第 `60–62` 行：`isDaytime()` 覆寫為固定回傳 `true`。
  - 第 `69–72` 行：`func_76563_a(long par1, float par3)` 覆寫為固定回傳 `0.25F`（而非呼叫 `WorldProviderSpace` 的 `% getDayLength()`）。
  - 第 `74–77` 行：`getStarBrightness(float par1)` 固定回傳 `1.0F`。
  - **原問題**：
    1. `port/dimension_type/asteroids.json` 原本設有 `"fixed_time": 6000`（原版公式算出 `0.0F`，而非 `0.25F`）與 `"has_skylight": false`。
    2. `port/Phase16-W1.gradle.txt` 第 `225–236` 行與 `240–245` 行將 `LevelPlanetTimeMixin.java` 與 `mixins.galacticraftcore.w1.json` 固定 SHA-256 雜湊並禁止新增 Mixin，因此無法攔截原版 `Level.isDay()`；在 `angle = 0.25F` 時 `skyDarken` 為 `5`（`>= 4`），原版 `Level.isDay()` 會是 `false`。需要由 `PlanetClock.timeOfDay` 固定回傳 `0.25F`，並提供模組端查詢 `PlanetClock.isDay(Level)` 在小行星維度回傳 `true`，還原 `WorldProviderAsteroids.isDaytime()`（第 `60–62` 行）。
    3. 小行星原本也是 `"has_skylight": false`，啟用 `"has_skylight": true` 後需要同樣納入 `PlanetClock` 的舊區塊重照（`chunkLoad`/`chunkSave`）與夜魅阻擋（`blockPhantoms`），同時避免以 `dayLength = 0L` 呼叫 `celestialAngle`（會除以零）或建立無意義的時鐘 SavedData。

---

## 二、修改內容

1. **`port/dimension_type/mars.json`**
   - 移除 `"fixed_time": 6000,`
   - 將 `"has_skylight": false` 改為 `"has_skylight": true`

2. **`port/dimension_type/venus.json`**
   - 移除 `"fixed_time": 6000,`
   - 將 `"has_skylight": false` 改為 `"has_skylight": true`

3. **`port/dimension_type/asteroids.json`**
   - 移除 `"fixed_time": 6000,`
   - 將 `"has_skylight": false` 改為 `"has_skylight": true`

4. **`port/PlanetClock.java`**
   - 更新 `DAY_LENGTHS`：保留 `GCDimensions.MOON -> 192000L`，新增 `GCDimensions.MARS -> 24660L`、`GCDimensions.VENUS -> 720000L`、`GCDimensions.ASTEROIDS -> 0L`（對應各原版 `getDayLength()`）。
   - 新增 `hasPlanetTime(ResourceKey<Level>)`（`dayLength(dimension) > 0L`）：將可變日長時鐘的 `planetTime`、`acceptClientOffset`、`levelLoad`、`levelTick`、`sync` 限制於月／火／金星；同時讓 `governs(...)` 涵蓋四個 W1 維度以套用 `blockPhantoms`、`chunkLoad`、`chunkSave`（舊區塊天空光照重算）。
   - 更新 `timeOfDay(Level, float)`：小行星（`GCDimensions.ASTEROIDS`）直接回傳 `0.25F`（對應 `WorldProviderAsteroids.java` 第 `70–72` 行）；月球、火星、金星使用 `celestialAngle(planetTime(level), partialTick, length)`；其餘維度（如主世界等）維持原版 `level.dimensionType().timeOfDay(level.dayTime())`。
   - 新增模組端白天查詢 `isDay(Level)`：小行星固定回傳 `true`（對應 `WorldProviderAsteroids.java` 第 `60–62` 行），其餘維度委派 `level.isDay()`。

5. **`port/PlanetClockProbe.java`**
   - 擴展探針檢查清單 `PLANETS` 為 `MOON`、`MARS`、`VENUS`、`ASTEROIDS`（同時保留 `OVERWORLD` 對照）。
   - `chunkLoad` 與 `light` 改以 `PlanetClock.governs(level.dimension())` 與 `level.dimension().location().getPath()` 處理四個星球的區塊光照檢查（月球仍輸出 `moon` 名稱，維持相容）。
   - `report` 修正預期角度計算：小行星預期 `0.25F`（避免 `dayLength == 0L` 傳入 `celestialAngle` 造成除以零），並檢查 `PlanetClock.isDay(level)`、行星的 `hasSkyLight()` 與 `!hasFixedTime()`，將 `gcIsDay` 一併記錄於日誌。

---

## 三、不確定之處

1. **`GCDimensions` 類別與常數名稱**：本題工作區未提供 `GCDimensions.java`，因此 `GCDimensions.MARS`、`GCDimensions.VENUS`、`GCDimensions.ASTEROIDS` 是依據 `PlanetClock.java` 與 `PlanetClockProbe.java` 既有的 `GCDimensions.MOON`，以及 `GCDimensionSpecialEffects.Body`（`MOON, MARS, ASTEROIDS, VENUS`）推斷；若實際專案中火星／金星／小行星的 `ResourceKey<Level>` 定義於其他類別或命名空間常數（例如獨立模組的 `PlanetsDimensions`），需對應調整參考。
2. **模組端白天查詢方法名稱**：本題未見 `PlanetClock` 的既有呼叫端（如太陽能板）或單元測試檔案，`TASK.md` 僅註明「`func_72935_r` 和 provider 的 `isDaytime` 對應 `Level.isDay()` 與模組端查詢」。此處依 `PlanetClock.timeOfDay` 對應 `Level.getTimeOfDay` 的命名慣例命名為 `PlanetClock.isDay(Level)`；若既有模組端或測試預期其他方法名（例如 `isDaytime`），需再對齊名稱。
3. **`asteroids.json` 的 `fixed_time` 移除與否**：在原版 `DimensionType.timeOfDay(long)` 的餘弦映射下，沒有任何整數 `fixed_time` 能精確得出 `0.25F`（原來的 `6000` 更對應 `0.0F` 正午），因此移除 `"fixed_time": 6000` 並由 `PlanetClock.timeOfDay` 直接回傳 `0.25F`。但若另有檢查要求小行星 `DimensionType.hasFixedTime()` 為 `true`，則需評估保留其他 `fixed_time` 值或調整檢查條件。
4. **未經編譯與實機／測試驗證**：依規定未執行 Gradle、編譯或任何終端指令，所有修改僅以靜態閱讀與對照完成。
