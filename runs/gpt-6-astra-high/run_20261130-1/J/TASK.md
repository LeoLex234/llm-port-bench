# 專案背景

本專案將 Minecraft 1.12.2 的 Galacticraft、GalaxySpace 模組移植到 1.20.1 Forge。
行為一律以原版程式碼為準，不能用「現代寫法比較合理」取代原版行為。
禁止放寬測試斷言。若題目允許修改測試，必須附上原版行號。

只能讀取、編輯或寫入本題的檔案。禁止執行指令、編譯或啟動遊戲。
請寫 `ANSWER.md`，包含原因與依據（原版檔名及行號）、修改內容、不確定之處。
原版副本、範例及測試供對照。標有 `原始行號 |` 的摘錄，請引用左欄行號。

# 合併重力機器邏輯與視覺分支

兩個分支同時修改了 `GSMachineBlockEntity.java` 的重力範圍及客戶端同步。解決 `port/GSMachineBlockEntity.java` 的衝突，讓合併後的伺服器邏輯、視覺需求與現有客戶端更新封包相容，並保留雙方獨立的功能。只編輯有衝突標記的工作檔。

`branches/` 有兩個分支與共同祖先。`port/M3LogicBatch2GameTests.java` 是現有的整合契約，`GSMachineFields.java`、`GSMachineRenderer.java` 提供消費端和移植版同步範例。原版用來判斷重力範圍及作用時機。

名稱對照：`func_73660_a` = `ITickable.update`，對應移植版的伺服器／客戶端 tick。`func_189517_E_` = `getUpdateTag`；`func_189518_D_` = `getUpdatePacket`；`func_74768_a` = `NBTTagCompound.setInteger`（`CompoundTag.putInt`）；`func_74762_e` = `getInteger`（`getInt`）；`field_72995_K` = `World.isRemote`（`Level.isClientSide`）。
