# GalaxySpace 地牢磚移植

穀神星地牢磚與木衛一地牢磚原本共用一個方塊 ID。移植版分別註冊 `galaxyspace:ceres_bricks` 與 `galaxyspace:io_bricks`，讓創造模式選取與採掘掉落都保留各自的變體。

## 原版依據

- `original/GSBlocks.java` 原始第 131、185 行指定硬度 1.0 並註冊對應物品。`original/DungeonBlocks.java` 第 33–38 行指定石頭音效與等級 3 的鎬，因此兩種磚都需要鑽石級以上的鎬才能採收。
- `original/DungeonBlocks.java` 第 41–49、51–65、114–115 行列出兩種創造模式物品，並保留選取及掉落的 metadata。0 對應穀神星，1 對應木衛一。
- `original/DungeonBlocks.java` 第 93–95 行指定 CUTOUT_MIPPED。`original/models/block/{ceres_bricks,io_bricks}.json` 第 2–5 行各自指定共用父模型、底圖及疊圖。兩個原版物品模型第 2 行各自引用對應方塊模型。
- `original/en_US.lang` 原始第 342–343 行為 Ceres Dungeon Brick、Io Dungeon Brick。`original/zh_TW.lang` 原始第 312–313 行為穀神星地牢磚、木衛一地牢磚。

## 修改檔案

下列路徑相對於 `port/`，大括號列出同一位置的兩個檔名。

- `GSBlocks.java`、`GSItems.java`、`GSCreativeTabs.java` 分別註冊兩種硬度 1.0 的石質方塊、同名 BlockItem 及創造模式分頁項目。
- `GSDataGenerators.java` 為兩種磚指定自我掉落、鎬、鑽石工具等級與雙語名稱。依既有生成器的 null 貼圖分支，保留手寫雙層模型。
- `blockstates/{ceres_bricks,io_bricks}.json`、`models/block/{ceres_bricks,io_bricks}.json`、`models/item/{ceres_bricks,io_bricks}.json` 串接方塊狀態、雙層模型及物品外觀。兩個方塊模型各自指定 cutout_mipped。
- `textures/blocks/solarsystem/ceres/ceres_bricks{.png,_layer.png,_layer.png.mcmeta}` 與 `textures/blocks/solarsystem/io/io_bricks{.png,_layer.png,_layer.png.mcmeta}` 複製原版底圖、動畫疊圖及播放設定。
- `data/minecraft/tags/blocks/mineable/pickaxe.json`、`data/minecraft/tags/blocks/needs_diamond_tool.json` 加入兩種磚。`loot_tables/blocks/{ceres_bricks,io_bricks}.json` 各自掉落同名物品，沿用範例的爆炸存活條件。
- `assets/galaxyspace/lang/{en_us,zh_tw}.json` 加入原版名稱。本次工作說明寫入題目根目錄的 `ANSWER.md`。

## 檢查與未驗證項目

已解析兩種磚的方塊狀態、模型、掉落表、雙語語系及兩個採掘標籤 JSON，並逐位元組比對六個複製的貼圖與動畫設定檔。依要求未執行 Gradle、編譯、runData、GameTest 或遊戲；實際載入、畫面動畫與採掘掉落尚未在遊戲中驗證。
