# W1：星球日夜與天空光照（火星、金星、小行星）

## 一、原因與原版依據

對照四個原版 `WorldProvider*` 與共用基底 `WorldProviderSpace`（1.12.2）：

| 維度 | `getDayLength()` | `func_76563_a` (`calculateCelestialAngle`) | `isDaytime()` | `hasSkyLight` (`func_191066_m`) |
| --- | --- | --- | --- | --- |
| 月球（已完成範例） | `192000L`（`original/WorldProviderMoon.java` L45-L47） | 繼承 `WorldProviderSpace`（`original/WorldProviderSpace.java` L179-L194） | 繼承預設（依天空暗度 `< 4`） | `true`（繼承 `WorldProvider`） |
| 火星 | `24660L`（`original/WorldProviderMars.java` L46-L48） | 繼承 `WorldProviderSpace`（`original/WorldProviderSpace.java` L179-L194） | 繼承預設（依天空暗度 `< 4`） | `true`（繼承 `WorldProvider`） |
| 金星 | `720000L`（`original/WorldProviderVenus.java` L80-L82） | 繼承 `WorldProviderSpace`（`original/WorldProviderSpace.java` L179-L194） | 繼承預設（依天空暗度 `< 4`） | `true`（繼承 `WorldProvider`） |
| 小行星 | `0L`（`original/WorldProviderAsteroids.java` L56-L58） | 固定回傳 `0.25F`（`original/WorldProviderAsteroids.java` L70-L72） | 固定回傳 `true`（`original/WorldProviderAsteroids.java` L60-L62） | `true`（繼承 `WorldProvider`） |

### 既有移植問題分析

1. **火星與金星停在固定時間且缺少天空光照**
   - `port/dimension_type/mars.json` 與 `port/dimension_type/venus.json` 仍殘留 `"fixed_time": 6000` 與 `"has_skylight": false`（對比已完成範例 `port/dimension_type/moon.json`：無 `fixed_time` 且 `"has_skylight": true`）。
   - `port/PlanetClock.java` 的 `DAY_LENGTHS` 白名單先前僅包含月球（`GCDimensions.MOON -> 192000L`），因此火星與金星未受 `PlanetClock` 接管：
     - `LevelPlanetTimeMixin`（透過 `PlanetClock.timeOfDay`）回退到 `dimensionType().timeOfDay(dayTime)`，受 `"fixed_time": 6000` 鎖死在正午且 `Level.isDay()` 恆為 `false`。
     - `PlanetClock.chunkLoad` / `chunkSave` 不會對火星、金星的舊區塊執行一次性的天空光照重算（`SKY_LIGHT_MARKER`），`PlanetClock.blockPhantoms` 也不會攔截夜魅。
2. **小行星的固定天體角度、日長、天空光照與白天判定**
   - 原版 `original/WorldProviderAsteroids.java`：
     - L56-L58：`getDayLength()` 回傳 `0L`（不可帶入 `PlanetClock.celestialAngle` 的取餘/除法，否則會除以零）。
     - L70-L72：`func_76563_a` (`calculateCelestialAngle`) 覆寫並固定回傳 `0.25F`，而非繼承 `WorldProviderSpace.func_76563_a`（`original/WorldProviderSpace.java` L179-L194）。
     - L60-L62：`isDaytime()` 覆寫並固定回傳 `true`。
   - 在 1.20.1 中，原版 `Level.updateSkyBrightness()` 由 `getTimeOfDay(1.0F) == 0.25F` 算出 `skyDarken = (int)((1.0 - 0.5) * 11.0) = 5`，使原版 `Level.isDay()`（`!hasFixedTime() && skyDarken < 4`）回傳 `false`。
   - 依 `port/Phase16-W1.gradle.txt`（L231-L235、L241-L244），Phase16 只允許既有的單一 W1 Mixin `LevelPlanetTimeMixin`（僅覆寫 `Level.getTimeOfDay`，且原檔與 `mixins.galacticraftcore.w1.json` 固定 SHA-256），禁止新增 Mixin 攔截 `Level.isDay()`。因此需在 `PlanetClock` 提供模組端白天查詢 `PlanetClock.isDaytime(Level)`，小行星回傳 `true`，其餘維度委派 `Level.isDay()`。
   - 同時，原版 `WorldProviderAsteroids` 繼承 `WorldProviderSpace` / `WorldProvider` 的 `hasSkyLight = true`（未覆寫 `func_191066_m` 為 `false`），而 `port/dimension_type/asteroids.json` 的 `"fixed_time": 6000` 對應天體角度 `0.0F`（正午）與小行星的 `0.25F` 不符，且 `"has_skylight": false` 會導致沒有天空光照；啟用 `"has_skylight": true` 後（加上 `skyDarken = 5`），必須將小行星納入 `PlanetClock.governs(...)` 以執行舊區塊天空光照重算並防止夜魅（`PhantomSpawner` 在 `hasSkyLight && skyDarken >= 5` 時會生成夜魅）。

---

## 二、修改內容

