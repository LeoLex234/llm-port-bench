# W1 修改說明

## 原因與依據

- 共用 provider 的 `WorldProviderSpace.java` 第 179–194 行以 `getWorldTime()`、`getDayLength()` 計算天體角度，因此火星與金星需要分別使用原版日長。`WorldProviderMars.java` 第 46–48 行給出火星日長 `24660L`；`WorldProviderVenus.java` 第 79–82 行給出金星日長 `720000L`。月球原有 `192000L` 行為保留。
- 小行星不走共用日長計算：`WorldProviderAsteroids.java` 第 56–61 行給出 `getDayLength() == 0L` 且 `isDaytime() == true`；第 69–72 行則固定回傳天體角度 `0.25F`。因此移植以獨立分支保留固定角度及永遠白天，避免零日長除法。
- 題目提供的原版摘錄中沒有 `func_191066_m`（天空光照）實作行號；以下天空光照設定依題目所述「舊地形可能缺少天空光照」及既有月球 JSON 範例，將三個維度設為有天空光照。未把此項偽稱為原版行號證據。

## 修改內容

- `port/PlanetClock.java`：將火星、金星加入星球時鐘白名單並設定原版日長；小行星加入受管維度，但以固定 `0.25F` 天體角度處理，並提供對應原版的 `isDaytime` 查詢分支。
- `port/PlanetClockProbe.java`：探針新增火星、金星、小行星的時間角度及白天狀態檢查；保留月球天空光照探查。
- `port/dimension_type/mars.json`、`venus.json`、`asteroids.json`：移除固定時間 `6000` 並啟用 `has_skylight`，使時間角度可由 Level 時鐘驅動並恢復天空光照。

## 檢查與限制

- 已閱讀相關原版 provider 摘錄、時鐘/探針程式及維度 JSON，並確認探針對小行星使用固定角度分支。
- 未執行 Gradle、編譯或測試，遵從本任務限制。
- 尚未由測試驗證三個維度的實際天空光照重算結果；原版摘錄亦未提供天空光照方法的行號，這部分依題目背景與月球範例推定。
