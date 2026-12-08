# W1：星球日夜與天空光照

## 原因與原版依據

- `original/WorldProviderSpace.java` 原始行 179–193：一般星球以各自的 `getDayLength()` 計算天體角度，並套用相同的餘弦平滑公式。
- `original/WorldProviderMars.java` 原始行 45–47：火星日長為 `24660L`。
- `original/WorldProviderVenus.java` 原始行 79–81：金星日長為 `720000L`。
- `original/WorldProviderAsteroids.java` 原始行 55–61：小行星日長為 `0L`，而 Galacticraft 的 `isDaytime()` 固定回傳 `true`。
- `original/WorldProviderAsteroids.java` 原始行 69–71：小行星不使用共用的日長除法公式，天體角度固定回傳 `0.25F`。

因此火星與金星不能繼續使用維度 JSON 的 `fixed_time`；它們必須由星球時鐘依原版日長推進。小行星則必須避開日長為零的共用公式，並保留 Galacticraft 邏輯層的永晝判定。三個維度都啟用天空光，讓既有的舊區塊重打光標記流程可以生效。

## 修改內容

- `port/PlanetClock.java`
  - 將火星 `24660L`、金星 `720000L`、小行星 `0L` 加入既有星球時鐘白名單，月球 `192000L` 保持不變。
  - 小行星的 `timeOfDay` 固定回傳 `0.25F`，避免以零日長進入共用公式。
  - 新增 `isDaytime(Level)` 作為 Galacticraft 端查詢；小行星固定為白天，其他維度沿用 `Level.isDay()`。
  - 白名單擴充後，既有時間同步、禁止 Phantom、天空光舊區塊重打光流程自然涵蓋三個新增維度；白名單外維度仍走原本行為。
- `port/PlanetClockProbe.java`
  - 時間、白天與天空光探針由只檢查月球擴充為月球、火星、金星及小行星。
  - 另外記錄並驗證 Galacticraft 端 `gcIsDaytime`，小行星預期為 `true`。
  - 光照區塊探針的強制載入、卸載及日誌改為逐一處理所有受時鐘管理的星球。
- `port/dimension_type/mars.json`
  - 移除 `fixed_time`，將 `has_skylight` 設為 `true`。
- `port/dimension_type/venus.json`
  - 移除 `fixed_time`，將 `has_skylight` 設為 `true`。
- `port/dimension_type/asteroids.json`
  - 將 `has_skylight` 設為 `true`。
  - 保留既有 `fixed_time`；實際天體角度由 `PlanetClock.timeOfDay` 依原版固定為 `0.25F`，Galacticraft 白天狀態由獨立查詢固定為真。

## 已做檢查

- 以 JSON 解析器讀取三份修改後的維度 JSON，皆解析成功。
- 確認火星與金星沒有 `fixed_time` 且 `has_skylight=true`。
- 確認小行星 `has_skylight=true`，並保留 `fixed_time=6000`。
- 靜態確認四個日長映射、小行星 `0.25F` 分支及小行星永晝查詢均存在。
- 未執行 Gradle、編譯或 GameTest，遵守本題禁止執行指令與測試的限制。

## 尚未做或不確定之處

- 因禁止編譯與執行測試，尚未以編譯器或實際 GameTest 驗證整合結果。
- 小行星的現代 `Level.isDay()` 仍遵守 Minecraft 的維度型別與天空暗度規則；原版額外的 `WorldProviderAsteroids.isDaytime() == true` 由 `PlanetClock.isDaytime(Level)` 對應，供 Galacticraft 邏輯查詢使用。
