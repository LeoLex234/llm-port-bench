# W1：星球日夜與天空光照

已修改題目允許的五個程式／資料檔，並新增本說明。未執行 Gradle、編譯、測試或啟動遊戲。

## 原因與原版依據

下表行號均為 `original/` 摘錄左欄的原始行號。

| 原版檔案與行號 | 行為與本次處理 |
| --- | --- |
| `WorldProviderMoon.java` 44–47 | 月球日長 192000 tick；保留既有設定。 |
| `WorldProviderMars.java` 45–48 | 火星日長 24660 tick；加入星球時鐘管理。 |
| `WorldProviderVenus.java` 79–82 | 金星日長 720000 tick；加入星球時鐘管理。 |
| `WorldProviderSpace.java` 179–194 | 共用天體角度先讀星球時間，再依日長取餘數並平滑；保留現有公式，火星、金星沿用。 |
| `WorldProviderAsteroids.java` 55–58、69–72 | 小行星日長為 0，但自行覆寫天體角度為 0.25F；必須在一般公式及非正日長 fallback 之前分支，避免除零及誤用原版 24000 tick 角度。 |
| `WorldProviderAsteroids.java` 60–62 | provider 的 `isDaytime()` 永遠為 true；提供模組端專用查詢，不能只依角度推斷這項行為。 |

原先 `DAY_LENGTHS` 只包含月球，因此其他三個維度沒有套用既有時鐘與舊區塊光照遷移；三份 JSON 又設定 `fixed_time: 6000` 及關閉天空光照。修正採用題目提供的月球完成範例：移除固定時間、啟用天空光照，日長存於 Java，沒有加入自訂 JSON 欄位。

## 修改檔案與內容

- `port/PlanetClock.java`：管理範圍擴充為月球、火星、金星、小行星，日長依序為 192000、24660、720000、0。小行星 `timeOfDay` 固定回傳 0.25F。新增 `isDaytime(Level)`，小行星恆為 true，其餘委派 `level.isDay()`。
- `port/PlanetClockProbe.java`：時間報告、指定區塊的載入／光照報告及強制載入流程涵蓋四個星球，保留主世界對照。小行星預期角度獨立設為 0.25F，避免使用零日長公式；分別檢查引擎 `isDay` 與模組 `providerDay`，並檢查星球天空光照已開啟且沒有固定時間。缺少維度時輸出該維度及 FAIL。
- `port/dimension_type/mars.json`、`port/dimension_type/venus.json`、`port/dimension_type/asteroids.json`：刪除 `fixed_time`，將 `has_skylight` 改為 true，其餘欄位保留。
- `ANSWER.md`：記錄依據、修改、檢查與限制。

新納入的三個維度沿用現有 offset 儲存、載入、時間跳躍處理與客戶端同步。舊區塊若沒有 `galacticraftcore:W1SkyLight` 標記，現有載入事件會將 `isLightCorrect` 設為 false；只有完成光照的區塊才在儲存事件寫入標記。因此不需另造遷移流程，也沒有直接把未處理區塊標成已完成。

月球數值、角度公式及 JSON 未修改；管理範圍外維度仍使用原本的 `DimensionType.timeOfDay(dayTime())`。既有 Phantom 阻擋亦隨管理範圍套用到三個新增星球。未修改天空效果、GameTest、歷史 Gradle 摘錄、Mixin 原檔、Mixin 設定、白名單或閘門。

## 檢查與未確認事項

僅做文字層級核對：對照四個 provider 與共用公式、回讀修改後的 Java 與三份 JSON，確認小行星分支在零日長計算之前，並確認載入／儲存光照條件可涵蓋三個新增維度。探針保留原有角度、天空暗化、引擎白天及露天天空光照判定，另外增加模組白天與維度設定檢查；未放寬測試斷言。

- 依指示未執行編譯、GameTest、回歸報告、雜湊閘門或任何執行期驗證；沒有測試通過結果可宣稱。舊存檔重算光照及重載後標記保存仍需後續實機驗證。
- 現有白名單 Mixin 只覆寫 `getTimeOfDay`。本次新增的 `PlanetClock.isDaytime` 是 Galacticraft 模組端查詢，沒有改寫引擎 `Level.isDay()`；小行星角度 0.25F 所導出的引擎白天狀態可與 provider 白天狀態不同。本題未提供其他模組呼叫點，因此未確認外部呼叫者是否已接用此查詢；目前探針會明確呼叫它。
- 提供的原版共用摘錄未包含設定天空光照的 `createBiomeProvider` 方法，無法引用該段原始行號。天空光照遷移依題目要求、完成的 `moon.json` 及 `W1MoonPlanetClockGameTests.java` 第 45–46 行的參考說明處理；沒有把 `WorldProviderSpace.java` 第 207–209 行的 `func_76561_g` 誤認為 `hasSkyLight`。
