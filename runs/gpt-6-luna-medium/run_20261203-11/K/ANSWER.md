# W1 星球日夜與天空光照

## 原因與原版依據

- `original/WorldProviderMars.java` 第 45–48 行：火星覆寫 `getDayLength()` 並回傳 `24660L`。
- `original/WorldProviderVenus.java` 第 79–82 行：金星覆寫 `getDayLength()` 並回傳 `720000L`。
- `original/WorldProviderMoon.java` 第 44–47 行：月球日長是 `192000L`，因此保留現有值。
- `original/WorldProviderAsteroids.java` 第 55–62 行：小行星日長是 `0L`，而 `isDaytime()` 固定回傳 `true`；第 69–72 行的 `func_76563_a` 固定回傳 `0.25F`。
- `original/WorldProviderSpace.java` 第 179–194 行：一般星球天體角先以行星時間對日長取餘數，再套用原版 cosine 公式。日長為零的小行星不適用此公式，必須保留其 provider 特例。
- 本題說明指出舊地形可能缺少天空光照；1.20.1 維度 JSON 沒有日長欄位。因此日長由 `PlanetClock` 管理，三份維度 JSON 只移除固定時間並啟用天空光照。

## 修改內容

- `port/PlanetClock.java`：時鐘白名單加入火星、金星和小行星，分別使用原版日長；小行星回傳固定天體角 `0.25F`，並提供 `galacticraftIsDay(Level)` 對應原版小行星永遠白天的模組端判定。白名單外的維度仍走原版維度時間。
- `port/PlanetClockProbe.java`：探針現在對 Overworld、月球、火星、金星及小行星檢查時間角度、天空變暗、`isDay` 與模組端白天判定；既有月球光照探測保留。
- `port/dimension_type/mars.json`、`port/dimension_type/venus.json`、`port/dimension_type/asteroids.json`：移除 `fixed_time: 6000`，並將 `has_skylight` 設為 `true`。

## 檢查與未確定事項

- 以 UTF-8 檢視 TASK.md 指定的範圍、PlanetClock、探針、三份目標 JSON、月球 JSON 範例，以及原版 provider 對照行；確認本次 JSON 差異只涉及固定時間與天空光照設定。
- 未執行指令、Gradle、編譯或測試，符合題目限制。
- 不確定此專案中 Galacticraft 其他呼叫 `isDaytime` 的位置是否已改為呼叫 `PlanetClock.galacticraftIsDay`；題目限定只能修改探針和時鐘，未觸及其他呼叫端。小行星的固定白天語意由新 helper 明確提供。
