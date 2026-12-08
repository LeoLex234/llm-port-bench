# W1：星球日夜與天空光照 — 答案

## 原因與依據

| 項目 | 原版依據 | 問題 |
|---|---|---|
| 火星日長 | `WorldProviderMars.getDayLength` 回傳 `24660L`（原始行號 47） | 移植版 `DAY_LENGTHS` 只有月球，火星仍走固定時間。 |
| 金星日長 | `WorldProviderVenus.getDayLength` 回傳 `720000L`（原始行號 81） | 同上。 |
| 火星／金星角度 | 兩者都沒有覆寫 `func_76563_a`，使用 `WorldProviderSpace.func_76563_a`（行號 179-193）的星球時鐘 | 移植版的 JSON 用 `fixed_time: 6000`，時間被固定。 |
| 小行星角度 | `WorldProviderAsteroids.func_76563_a` 固定回傳 `0.25F`（行號 70-72） | `fixed_time: 6000` 等於 6000/24000 = 0.25，已與原版一致，不需改成時鐘。 |
| 小行星白天 | `WorldProviderAsteroids.isDaytime()` 無條件回傳 `true`（行號 60-62） | `Level.isDay()` 在 `fixed_time` 下必為 false，無法靠 JSON 達成，需要獨立的判定。 |
| 天空光照 | `WorldProviderSpace.func_76561_g`（hasSkyLight）回傳 `true`（行號 207-209）；Moon 也明確覆寫為 `true` | 火星、金星、小行星的 JSON 為 `has_skylight: false`。 |

## 修改內容

1. **`port/PlanetClock.java`**
   - `DAY_LENGTHS` 新增 `GCDimensions.MARS → 24660L`、`GCDimensions.VENUS → 720000L`，並更新註解為 W1 白名單。
   - 新增 `restoresSkyLight(dimension)`：`governs(dimension) || dimension == ASTEROIDS`。`chunkLoad` / `chunkSave` 改用它，使小行星（現在也有天空光照）的舊區塊同樣需要重新光照一次。
   - 新增 `public static boolean isDaytime(Level level)`：小行星回傳 `true`，其餘回傳 `level.isDay()`，對應原版 `WorldProviderAsteroids.isDaytime`。
   - 未改動 `planetTime`、`celestialAngle`、`tick`、Mixin 相關程式、白名單閘門與測試。

2. **`port/PlanetClockProbe.java`**
   - 在 `serverTick` 的 `PROBE_TICK` 報告中加入火星（星球）、金星（星球）、小行星（非星球）的 `report`。
   - `report` 增加 `isDaytime` 欄位與檢查：`PlanetClock.isDaytime(level) == (asteroid || level.isDay())`。

3. **`port/dimension_type/mars.json`、`venus.json`**：移除 `"fixed_time": 6000`，`has_skylight` 改為 `true`。

4. **`port/dimension_type/asteroids.json`**：`has_skylight` 改為 `true`；保留 `fixed_time: 6000`（對應原版固定 0.25）。

月球、主世界及其他維度的程式路徑未變動：`timeOfDay` 對非白名單維度仍回傳 `dimensionType().timeOfDay(dayTime())`。

## 不確定之處

- **未編譯、未執行測試**（依題目限制）。以下只靠閱讀驗證。
- **`GCDimensions.MARS`、`GCDimensions.VENUS`、`GCDimensions.ASTEROIDS`** 的常數名稱是依 `GCDimensions.MOON` 的寫法推定的；資料夾內沒有 `GCDimensions` 原始碼，無法確認這些常數存在。
- **原始 `WorldProviderAsteroids` 只有部分摘錄**（行號 46-94）。小行星 `hasSkyLight` 是依據 `WorldProviderSpace` 基底回傳 `true` 推定，若小行星另有覆寫需再確認。
- **`isDaytime` 只是新增的 helper**：模組端 Galacticraft 的呼叫點不在可編輯範圍內，尚未改接到 `PlanetClock.isDaytime`。若要讓遊戲中的小行星白天判定生效，需要在該呼叫點改用此 helper。
- **Mars／Venus 現在也會被 `blockPhantoms` 與天空光照重繪規則涵蓋**：這是依「星球皆無幻翼」的同一註解推廣，但原版是否在火星、金星有類似行為未在摘錄中驗證。
- `Level.isDay()` 的語意（`!hasFixedTime() && skyDarken < 4`）是沿用探針既有的假設，未對照 1.20.1 原始碼確認。
