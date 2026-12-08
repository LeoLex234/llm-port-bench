# GalaxySpace 地牢磚

## 原版依據與修改

- 原版 GSBlocks.java:131,185 建立硬度 1.0 的地牢方塊並註冊方塊物品；DungeonBlocks.java:33-37,112-115 指出石頭音效、鎬採掘等級 3，以及 Ceres／Io 兩種 metadata。已於 port/GSBlocks.java 和 port/GSItems.java 註冊兩個獨立方塊與物品，要求正確工具、硬度 1.0；資料生成定義使用鑽石等級與鎬標籤。
- DungeonBlocks.java:40-48,51-64,100-105 將兩變體放入創造分頁，且取方塊、掉落均保留 metadata。已加入 port/GSCreativeTabs.java，並為各方塊建立各自掉落表。
- DungeonBlocks.java:92-94 使用 CUTOUT_MIPPED；original/models/block/ceres_bricks.json:2-5、original/models/block/io_bricks.json:2-5 指定雙層模型與貼圖。已新增兩組方塊狀態、方塊及物品模型，設定 cutout_mipped，複製原版 PNG 與動畫 mcmeta。模型沿用 port/models/block/dungeon_bricks.json。port/GSDataGenerators.java 設定 null texture 以保留手寫模型，並生成掉落及標籤。
- en_US.lang:342-343、zh_TW.lang:312-313 是名稱來源；已更新兩份語系及生成器定義。

## 修改檔案

- port/GSBlocks.java、port/GSItems.java、port/GSCreativeTabs.java、port/GSDataGenerators.java
- port/assets/galaxyspace/lang/en_us.json、port/assets/galaxyspace/lang/zh_tw.json
- port/blockstates/{ceres_bricks,io_bricks}.json、port/models/block/{ceres_bricks,io_bricks}.json、port/models/item/{ceres_bricks,io_bricks}.json
- port/loot_tables/blocks/{ceres_bricks,io_bricks}.json、port/data/minecraft/tags/blocks/mineable/pickaxe.json、port/data/minecraft/tags/blocks/needs_diamond_tool.json
- port/textures/blocks/solarsystem/{ceres,io}/ 下各自的磚、磚圖層 PNG 和圖層動畫 mcmeta（共六檔）。

## 檢查與不確定之處

僅對照原版摘錄、現有管線及資源格式；依題目禁止執行指令、編譯與測試，未執行 runData 或遊戲。Forge 實際渲染、生成結果和採掘掉落尚未在執行環境驗證。
