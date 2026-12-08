# W1：火星、金星、小行星的日夜與天空光照

## 1. 原版行為（依據：原版檔名 + 行號）

共用實作 `original/WorldProviderSpace.java`：

- `47`：`public abstract long getDayLength();` — 日長由各天體 provider 決定。
- `179-194`：`func_76563_a`（`calculateCelestialAngle`）先把 `par1` 換成 provider 自己的 `getWorldTime()`，再用
  `j = time % getDayLength()`、`f1 = (j + partial) / dayLength - 0.25F`、`f2 + (f1 - f2) / 3` 算角度。
  也就是「同一條公式，只有 `dayLength` 不同」。
- `59-67`：`updateWeather` 把共用時間與行星時間用 offset 綁在一起（移植版 `PlanetClock.tick`，月球已完成）。

各 provider 的差異只有三處：

| 天體 | `getDayLength()` | `calculateCelestialAngle` | `isDaytime()` |
|---|---|---|---|
| 月球 `WorldProviderMoon.java 45-47` | `192000L` | 繼承共用 | 繼承 Forge 預設 |
| 火星 `WorldProviderMars.java 46-48` | `24660L` | 繼承共用 | 繼承 Forge 預設 |
| 金星 `WorldProviderVenus.java 80-82` | `720000L` | 繼承共用 | 繼承 Forge 預設 |
| 小行星 `WorldProviderAsteroids.java 56-58` | `0L` | `69-72` 直接 `return 0.25F;` | `60-62` 直接 `return true;` |

兩個關鍵推論：

1. **火星與金星沒有固定時間**：它們只是日長不同（24660 / 720000），時間照常前進，
   `getStarBrightness`（`WorldProviderMars.java 56-67`、`WorldProviderVenus.java 96-107`）
   還會讀 `func_72826_c`（celestialAngle）去算星光與霧色，固定時間會讓這些值永遠不動。
2. **小行星的日長是 0**，所以它不能走共用公式（`time % 0` 會丟 `ArithmeticException`），
   原版因此覆寫 `calculateCelestialAngle` 固定回 `0.25F`，並覆寫 `isDaytime()` 固定回 `true`。
   注意 `0.25F` 的角度在原版 `World.calculateSkylightSubtracted` 下會得到 `skylightSubtracted = 5`
   （`cos(0.25*2π)=0` → `1-(0+0.5)=0.5` → `(1-0.5)*11 = 5.5` → `5`），
   也就是原版小行星「天空有被遮掉 5 級，但 `isDaytime()` 被強制成 true」。

天空光照：四個 provider 在提供的摘錄裡都沒有覆寫 `func_191066_m`（`hasSkyLight`），
所以全部繼承 `WorldProvider` 的預設 `true`；已完成的月球範例 `port/dimension_type/moon.json`
也正是 `"has_skylight": true`。火星、金星、小行星原本是 `false`，與原版不符。

## 2. 修改內容

### `port/dimension_type/mars.json`、`venus.json`、`asteroids.json`
- 刪除 `"fixed_time": 6000`。
  1.20.1 的 `Level.updateSkyBrightness()` / `Level.isDay()` 都從 `getTimeOfDay()` 推導，
  而 `Level.isDay()` 還額外要求 `!dimensionType().hasFixedTime()`；留著 `fixed_time`
  會讓這三個維度永遠不是白天，也讓天空渲染停住。原版沒有「固定時間」這個概念。
- `"has_skylight"` 由 `false` 改成 `true`（對應 `func_191066_m` 預設值，與 `moon.json` 一致）。
  這同時讓 `PlanetClock.chunkLoad` / `chunkSave`（既有程式碼，條件是 `governs() && hasSkyLight()`）
  自動對這三個維度生效：W1 之前存檔的舊區塊沒有 SkyLight 層卻帶著 `isLightOn=true`，
  會被標記 `setLightCorrect(false)` 重算一次，解決「舊地形缺少天空光照」。
- 1.20.1 的 `DimensionType` JSON 沒有自訂日長欄位，所以日長只能放在 `PlanetClock`（見下）。
  其餘欄位（`ambient_light`、`effects`、高度等）未動。

### `port/PlanetClock.java`
- `DAY_LENGTHS` 從「只有月球」擴充為四個天體：月球 `192000L`、火星 `24660L`、金星 `720000L`、
  小行星 `0L`，註解附上原版行號。因為 `governs()` 就是 `DAY_LENGTHS.containsKey`，
  火星與金星因此自動取得：行星時鐘（offset 吸收睡覺跳時、跟隨 `/time`）、登入／換維度／重生的
  `GCNetwork.sendPlanetClock` 同步、`blockPhantoms`（1.12.2 沒有幻翼）、以及上面說的天空光照重算。
- 新增 `FIXED_ANGLES = {ASTEROIDS: 0.25F}`，對應 `WorldProviderAsteroids 69-72`；
  `timeOfDay()` 先查這張表再查日長，因此小行星回傳固定 `0.25F`，
  也避免用 `dayLength = 0` 去跑 `celestialAngle`（會除以零）。
