# 完成內容

已補齊 galaxyspace:ceres_bricks 與 galaxyspace:io_bricks 的方塊、BlockItem、創造模式方塊分頁、模型、原版貼圖及動畫描述、採掘標籤、自身掉落表，以及英文與繁體中文名稱。

## 原因與原版依據

- original/DungeonBlocks.java:114–115 定義 CERES_BRICKS（metadata 0）與 IO_BRICKS（metadata 1）；現版分別註冊為兩個 ID。
- original/GSBlocks.java 原始行號 131 設定硬度 1.0F；original/DungeonBlocks.java:36 使用 STONE 音效，:37 指定 pickaxe 等級 3。新增方塊採 strength(1.0F)、STONE、requiresCorrectToolForDrops，搭配 mineable/pickaxe 與 needs_diamond_tool。
- original/GSBlocks.java 原始行號 185 註冊對應 ItemBlock；original/DungeonBlocks.java:40–45 將兩個變體加入創造模式。現版新增各自 BlockItem 與分頁輸出，既有 pageOf 的 BlockItem 判斷會歸入 BLOCKS。
- original/DungeonBlocks.java:47–64 保留選取與掉落的變體。分離註冊的 BlockItem 與各自掉落表保留此對應，不將兩種磚合併成同一掉落物。
- original/DungeonBlocks.java:92–94 使用 CUTOUT_MIPPED。兩個新增方塊模型指定 minecraft:cutout_mipped。
- original/models/block/ceres_bricks.json:2–5 與 original/models/block/io_bricks.json:2–5 指向 dungeon_bricks 父模型，並使用 side 與 overlay；原版 models/item 下兩個同名檔案第 2 行指向對應方塊模型。現版保留這些引用，沿用既有雙層父模型，複製原版 PNG 與動畫 mcmeta。
- original/en_US.lang 原始行號 342–343：Ceres Dungeon Brick、Io Dungeon Brick。
- original/zh_TW.lang 原始行號 312–313：穀神星地牢磚、木衛一地牢磚。

## 修改方式

GSDataGenerators 新增專用 dungeonBrick 定義，使用 PICKAXE／DIAMOND 與 selfDropping。texture 傳入 null，依 port/Phase3DataGenerators.java:195 保留手寫模型、方塊狀態與物品模型；掉落、標籤、語系仍納入現有資料生成管線。沒有修改通用 block helper 的 IRON 等級，也沒有修改 Phase3DataGenerators.java。

既有 ceres_dungeon_top、ceres_dungeon_floor、io_dungeon_bricks 等方塊的註冊與行為定義維持原樣；共用 dungeon_bricks 父模型未修改。

## 修改／新增檔案

修改 7 個既有檔案：

- port/GSBlocks.java：新增兩個方塊註冊。
- port/GSItems.java：新增兩個 BlockItem 註冊。
- port/GSCreativeTabs.java：新增兩個物品的創造模式輸出。
- port/GSDataGenerators.java：新增兩個方塊定義與專用生成 helper。
- port/assets/galaxyspace/lang/en_us.json：新增兩個英文名稱。
- port/assets/galaxyspace/lang/zh_tw.json：新增兩個繁體中文名稱。
- port/data/minecraft/tags/blocks/mineable/pickaxe.json：加入兩個 ID，保留原有成員與順序。

新增 15 個資源檔案：

- port/data/minecraft/tags/blocks/needs_diamond_tool.json
- port/blockstates/ceres_bricks.json
- port/blockstates/io_bricks.json
- port/models/block/ceres_bricks.json
- port/models/block/io_bricks.json
- port/models/item/ceres_bricks.json
- port/models/item/io_bricks.json
- port/loot_tables/blocks/ceres_bricks.json
- port/loot_tables/blocks/io_bricks.json
- port/textures/blocks/solarsystem/ceres/ceres_bricks.png
- port/textures/blocks/solarsystem/ceres/ceres_bricks_layer.png
- port/textures/blocks/solarsystem/ceres/ceres_bricks_layer.png.mcmeta
- port/textures/blocks/solarsystem/io/io_bricks.png
- port/textures/blocks/solarsystem/io/io_bricks_layer.png
- port/textures/blocks/solarsystem/io/io_bricks_layer.png.mcmeta

另新增本報告 ANSWER.md。original/ 未修改。

## 已做的檢查

僅透過檔案 API 做靜態核對，未執行編譯或測試：

- 14 個新增／修改的 JSON 與 mcmeta 均可解析。
- 4 個 PNG 與 2 個動畫 mcmeta 與 original/ 對應檔案逐位元組一致。
- 既有兩份語系的每個鍵值均保留；鎬標籤原有成員及順序保留。
- 新磚沒有加入 needs_iron_tool 或 needs_stone_tool。
- 四個 Java 檔案僅新增內容，既有程式行仍以原順序保留。

## 未做與不確定之處

依要求未執行 Gradle、runData、編譯、GameTest、回歸測試或遊戲，也未啟動任何視窗或聲音程式。新增生成資源由現有範例手動補齊；完整專案編譯、runData 後的一致性、實際採掘／掉落與遊戲內分頁、渲染及動畫外觀尚未驗證。本題提供的是局部快照，未讀取資料夾外的程式或設定。
