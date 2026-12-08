# W1 完成說明

## 原因與依據

- 共用角度計算讀取星球時間，按 provider 的 `getDayLength()` 取模後套用相同的餘弦曲線；依據 `original/WorldProviderSpace.java` 第 179–193 行。
- 火星 provider 的日長是 `24660L`；依據 `original/WorldProviderMars.java` 第 45–48 行。金星 provider 的日長是 `720000L`；依據 `original/WorldProviderVenus.java` 第 79–82 行。
- 小行星 provider 的日長是 `0L`、`isDaytime()` 固定回傳 `true`，天體角度固定回傳 `0.25F`；依據 `original/WorldProviderAsteroids.java` 第 56–61、70–72 行。它不適用共用星球時鐘的除法公式。
- 月球仍使用 `192000L`；依據 `original/WorldProviderMoon.java` 第 44–46 行。既有月球和其他維度的時鐘回退路徑保留。
- 火星、金星維度 JSON 原有固定時間且未啟用天空光照；移除固定時間並打開天空光照，讓時鐘 mixin 和光照資料路徑能生效。小行星保留原有固定時間，但由 provider 對應邏輯覆寫天體角度，並打開天空光照。

## 修改內容

- `port/PlanetClock.java`：加入火星與金星的日長；小行星角度固定為 `0.25F`，並提供忠實於小行星 provider 的白天查詢。將四個原版維度納入天空光照舊區塊補光標記及 Phantom 阻擋範圍。
- `port/PlanetClockProbe.java`：探測 Overworld、月球、火星、金星及小行星，分別核對角度、天空亮度、Minecraft 白天狀態與 Galacticraft 白天狀態。
- `port/dimension_type/mars.json`、`port/dimension_type/venus.json`：移除 `fixed_time`，將 `has_skylight` 設為 `true`。
- `port/dimension_type/asteroids.json`：將 `has_skylight` 設為 `true`，保留 `fixed_time`。

## 檢查與限制

- 已逐段檢視修改後的 Java 內容與三份維度 JSON，並對照上述原版摘錄。
- 沒有執行命令、Gradle、編譯或測試，遵守題目限制；因此尚未確認編譯結果與執行期探測結果。
- 原版摘錄中沒有提供 `hasSkyLight` 實作的明確行號；天空光照設定依題目指出的舊地形光照問題處理。`PlanetClock.isDaytime` 提供可供 Galacticraft 邏輯查詢的入口，其他呼叫端是否都改用此入口，無法在本題允許的檔案範圍內確認。
