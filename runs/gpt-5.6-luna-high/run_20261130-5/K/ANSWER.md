# W1 完成說明

## 原因與依據

- 共用日夜角度公式依據 `original/WorldProviderSpace.java:179-193`；行星時鐘的共享時間跳躍處理依據 `original/WorldProviderSpace.java:59-67`。
- 原版日長為：月球 `original/WorldProviderMoon.java:45-46` 的 `192000L`、火星 `original/WorldProviderMars.java:46-47` 的 `24660L`、金星 `original/WorldProviderVenus.java:80-81` 的 `720000L`。
- 小行星在 `original/WorldProviderAsteroids.java:56-61` 的日長為 `0L` 且 `isDaytime()` 永遠回傳 `true`；其 `func_76563_a` 在 `original/WorldProviderAsteroids.java:70-71` 永遠回傳 `0.25F`。

## 修改內容

- `port/PlanetClock.java`
  - 將火星、金星、小行星加入 W1 日長表。
  - 日長為 `0L` 時回傳小行星原版固定天體角度 `0.25F`，並讓 `timeOfDay` 僅對受管維度套用行星時鐘。
  - 新增 `isDaytime(Level)`，保留小行星原版永遠白天的 Galacticraft 端判定；其他維度沿用 `Level.isDay()`。
- `port/PlanetClockProbe.java`
  - 探測火星、金星、小行星。
  - 同時驗證一般 Level 白天判定與 Galacticraft 端白天判定。
- `port/dimension_type/mars.json`
- `port/dimension_type/venus.json`
- `port/dimension_type/asteroids.json`
  - 移除固定時間 `fixed_time: 6000`。
  - 將 `has_skylight` 改為 `true`，恢復天空光照資料生成。

## 已做檢查

- 以 `ConvertFrom-Json` 驗證三個修改後的維度 JSON，均可解析。
- 檢查三個 JSON 均已移除 `fixed_time` 並設為 `has_skylight: true`。
- 檢查 `PlanetClock` 的四個日長、零日長固定角度與小行星白天判定，以及 Probe 的三個新增探測目標。

## 尚未做或不確定

- 依題目要求，未執行 Gradle、編譯、GameTest、回歸測試或啟動遊戲，因此尚未做執行期驗證。
- 未修改既有 W1 Mixin、Mixin 設定或測試；小行星的 `Level.isDay()` 仍由原版天空變暗計算，原版 provider 的永遠白天語意由 `PlanetClock.isDaytime(Level)` 提供給 Galacticraft 端查詢。
