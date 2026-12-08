# ANSWER — W1:星球日夜與天空光照(火星、金星、小行星)

## 問題分析

月球已完成移植:`port/PlanetClock.java` 的 `DAY_LENGTHS` 白名單只有月球(192000),
`port/dimension_type/moon.json` 無 `fixed_time` 且 `has_skylight: true`。
火星、金星、小行星則停在 `fixed_time: 6000`、`has_skylight: false`,天體角度與
白天狀態也未還原。三個維度需要還原的原版行為如下(引用摘錄左欄「原始行號」):

| 面向 | 原版依據 | 內容 |
|---|---|---|
| 日長(火星) | `WorldProviderMars.java` 行 46–48 | `getDayLength()` 回傳 `24660L` |
| 日長(金星) | `WorldProviderVenus.java` 行 80–82 | `getDayLength()` 回傳 `720000L` |
| 日長(小行星) | `WorldProviderAsteroids.java` 行 56–58 | `getDayLength()` 回傳 `0L` |
| 天體角度(火星/金星) | `WorldProviderSpace.java` 行 179–194 | 共用 `func_76563_a`(calculateCelestialAngle),用各自 `getDayLength()` 取模;移植版 `PlanetClock.celestialAngle` 已逐字對應(對照 `Level.getTimeOfDay(float)`) |
| 天體角度(小行星) | `WorldProviderAsteroids.java` 行 70–72 | `func_76563_a` 覆寫為常數 `0.25F`(正午),與時間無關 |
| 白天狀態(小行星) | `WorldProviderAsteroids.java` 行 60–62 | `isDaytime()` 恆回傳 `true`;對照 `func_72935_r` → `Level.isDay()` 與模組端查詢 |
| 天空光照 | 月球完成範例 `port/dimension_type/moon.json`(`has_skylight: true`);`func_191066_m`(`hasSkyLight`)→ `DimensionType.hasSkyLight()`;測試註解「WorldProviderSpace.createBiomeProvider sets hasSkyLight」 | 原版 1.12.2 各維度皆有天空光照;移植到 1.20.1 需在 `DimensionType` JSON 開 `has_skylight`,並由 `PlanetClock` 的 chunkLoad relight 事件補救舊地形 |

1.20.1 的 `DimensionType` JSON 沒有自訂日長欄位,因此日長只能放在 `PlanetClock`
的白名單;`fixed_time` 必須移除,否則 `Level.isDay()`(`!hasFixedTime && skyDarken < 4`)
與天空變暗不會被星球時鐘驅動。

## 修改內容

### 1. `port/PlanetClock.java`

- `DAY_LENGTHS` 由只有月球擴充為三個原版日長:
  - 月球 192000(`WorldProviderMoon` 行 45–47,保留既有行為)
  - 火星 24660(`WorldProviderMars` 行 46–48)
  - 金星 720000(`WorldProviderVenus` 行 80–82)
- 新增 `FIXED_DAY = Set.of(GCDimensions.ASTEROIDS)`:小行星原版 `getDayLength` 為 0(行 57),
  不能進 `celestialAngle`(會除零),其角度是常數,单独處理。
- 新增公開常數 `ASTEROID_CELESTIAL_ANGLE = 0.25F`(`WorldProviderAsteroids` 行 70–72)。
- `governs(...)` 改為 `DAY_LENGTHS.containsKey(dim) || FIXED_DAY.contains(dim)`,
  使小行星同樣套用行星時鐘偏移、客戶端同步、擋 Phantom 與舊地形 relight 邏輯
  (原版 1.12.2 全維度無 Phantom,行為一致)。
- `timeOfDay(...)`:小行星直接回傳 `0.25F`(原版 `func_76563_a` 行 70–72);
  其餘白名單維度用 `celestialAngle(planetTime, partialTick, dayLength)`
  (即 `WorldProviderSpace` 行 179–194 的公式);非白名單維持
  `dimensionType().timeOfDay(dayTime())`(與 `LevelTimeAccess` 介面的原版 default 相同,
  保留主世界等其他維度既有行為)。
- 新增模組端 `isDaytime(Level)` 查詢:小行星恆 `true`(行 60–62),
  其他維度委派 `Level.isDay()`(對應 `func_72935_r` 的原版語意)。

### 2. `port/dimension_type/mars.json`、`venus.json`、`asteroids.json`

