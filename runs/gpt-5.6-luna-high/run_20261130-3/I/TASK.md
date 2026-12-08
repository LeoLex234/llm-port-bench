# 專案背景

本專案將 Minecraft 1.12.2 的 Galacticraft、GalaxySpace 模組移植到 1.20.1 Forge。
行為一律以原版程式碼為準，不能用「現代寫法比較合理」取代原版行為。
禁止放寬測試斷言。若題目允許修改測試，必須附上原版行號。

只能讀取、編輯或寫入本題的檔案。禁止執行指令、編譯或啟動遊戲。
請寫 `ANSWER.md`，包含原因與依據（原版檔名及行號）、修改內容、不確定之處。
原版副本、範例及測試供對照。標有 `原始行號 |` 的摘錄，請引用左欄行號。

# 星圖選回目前的星球

玩家從火星升空後，在星圖選回火星，抵達時仍坐在火箭上。跨維度抵達時已使用該目的地的進場載具。請依原版修正同維度的選擇流程，核對月球、火星、小行星、金星與沒有專用載具的目的地。維持既有跨維度檢查以及失敗時的乘員處理。

僅修改 `port/RocketTravel.java`。檔案內既有跨維度流程是移植範例。`port/LanderKind.java`、`port/M3bPlanetLanderGameTests.java` 為核對資料。原版參考 `WorldUtil.java:649–667`，並一起閱讀其後續回呼與各目的地的 `ITeleportType` 實作。

名稱對照：`func_71053_j` = `closeScreen`（新版 `closeContainer`）；`func_184220_m` = `dismountRidingEntity`（新版 `stopRiding`）；`func_184205_a` = `startRiding`；`func_72838_d` = `spawnEntity`（新版 `addFreshEntity`）。`ITeleportType.onSpaceDimensionChanged` 對應移植版的進場載具選擇與建立流程。