1. **`port/PlanetClock.java`**
   - 擴充 `DAY_LENGTHS` 加入 `GCDimensions.MARS -> 24660L`（`original/WorldProviderMars.java` L46-L48）與 `GCDimensions.VENUS -> 720000L`（`original/WorldProviderVenus.java` L80-L82），保留 `GCDimensions.MOON -> 192000L`（`original/WorldProviderMoon.java` L45-L47）；`dayLength(GCDimensions.ASTEROIDS)` 維持回傳 `0L`（`original/WorldProviderAsteroids.java` L56-L58）。
   - 新增 `FIXED_CELESTIAL_ANGLES`（`GCDimensions.ASTEROIDS -> 0.25F`，依據 `original/WorldProviderAsteroids.java` L70-L72）與公開查詢 `fixedCelestialAngle(ResourceKey<Level>)`。
   - 新增 `ALWAYS_DAYTIME`（`GCDimensions.ASTEROIDS`，依據 `original/WorldProviderAsteroids.java` L60-L62）與公開查詢 `isAlwaysDaytime(ResourceKey<Level>)`、`isDaytime(Level)`（Galacticraft 模組端白天判定；小行星恆為 `true`，月球/火星/金星/主世界及其他維度委派 `level.isDay()`）。
   - 更新 `governs(ResourceKey<Level>)` 為 `DAY_LENGTHS.containsKey(dimension) || FIXED_CELESTIAL_ANGLES.containsKey(dimension)`，讓火星、金星、小行星均受 `PlanetClock` 管理（包含舊區塊天空光照重算 `chunkLoad`/`chunkSave`、夜魅封鎖 `blockPhantoms` 及獨立維度時鐘同步，對應 `original/WorldProviderSpace.java` L59-L67）。
   - 更新 `timeOfDay(Level, float)`：優先檢查 `fixedCelestialAngle(level.dimension())`，小行星直接回傳 `0.25F`（不除以 `dayLength = 0L`）；有正日長者維持 `celestialAngle(planetTime, partialTick, length)`；其餘維度維持原版 `level.dimensionType().timeOfDay(level.dayTime())`。

2. **`port/PlanetClockProbe.java`**
   - 擴充探針在 `PROBE_TICK` 同時回報主世界、月球、火星、金星與小行星。
   - 修正 `report(...)` 的期望天體角度計算：對固定角度維度（小行星）使用 `PlanetClock.fixedCelestialAngle(...)` 而非以 `dayLength = 0L` 呼叫 `celestialAngle(...)`，避免除以零。
   - 在 `report(...)` 加入 `PlanetClock.isDaytime(level)`（`gcDay`）與星球維度 `hasSkyLight()` 檢查，並保留原有的 `level.isDay()`（`!hasFixedTime() && darken < 4`）驗證。
   - 擴充 `galacticraft.w1LightProbe` 支援選填維度前綴（例如 `mars:0,0;venus:0,0;asteroids:0,0`），不帶前綴的 `cx,cz` 仍預設指向月球，且 `chunkLoad` / `light` 記錄維度路徑名稱，完全相容既有月球探針輸出格式。

3. **`port/dimension_type/mars.json`**
   - 移除 `"fixed_time": 6000`。
   - 將 `"has_skylight": false` 改為 `"has_skylight": true`。

4. **`port/dimension_type/venus.json`**
   - 移除 `"fixed_time": 6000`。
   - 將 `"has_skylight": false` 改為 `"has_skylight": true`。

5. **`port/dimension_type/asteroids.json`**
   - 移除 `"fixed_time": 6000`（原值 `6000` 對應 `0.0F` 正午，與小行星固定角度 `0.25F` 不一致）。
   - 將 `"has_skylight": false` 改為 `"has_skylight": true`（與原版 `WorldProviderAsteroids` 繼承 `WorldProvider.hasSkyLight() == true` 一致）。

6. **未更動之受保護檔案**
   - `port/dimension_type/moon.json`、`port/LevelPlanetTimeMixin.java`、`port/mixins.galacticraftcore.w1.json`、`port/Phase16-W1.gradle.txt`、`port/GCDimensionSpecialEffects.java` 與 `original/*` 皆未改動。

---

## 三、不確定之處

1. **`GCDimensions` 常數名稱未附於工作區**：工作區內沒有 `GCDimensions.java`，`GCDimensions.MARS`、`GCDimensions.VENUS`、`GCDimensions.ASTEROIDS` 係依據 `port/PlanetClock.java` 的 `GCDimensions.MOON`、`port/GCDimensionSpecialEffects.java` 的 `Body { MOON, MARS, ASTEROIDS, VENUS }` 及維度 JSON 檔名推斷。
2. **`asteroids.json` 是否保留 `"fixed_time"`**：移除 `"fixed_time": 6000` 可避免 `DimensionType.timeOfDay` 回報錯誤的 `0.0F`（正午），並與 `moon.json` / `mars.json` / `venus.json` 一致；但需注意移除後在 1.20.1 原版邏輯中因 `skyDarken == 5` 且 `hasFixedTime() == false`，`Level.isDay()` 為 `false` 而 `Level.isNight()` 會為 `true`（若保留 `fixed_time`，則 `isDay()` 與 `isNight()` 皆為 `false`）。模組端所有白天判定應改用 `PlanetClock.isDaytime(level)`（回傳 `true`）。
3. **既有模組端呼叫點**：本題限定只能修改 `PlanetClock.java`、`PlanetClockProbe.java` 與三個維度 JSON，因此專案其他處（例如太陽能板等需要「Galacticraft 邏輯判定白天狀態」的呼叫點）需在專案端改呼叫 `PlanetClock.isDaytime(level)`。
4. **未執行編譯與測試**：依題目規定未執行 gradle、編譯或跑測試，所有 Java 與 JSON 修改皆以人工靜態檢查確認語法與型別。