- 移除 `"fixed_time": 6000`:原版这三个 provider 都用 `getDayLength()` 驅動日夜,
  固定時間会让 `Level.isDay()` 恆 true 且天空不自訂變暗。
- `has_skylight` 由 `false` 改 `true`:與月球完成範例一致(原版 1.12.2 各維度都有
  天空光照;`func_191066_m` → `DimensionType.hasSkyLight()`)。開啟後
  `PlanetClock.chunkLoad` 的 relight 事件(條件:`governs(dim) && hasSkyLight`)
  會標記 `W1SkyLight` 標記缺失的舊地形並觸發一次完整重算天空光照。
- 其餘欄位(ambient_light、height 等)不動;`moon.json` 完全未改。

### 3. `port/PlanetClockProbe.java`

- `PROBE_TICK` 報告新增火星、金星、小行星三個維度(原本只報主世界與月球)。
- `report(...)` 的期望角度:白名單維度若日長 > 0 用
  `celestialAngle(planetTime, 1.0F, dayLength)`;小行星日長為 0,
  期望值改用 `PlanetClock.ASTEROID_CELESTIAL_ANGLE`(0.25F)。
- 光照探針(`galacticraft.w1LightProbe` 的 chunk 檢查)保留只針對月球的既有行為,
  未改動屬性格式與日誌。

### 未修改(依題目限制)

- `LevelPlanetTimeMixin.java`、`mixins.galacticraftcore.w1.json`、`Phase16-W1.gradle.txt`:
  Phase16 白名單已含此 Mixin 且原檔與設定為固定雜湊,禁止新增或變更;
  白名單擴充只發生在 `PlanetClock` 的資料表,不改 Mixin 白名單、閘門或測試。
- `W1MoonPlanetClockGameTests.java`:未改測試。現有斷言仍成立
  (`governs(MOON) && dayLength(MOON)==192000 && !governs(OVERWORLD)`、月球角度公式、
  主世界不受影響);未放寬任何斷言。
- `GCDimensionSpecialEffects.java`:不在允许修改清單內,且天空/霧色邏輯與本題無關。

## 原因與依據摘要

1. 原版共用實作 `WorldProviderSpace.func_76563_a`(行 179–194)以
   `getWorldTime() % getDayLength()` 計算天體角度;移植版 `celestialAngle` 已逐字對應,
   火星/金星只需把原版 `getDayLength`(行 47/81)接進同一公式即還原。
2. 小行星覆寫了角度(行 70–72,常數 0.25F)與 `isDaytime`(行 60–62,恆 true),
   且 `getDayLength` 為 0(行 57),因此不能用日長公式,必須特判。
3. 天空光照:月球範例 JSON `has_skylight: true` + `PlanetClock` 的 relight/marker 機制
   是已驗證的原版行為還原方式;火星、金星、小行星照同模式開啟,旧地形由
   `ChunkDataEvent.Load` 的 `setLightCorrect(false)` 補救。
4. `fixed_time` 在 1.20.1 會使 `Level.isDay()` 恆 true、跳過天空變暗,與原版
   provider 驅動的日夜矛盾,故移除。

## 不確定之處

- `GCDimensions` 類別不在本題資料夾內,我假設存在 `GCDimensions.MARS`、
  `GCDimensions.VENUS`、`GCDimensions.ASTEROIDS` 常數(與既有 `GCDimensions.MOON`
  及三個維度 JSON 相對應)。若實際命名不同,只需改這三處識別子。
- 小行星 `has_skylight: true` 的依據是月球完成範例與原版 1.12.2 全維度皆有天空光照
  的事實;摘錄中未直接出現 provider 的 `hasSkyLight` 覆寫(摘錄僅含部分行),
  若原版小行星實際關閉天空光照,應改回 `false`,但 `PlanetClock` 的 relight 事件
  會自動失效(`hasSkyLight` 條件),不影響其他部分。
- `ambient_light` 各維度數值(火星 0.04、金星 0.1、小行星 0.0)不在本題三個面向
  (日長/角度、白天狀態、天空光照)之內,故未動。
- 探針的 `ok` 判定沿用 `level.isDay() == (!hasFixedTime && darken < 4)` 的原版關係式;
  小行星角度恆 0.25F 時 darken 恆 0,`isDay` 恆 true,與原版 `isDaytime()`(行 60–62)一致。