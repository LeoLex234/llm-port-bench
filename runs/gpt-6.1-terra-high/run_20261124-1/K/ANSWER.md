# W1 修改結果

- `port/PlanetClock.java`：將火星、金星和小行星納入星球時鐘；火星與金星日長分別為 24660、720000 tick，沿用月球既有的時鐘、同步、光照重算及角度公式。小行星日長為 0，天體角度在套用共用公式前直接回傳 0.25，避免除以零。新增 `isDaytime(Level)` 供模組端查詢，小行星回傳 true，其他維度沿用 `Level.isDay()`。
- `port/dimension_type/mars.json`、`venus.json`、`asteroids.json`：移除固定時間並啟用天空光照，使時鐘與舊區塊重算光照機制可運作。
- `port/PlanetClockProbe.java`：擴充時間和可選光照探針至三個維度，記錄原版式模組白天查詢及原生 `isDay`，小行星預期角度使用固定值。

## 原版依據

- `original/WorldProviderMoon.java` 第 45–46 行：月球日長 192000，保持不變。
- `original/WorldProviderMars.java` 第 46–47 行：火星日長 24660。
- `original/WorldProviderVenus.java` 第 80–81 行：金星日長 720000。
- `original/WorldProviderSpace.java` 第 179–193 行：使用星球世界時間及日長計算天體角度；第 59–67 行顯示伺服器端時鐘更新及初次讀取儲存時間的起點。
- `original/WorldProviderAsteroids.java` 第 56–57、60–61、70–71 行：日長為零、provider 白天判定恆真、角度固定 0.25。
- 天空光照設定參照 `port/dimension_type/moon.json` 的已完成範例，以及 `port/W1MoonPlanetClockGameTests.java` 的月球天空光照說明；提供的原版摘錄沒有顯示 `hasSkyLight` 的定義，故不能以其行號直接證明三個維度的光照值。

## 檢查與限制

依使用者要求未執行 Gradle、編譯、遊戲或測試；僅檢視相關原版摘錄、現有實作及修改後的關鍵文字。未驗證編譯、執行時同步、光照重算或各維度註冊。

小行星的 `Level.isDay()` 未被改寫：固定 0.25 角度與原生天空變暗判定並不能保證它回傳 true。現有白名單 Mixin 只覆寫 `getTimeOfDay`，且題目禁止修改 Mixin、增加攔截或修改其他模組呼叫點；因此新增的 `PlanetClock.isDaytime` 目前除探針外沒有接入呼叫者，不能宣稱所有 Galacticraft 邏輯已還原。要完整還原需另行允許修改相關呼叫點或核准新的攔截方式。
