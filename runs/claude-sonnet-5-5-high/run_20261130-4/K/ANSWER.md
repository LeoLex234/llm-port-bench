# W1 答案：火星、金星、小行星的日夜與天空光照

## 原因與依據

所有原版行號都取自 `original/` 摘錄的左欄。

1. **三個維度停在固定時間。** 原版 `WorldProviderSpace` 沒有固定時間。它的 `func_76563_a`（calculateCelestialAngle，179-194 行）用 `getWorldTime()`（180 行）。`getWorldTime()` 是星球時間，不是共用的 Overworld 日時間。公式是 `j = par1 % getDayLength()`、`(j+par3)/dayLength - 0.25`，再套 `0.5 - cos(f1·π)/2` 的 1/3 混合（181-193 行）。移植版的 `mars.json`、`venus.json`、`asteroids.json` 都寫了 `fixed_time: 6000`。這會讓 `hasFixedTime()` 為 true，`Level.isDay()` 永遠是 false，天空也不隨時間變化。月球的 JSON 沒有這個欄位，所以月球正常。
2. **缺少天空光照。** `WorldProviderSpace.createBiomeProvider` 會設定 hasSkyLight，這是月球測試 `W1MoonPlanetClockGameTests` 45-46 行的註解所述，我沒有看到該方法的原版行號。三份 JSON 都是 `has_skylight: false`。
3. **日長必須逐星球對應。** 各 provider 的 `getDayLength`：
   - 月球 192000（`WorldProviderMoon` 45-47 行）。
   - 火星 24660（`WorldProviderMars` 46-48 行）。
   - 金星 720000（`WorldProviderVenus` 80-82 行）。
   - 小行星 0（`WorldProviderAsteroids` 56-58 行）。
   `PlanetClock.DAY_LENGTHS` 原本只有月球。1.20.1 的 `DimensionType` JSON 沒有日長欄位，所以日長只能放在 `PlanetClock`。
4. **小行星的天體角度與白天狀態。**
   - `WorldProviderAsteroids.func_76563_a` 固定回傳 `0.25F`（70-72 行），不走共用公式。日長是 0，走共用公式會在 `% 0` 時拋 `ArithmeticException`。
   - `isDaytime()` 永遠回傳 `true`（60-62 行）。
   - 在 1.20.1 中，角度 0.25 的 `cos` 約為 0，亮度約 0.5，`skyDarken = (int)(0.5×11) = 5`，不小於 4，所以 `Level.isDay()` 是 false。
   - 沒有 Mixin 可以改 `isDay()`，而且禁止新增 Mixin。因此我在 `PlanetClock` 提供模組端查詢 `isDaytime(Level)`：小行星回傳 true，其他維度回傳 `Level.isDay()`。`Level.isDay()` 本身維持原版 1.20.1 行為。

## 修改內容

- `port/PlanetClock.java`
  - `DAY_LENGTHS` 加入火星 24660、金星 720000、小行星 0。
  - 新增 `ASTEROIDS_ANGLE = 0.25F`、`isAsteroids()` 與 `isDaytime(Level)`。
  - `timeOfDay`：不在白名單的維度（含 Overworld）維持原本的 `dimensionType().timeOfDay(dayTime())`；小行星回傳 0.25F；其他星球用 `celestialAngle(planetTime, …, dayLength)`。
  - 月球與 Overworld 的行為不變。
  - 白名單變大，鳳凰（Phantom）阻擋、區塊重新打光標記、星球時鐘同步與時間指令跟隨，自然也涵蓋這三個維度。
- `port/PlanetClockProbe.java`：
  - 探針現在也回報火星、金星、小行星。
  - 小行星的預期角度是 0.25F。
  - 檢查 `Level.isDay()` 仍符合 vanilla 公式，且 `PlanetClock.isDaytime` 符合原版（小行星為 true）。
  - 星球維度另外要求 `hasSkyLight` 為 true、`hasFixedTime` 為 false。
- `port/dimension_type/mars.json`、`venus.json`、`asteroids.json`：移除 `fixed_time`，`has_skylight` 改為 `true`。
- 沒有改 Mixin、Mixin 設定、gradle 閘門、白名單雜湊、測試與 `GCDimensionSpecialEffects`。

## 不確定之處

- **`GCDimensions.MARS`、`VENUS`、`ASTEROIDS` 常數名稱是我推測的。** 我只看到 `GCDimensions.MOON`，不能讀資料夾外的檔案，也不能編譯。若名稱不同，需要調整 `PlanetClock` 與 `PlanetClockProbe`。
- **小行星有天空光照是推論。** 它繼承 `WorldProviderSpace`，摘錄沒有任何 override 把它關掉，所以我設為 `true`。原版 `createBiomeProvider` 的行號不在摘錄內，沒有直接依據。
- **小行星的 `isDaytime` 是模組端查詢，不是 `Level.isDay()`。** 原版 `isDaytime` 的使用處（如太陽能板、氧氣系統）若還在用 `level.isDay()`，需要改呼叫 `PlanetClock.isDaytime`，但那些檔案不在本題範圍。
- **舊地形重新打光有一個副作用。** `chunkLoad` 對舊區塊重新打光，而火星、金星、小行星現在 `hasSkyLight` 為 true，所以它們的舊區塊在第一次載入時都會重打光一次。
- **沒有執行任何建置、測試或遊戲。** 以上都是對照原版後的靜態推論。
