# 專案背景

本專案將 Minecraft 1.12.2 的 Galacticraft、GalaxySpace 模組移植到 1.20.1 Forge。
行為一律以原版程式碼為準，不能用「現代寫法比較合理」取代原版行為。
禁止放寬測試斷言。若題目允許修改測試，必須附上原版行號。

只能讀取、編輯或寫入本題的檔案。禁止執行指令、編譯或啟動遊戲。
請寫 `ANSWER.md`，包含原因與依據（原版檔名及行號）、修改內容、不確定之處。
原版副本、範例及測試供對照。標有 `原始行號 |` 的摘錄，請引用左欄行號。

# W1：星球日夜與天空光照

月球的日夜移植已完成。火星和金星目前停在固定時間，舊地形也可能缺少天空光照。小行星的天體角度及 Galacticraft 邏輯判定的白天狀態需要與原版一致。請比較四個原版 provider 與原版的共用實作，讓三個維度還原行為，並保留月球及其他維度的既有行為。

`port/` 內有月球完成範例、星球時鐘、光照探針、天空效果、維度 JSON 和驗證參考。只可改 `PlanetClock.java`、`PlanetClockProbe.java` 與火星、金星、小行星的維度 JSON。1.20.1 的 `DimensionType` JSON 沒有自訂日長欄位。Phase16 只允許白名單內已存在的 W1 Mixin，且原檔與設定固定雜湊。禁止新增 Mixin 或變更白名單、閘門及測試。`Phase16-W1.gradle.txt` 是歷史原始摘錄。

名稱對照：`func_76563_a` = `calculateCelestialAngle` → `Level.getTimeOfDay(float)`；`func_72935_r` 和 provider 的 `isDaytime` 對應 `Level.isDay()` 與模組端查詢；`getDayLength` 對應移植版的 `PlanetClock.dayLength`；`func_191066_m` = `hasSkyLight` → `DimensionType.hasSkyLight()`；`field_76579_a` = `WorldProvider.world`。
