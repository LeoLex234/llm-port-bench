# W1 完成說明

## 原因與依據

- `WorldProviderSpace.java:179-193` 是共用的 `calculateCelestialAngle`：它以 provider 的世界時間及 `getDayLength()` 計算角度。`WorldProviderMars.java:46-48` 指定 24660 tick，`WorldProviderVenus.java:80-82` 指定 720000 tick；因此兩者必須納入行星時鐘，而不能使用固定時間或 24000-tick 的 `DimensionType` 預設。
- `WorldProviderAsteroids.java:56-62` 的日長為 `0L` 且 `isDaytime()` 固定回傳 `true`；`WorldProviderAsteroids.java:70-72` 直接覆寫天體角度為 `0.25F`。所以小行星不能傳 `0L` 進共用計算，而需保留角度與模組端白天判斷的個別分支。
- 題目提供的名稱對照將原版 `func_191066_m` 對應為 `DimensionType.hasSkyLight()`。三個 dimension type 已啟用 `has_skylight` 並移除 `fixed_time`，使其能由行星時鐘驅動天空亮度；舊區塊同時會沿用既有的重新光照標記機制。

## 修改內容

- `port/PlanetClock.java`
  - 將火星、金星及小行星加入既有 Moon 的行星時鐘白名單，日長分別為 24660、720000、0。
  - 小行星 `timeOfDay` 固定為原版的 `0.25F`，並新增 `isDaytime(Level)`，為小行星維持原版 provider 的永遠白天判斷；其他維度仍使用 `Level.isDay()`。
- `port/PlanetClockProbe.java`
  - 擴大 W1 探針至火星、金星與小行星，並另外記錄、驗證 Galacticraft 的白天判斷，避免將小行星的 provider 規則誤當成原生 `Level.isDay()`。
- `port/dimension_type/asteroids.json`、`mars.json`、`venus.json`
  - 移除 `fixed_time`，並將 `has_skylight` 設為 `true`。

## 檢查

- 已人工檢查修改後的行星日長、`0.25F` 小行星分支、探針涵蓋維度，以及三份 JSON 的 `has_skylight`／`fixed_time` 狀態。
- 依題目要求，未執行 Gradle、編譯、GameTest 或遊戲。

## 不確定之處

提供的原版摘錄沒有列出繼承而來的 `hasSkyLight` 實作行；天空光照的變更依題目給定的 API 對照與已完成的 Moon JSON 範例採用相同行為。實際整合編譯與 GameTest 尚未執行。
