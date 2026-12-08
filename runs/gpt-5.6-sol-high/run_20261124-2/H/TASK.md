# 專案背景

本專案將 Minecraft 1.12.2 的 Galacticraft、GalaxySpace 模組移植到 1.20.1 Forge。
行為一律以原版程式碼為準，不能用「現代寫法比較合理」取代原版行為。
禁止放寬測試斷言。若題目允許修改測試，必須附上原版行號。

只能讀取、編輯或寫入本題的檔案。禁止執行指令、編譯或啟動遊戲。
請寫 `ANSWER.md`，包含原因與依據（原版檔名及行號）、修改內容、不確定之處。
原版副本、範例及測試供對照。標有 `原始行號 |` 的摘錄，請引用左欄行號。

# 機器側面連接不符原版

電纜接在貨物裝載／卸載機、集氧機、氧氣分配器或氧氣密封機的機器輸入貼圖側時，部分機器沒有充電。集氧機的氧氣輸出及分配器／密封機的氧氣輸入也需要核對，機器轉向後已查詢過的側面能力仍要正確。實測也發現雷射砲左右設定與原版不符。

比較 `original/` 內八台機器的電力、氧氣和可設定側面，保留正確的既有行為。僅編輯 `CargoMachineBlockEntity.java`、`OxygenMachineBlockEntity.java` 與 `LaserTurretBlockEntity.java`。`GCEnergyBlockEntity.java` 與 `Phase4EnergyStorageBlockEntity.java` 示範移植版側向電力能力；方塊類別提供朝向與旋轉的脈絡。

名稱對照：`func_82600_a` = `EnumFacing.byIndex`，請和移植版方塊的 `FACING` 屬性對讀。`func_176746_e` = `rotateY` → `Direction.getClockWise()`；`func_176735_f` = `rotateYCCW` → `getCounterClockWise()`；`func_176734_d` = `getOpposite`。比對電力及氧氣實作時也要核對 `Face` 的設定順序。