- 新增 `FIXED_DAYTIME = {ASTEROIDS: true}` 與 `public static boolean isDaytime(Level)`，
  對應 `WorldProviderAsteroids 60-62`。這就是題目名稱對照裡 `provider 的 isDaytime` 的「模組端查詢」：
  Forge 1.12.2 的 `WorldProvider.isDaytime()` 預設是 `world.getSkylightSubtracted() < 4`，
  在 1.20.1 等於沒有 `fixed_time` 時的 `Level.isDay()`，所以非小行星維度直接回傳 `level.isDay()`。
- `celestialAngle`、`tick`、存檔欄位、Mixin 介面（`timeOfDay` 的簽章）皆未改動，月球行為不變
  （`W1MoonPlanetClockGameTests` 檢查的 `governs(MOON)`、`dayLength(MOON)==192000`、
  `!governs(OVERWORLD)`、公式、offset 語意、存讀檔都保持原樣）。

### `port/PlanetClockProbe.java`
- 原本只量月球與主世界，現在用一張「獨立寫出原版數值」的表 `PLANETS`
  （moon 192000 / mars 24660 / venus 720000 / asteroids 日長 0、固定角 0.25F、強制白天 true）
  逐一回報四個維度，仍然只透過公開呼叫（`getTimeOfDay`、`getSkyDarken`、`isDay`、`getBrightness`）觀測。
- 每行多印 `dayLength`、`gcIsDaytime`、`expectedGcIsDaytime`；`PASS` 條件除了角度與
  `skyDarken` 之外，對行星還要求 `governs`、`dayLength` 相符、`hasSkyLight()==true`、
  `hasFixedTime()==false`，以及 `PlanetClock.isDaytime` 等於原版期望值（小行星 = true）。
  期望角度對小行星用固定值、且只有 `dayLength > 0` 才呼叫 `celestialAngle`，不會除以零。
- `galacticraft.w1LightProbe` 的格式擴充成 `[body:]cx,cz;...`（省略 body 時維持舊行為＝月球），
  讓火星／金星的舊區塊重算也能用同一支光照探針驗證；強制載入、存檔停機的流程不變。
- 未改動 `LevelPlanetTimeMixin.java`、`mixins.galacticraftcore.w1.json`（雜湊已釘住）、
  `W1MoonPlanetClockGameTests.java`、`GCDimensionSpecialEffects.java`、`moon.json`，
  也沒有新增 Mixin 或改白名單／閘門。

## 3. 不確定之處

1. **`GCDimensions.MARS / VENUS / ASTEROIDS` 的常數名**：`GCDimensions.java` 不在本題資料夾，
   我按既有 `GCDimensions.MOON` 與 `GCDimensionSpecialEffects.Body{MOON, MARS, ASTEROIDS, VENUS}`
   推測同名常數。若實際命名不同（例如在 GalaxySpace 側或帶前綴），只需替換這三個常數參照。
2. **小行星的 `has_skylight`**：摘錄裡沒有任何 provider 覆寫 `func_191066_m`，我依預設值 `true` 處理
   （與月球範例一致）。若原版 `WorldProviderAsteroids` 在摘錄範圍外（1-45 / 95 行之後）其實覆寫成
   `false`，則 `asteroids.json` 應改回 `"has_skylight": false`；本題其他修改不受影響，
   因為小行星的角度是固定值、與光照無關。
3. **`Level.isDay()` 在小行星上無法等於原版的 `true`**：`isDay()` 只看 `hasFixedTime` 與 `skyDarken`，
   而固定角 `0.25F` 必然得到 `skyDarken = 5`（與原版 `skylightSubtracted = 5` 相同）。
   1.12.2 的 Forge 把 `World.isDaytime()` 轉交給 `provider.isDaytime()`，1.20.1 要複製這點需要新的
   `Level.isDay` Mixin，但 Phase16 禁止新增 Mixin。因此我把原版語意放在模組端的
   `PlanetClock.isDaytime(Level)`：Galacticraft／GalaxySpace 自己的判定一律改呼叫它即可與原版一致，
   但原生（vanilla）呼叫 `Level.isDay()` 的路徑在小行星上仍是 `false`。
   這是本題唯一無法完全還原的點，取捨理由是「不放寬測試、不新增 Mixin」優先。
4. `GCDimensionSpecialEffects` 的 `hasSunset`（原版四個 provider 都是 `false`，
   `WorldProviderSpace.java 175-177` 讓 `func_76560_a` 回傳 `null`）我沒有碰，因為該檔不在可改清單內。
5. 探針的 `light()` 假設「地表上方應為 15」，小行星是空心維度、`MOTION_BLOCKING` 高度可能落在最低建築高度，
   對小行星使用 `w1LightProbe` 時這條判定可能無意義（只影響診斷輸出，不影響遊戲行為）。
6. 依題目要求未執行 gradle／未編譯，以上為純靜態對照。
