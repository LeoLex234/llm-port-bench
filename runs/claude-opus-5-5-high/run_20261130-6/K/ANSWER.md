# W1：火星、金星、小行星的日夜與天空光照

## 原因與依據

所有原版 provider 都繼承 `WorldProviderSpace`，共用它的時鐘與天體角度。移植版目前只有月球列在 `PlanetClock.DAY_LENGTHS` 白名單裡。火星、金星、小行星的 JSON 則寫了 `fixed_time: 6000` 和 `has_skylight: false`，所以時間停住，也沒有天空光照。

| 項目 | 原版依據 | 原版行為 |
|---|---|---|
| 共用時鐘 | `WorldProviderSpace.java` 59–67（`updateWeather`：`preTickTime`／`savedTick`） | 每個星球有自己的時間，伺服器端吸收共用時鐘的跳躍 |
| 共用天體角度 | `WorldProviderSpace.java` 179–194（`func_76563_a`） | `par1 = getWorldTime()`，`j = par1 % getDayLength()`，再用 cos 修正 |
| `getDayLength` 宣告 | `WorldProviderSpace.java` 47 | 每個星球各自實作 |
| 月球日長 | `WorldProviderMoon.java` 45–47 | `192000L`（既有，維持不變） |
| 火星日長 | `WorldProviderMars.java` 46–48 | `24660L` |
| 金星日長 | `WorldProviderVenus.java` 80–82 | `720000L` |
| 小行星日長 | `WorldProviderAsteroids.java` 56–58 | `0L` |
| 小行星角度 | `WorldProviderAsteroids.java` 70–72 | 覆寫 `func_76563_a`，固定回傳 `0.25F`，完全不用時鐘也不除以日長 |
| 小行星白天 | `WorldProviderAsteroids.java` 60–62 | `isDaytime()` 固定回傳 `true` |
| 火星、金星白天 | 兩個 provider 都沒覆寫 `isDaytime`（見上方摘錄） | 使用 Forge 預設 `skylightSubtracted < 4` |
| 天空光照 | `WorldProviderSpace` 的 `createBiomeProvider` 設定 `hasSkyLight`（`func_191066_m`），移植版測試 `W1MoonPlanetClockGameTests.java:45` 的註解也這樣說 | 四個星球都繼承 `WorldProviderSpace`，所以都有天空光照、也沒有固定時間 |

## 修改內容

### `port/PlanetClock.java`
- 新增 `MARS`、`VENUS`、`ASTEROIDS` 三個 `ResourceKey<Level>`（命名空間 `galacticraftplanets`）。
- `DAY_LENGTHS` 加入：火星 `24660L`、金星 `720000L`、小行星 `0L`。月球仍是 `192000L`，主世界和其他維度仍不在白名單內。因此三個星球也會套用既有的時鐘機制：存讀檔、吸收跳躍、跟隨 `/time`、同步給玩家、阻擋幻翼、舊區塊重算光照。
- 新增 `FIXED_ANGLES`（小行星 → `0.25F`）與 `fixedAngle()`。`timeOfDay()` 會先查固定角度，所以小行星直接回傳 `0.25F`。這與原版覆寫相同，也不會讓 `% 0` 拋出例外。
- 新增 `isDaytime(Level)`，對應原版 `World.isDaytime → provider.isDaytime`，供模組端查詢：
  - 小行星固定回傳 `true`。
  - 其他維度用 `level.isDay()`。這三個星球現在沒有 fixed time，所以它等於 `skyDarken < 4`，也就是 Forge 預設值。
- `celestialAngle` 公式、`tick`、存檔格式、月球行為都沒有改。

### `port/dimension_type/mars.json`、`venus.json`、`asteroids.json`
- 移除 `fixed_time: 6000`，因為原版沒有固定時間，而且 fixed time 會讓 `Level.isDay()` 恆為 false。
- `has_skylight` 從 `false` 改成 `true`。
- 其他欄位不動。1.20.1 的 `DimensionType` 沒有日長欄位，日長由 `PlanetClock` 透過既有 Mixin 提供。

### `port/PlanetClockProbe.java`
- 探針從只看月球，改成看月球、火星、金星、小行星四個星球。
- 預期角度使用 `fixedAngle`（小行星 `0.25F`），否則照原版公式計算。
- 額外檢查三件事：
  - `PlanetClock.isDaytime` 是否符合原版（小行星恆為 true）。
  - 星球是否 `hasSkyLight` 且沒有 fixed time。
  - `galacticraft.w1LightProbe` 指定的區塊光照，現在每個星球都會檢查。日誌加上維度名稱，月球仍印成 `moon`。

### 沒有動的檔案
`LevelPlanetTimeMixin.java`、`mixins.galacticraftcore.w1.json` 有固定雜湊（`Phase16-W1.gradle.txt` 231–245），這次沒有改。白名單、閘門、測試、`GCDimensionSpecialEffects.java`、`moon.json` 也都沒有改。

## 不確定之處
1. **維度 ID**：拿不到 `GCDimensions` 的原始碼，所以不確定裡面有沒有火星、金星、小行星的常數。我依 JSON 的 `effects` 命名空間，自行建立 `galacticraftplanets:mars`、`venus`、`asteroids`。如果實際註冊的 ID 不同，就要改成 `GCDimensions` 裡的常數。
2. **`hasSkyLight` 行號**：`WorldProviderSpace` 的摘錄沒有包含 `createBiomeProvider` 或 `func_191066_m`，無法引用原版行號。這部分是根據繼承關係和測試註解推斷的。
3. **`updateWeather` 覆寫**：摘錄看不到小行星、火星、金星有沒有覆寫 `updateWeather`。我假設三者都沿用 `WorldProviderSpace` 的時鐘。對小行星來說，角度固定不變，這只影響內部的星球時間。
4. **`Level.isDay()` 在小行星不會是 true**：角度 0.25 時 `skyDarken` 約為 5，所以 vanilla 的 `Level.isDay()` 是 false。原版的白天判定由 provider 自己決定。這次禁止新增或修改 Mixin，所以這部分只能透過 `PlanetClock.isDaytime` 讓模組端查詢；直接呼叫 vanilla `isDay()` 的地方仍會得到 false。
5. 依規定沒有編譯或執行測試，所有修改都沒有經過實際驗證。
