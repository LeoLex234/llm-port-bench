# 專案背景

本專案將 Minecraft 1.12.2 的 Galacticraft、GalaxySpace 模組移植到 1.20.1 Forge。
行為一律以原版程式碼為準，不能用「現代寫法比較合理」取代原版行為。
禁止放寬測試斷言。若題目允許修改測試，必須附上原版行號。

只能讀取、編輯或寫入本題的檔案。禁止執行指令、編譯或啟動遊戲。
請寫 `ANSWER.md`，包含原因與依據（原版檔名及行號）、修改內容、不確定之處。
原版副本、範例及測試供對照。標有 `原始行號 |` 的摘錄，請引用左欄行號。

# 補齊 GalaxySpace 地牢磚

1.20.1 移植版缺少 `galaxyspace:ceres_bricks` 和 `galaxyspace:io_bricks`。請依原版補齊方塊、對應物品、創造模式分頁、模型與原版貼圖、採掘與掉落，以及英文和繁體中文名稱。保留其他方塊的行為。

`port/` 來自同一快照。`ceres_dungeon_top` 的方塊、物品與生成資源示範專案的管線。`original/` 附原版地牢磚程式、語系和素材。若工具只能讀文字，可以用檔案工具以 `source` 路徑複製 PNG。可修改四個 GS 註冊／生成類別，並新增或更新兩種磚所需的資源；`Phase3DataGenerators.java` 是參考。

名稱對照：`func_149711_c` = `setHardness`，對應 `Properties.strength` 的硬度；`func_149672_a` = `setSoundType`，`SoundType.field_185851_d` = `STONE`；`func_180660_a` = `getItemDropped`，`func_180651_a` = `damageDropped`（現版以各自的方塊掉落表保留變體）。`setHarvestLevel` 的 1.12 等級需換成 1.20 的 `mineable`／`needs_*_tool`。`func_180664_k` = `getBlockLayer`，新版可在模型或客戶端設定渲染層。`tile.<id>.name` 對應 `block.galaxyspace.<id>`。
