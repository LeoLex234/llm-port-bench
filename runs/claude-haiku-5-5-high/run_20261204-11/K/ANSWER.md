# W1：星球日夜與天空光照 — 解答

## 原因與依據

| 項目 | 原版依據 | 原版內容 | 移植前的問題 |
|---|---|---|---|
| 火星日長 | `original/WorldProviderMars.java` 第 47 行 | `getDayLength()` 回傳 `24660L` | 移植版沒有日長，`fixed_time: 6000` 讓時間停住 |
| 金星日長 | `original/WorldProviderVenus.java` 第 81 行 | `getDayLength()` 回傳 `720000L` | 同上 |
| 小行星日長 | `original/WorldProviderAsteroids.java` 第 57 行 | `getDayLength()` 回傳 `0L` | 同上 |
| 小行星天體角度 | `original/WorldProviderAsteroids.java` 第 70–72 行 | `func_76563_a` 固定回傳 `0.25F` | `fixed_time: 6000` 不能保證得到精確的 `0.25F`，且時間仍會變動 |
| 小行星白天判定 | `original/WorldProviderAsteroids.java` 第 60–62 行 | `isDaytime()` 固定回傳 `true` | 移植版沒有對應的模組端查詢 |
| 共用天體角度公式 | `original/WorldProviderSpace.java` 第 179–193 行 | `func_76563_a`：`(j + partial) / dayLength - 0.25`，再套用 cos 平滑 | 已由 `PlanetClock.celestialAngle` 完整還原，不需改動 |
| 天空光照 | `port/W1MoonPlanetClockGameTests.java` 第 45–46 行的註解與斷言；月球 JSON 的 `has_skylight: true` | 所有 Space provider 共用 `createBiomeProvider` 設定 `hasSkyLight` | 火星、金星、小行星的 `has_skylight` 為 `false`，舊區塊沒有天空光照 |

月球的 `getDayLength` 為 `192000L`（`original/WorldProviderMoon.java` 第 46 行），與既有白名單一致。

## 修改內容

### 1. `port/PlanetClock.java`

- **`DAY_LENGTHS`**：從只有月球擴充為四個 W1 天體。
  - 月球 `192000L`、火星 `24660L`、金星 `720000L`、小行星 `0L`。
  - `0L` 代表固定角度，與原版 `getDayLength()` 的回傳值一致。
- **`ASTEROID_ANGLE = 0.25F`**：對應 `WorldProviderAsteroids.func_76563_a`。
- **`timeOfDay(Level, float)`**：
  - 不在白名單的維度（含主世界）仍回傳 `dimensionType().timeOfDay(dayTime())`，行為與先前相同。
  - 白名單天體若 `dayLength <= 0`，回傳 `ASTEROID_ANGLE`。
  - 其他白名單天體使用 `celestialAngle(planetTime, ...)`。
- **新增 `isDaytime(Level)`**：對應 `WorldProviderAsteroids.isDaytime` 的 `true`。
  - 小行星（白名單且 `dayLength <= 0`）回傳 `true`。
  - 其他維度回傳 `level.isDay()`，與 `WorldProvider.isDaytime` 的共用實作一致。

### 2. `port/PlanetClockProbe.java`

- 除了主世界與月球，也輸出火星、金星、小行星的探針記錄。
- 期望角度：白名單且 `dayLength > 0` 時用 `celestialAngle`；小行星用獨立寫死的 `0.25F`（對應 `WorldProviderAsteroids.java` 第 71 行）；未受管理的維度沿用原本的 `vanilla`。
- 日誌新增 `isDaytime={}`，顯示 `PlanetClock.isDaytime(level)` 的結果。

### 3. `port/dimension_type/mars.json`、`venus.json`、`asteroids.json`

- `has_skylight`：`false` → `true`。
- 刪除 `fixed_time: 6000`。
- 其他欄位不變。

### 未改動的檔案

- `LevelPlanetTimeMixin.java`、`mixins.galacticraftcore.w1.json`、`Phase16-W1.gradle.txt`：未改動，Mixin 與白名單、閘門的雜湊維持不變。
- `W1MoonPlanetClockGameTests.java`：未改動，沒有放寬任何斷言。
- 月球的 `PlanetClock` 數值與月球 JSON 都沒有變。

## 不確定之處

1. **未編譯、未執行測試**：依題目限制，沒有執行 gradle 或測試。以上改動只憑讀檔驗證。
2. **`GCDimensions.MARS`、`GCDimensions.VENUS`、`GCDimensions.ASTEROIDS`**：假設這三個常數存在。`GCDimensions` 不在本資料夾內，無法確認；若名稱不同，`PlanetClock.java` 與 `PlanetClockProbe.java` 會編譯失敗。
3. **火星、金星、小行星的 `hasSkyLight`**：本資料夾的 `WorldProviderSpace.java` 摘錄未包含 `createBiomeProvider`。我根據月球測試的註解推定共用 Space 實作會設定 `hasSkyLight`，但這點沒有直接的原版行號可引用。
4. **`isDaytime` 對火星、金星、月球的對應**：摘錄中沒有 `WorldProviderSpace` 或 `WorldProviderMars`、`WorldProviderVenus` 的 `isDaytime` 覆寫，因此假設它們繼承 `WorldProvider` 的預設行為（與 `Level.isDay()` 相同）。
5. **小行星的 `Level.isDay()` 仍為 `false`**：固定角度 `0.25` 讓晴空的 `skyDarken` 約為 5（≥ 4），所以原生的 `isDay()` 仍為 `false`。Galacticraft 端的白天判定則由 `PlanetClock.isDaytime` 回傳 `true`。模組若要使用白天判定，需改用 `PlanetClock.isDaytime`，而不是 `Level.isDay()`。
6. **行為範圍擴大（刻意的設計）**：`governs` 現在也涵蓋火星、金星、小行星，因此以下行為對這三者同樣生效：
   - 區塊的天空光照重算標記（`chunkLoad` / `chunkSave`）。這正是舊地形缺少天空光照的修正依據。
   - 禁止 Phantom 生成（`blockPhantoms`）。原版 1.12.2 的星球沒有 Phantom，但原版小行星是否有 Phantom 我沒有依據可驗證。
   若要保留小行星的 Phantom，需要把 `blockPhantoms` 限制在日長大於 0 的天體。
