# GalaxySpace 地牢磚

補齊 `galaxyspace:ceres_bricks` 與 `galaxyspace:io_bricks`。每種磚各有方塊 ID 與同名 BlockItem，可從 GalaxySpace 創造模式分頁取得。兩者硬度均為 1.0，使用石頭音效，須以鑽石等級以上的鎬採掘才會掉落對應的磚。

## 原版依據與移植方式

| 行為 | 原版依據 | 1.20.1 實作 |
| --- | --- | --- |
| 變體與物品 | `DungeonBlocks.java` 第 41–45、100–106、113–115 行，`GSBlocks.java` 第 185 行 | 原版在創造分頁列出 metadata 0 的 Ceres 與 1 的 Io。現版以兩個獨立方塊、兩個物品依原順序列出。 |
| 硬度與採掘 | `GSBlocks.java` 第 131 行，`DungeonBlocks.java` 第 34–38 行 | 使用 `strength(1.0F)`、`SoundType.STONE` 與 `requiresCorrectToolForDrops()`。原版鎬等級 3 對應 `mineable/pickaxe` 及 `needs_diamond_tool`。 |
| 掉落 | `DungeonBlocks.java` 第 51–65 行 | 原版掉落自身物品並保留 metadata。兩份掉落表各指向該變體的物品，沿用專案範例的爆炸存活條件。 |
| 外觀 | `DungeonBlocks.java` 第 72–97 行，原版 `models/block/ceres_bricks.json`、`models/block/io_bricks.json` 第 2–5 行，兩份對應物品模型第 2 行 | 使用完整方塊碰撞與 cutout_mipped 渲染層。兩個模型共用既有的 dungeon_bricks 父模型，各自指定原版底圖與動畫疊圖，物品模型沿用方塊模型。 |
| 名稱 | `en_US.lang` 第 342–343 行，`zh_TW.lang` 第 312–313 行 | Ceres Dungeon Brick／穀神星地牢磚、Io Dungeon Brick／木衛一地牢磚。 |

## 修改檔案

下列路徑均相對於 `port/`。大括號列出同一路徑下的各個檔名。

- `GSBlocks.java`、`GSItems.java`、`GSCreativeTabs.java` 註冊兩種磚、物品與分頁項目。
- `GSDataGenerators.java` 為兩種磚提供名稱、鑽石鎬需求與自身掉落定義。貼圖參數設為 `null`，使 `Phase3DataGenerators.java` 第 195 行略過一般單貼圖模型生成，保留雙層模型。
- `blockstates/{ceres_bricks,io_bricks}.json`、`models/block/{ceres_bricks,io_bricks}.json`、`models/item/{ceres_bricks,io_bricks}.json` 定義方塊狀態與模型。
- `textures/blocks/solarsystem/ceres/{ceres_bricks.png,ceres_bricks_layer.png,ceres_bricks_layer.png.mcmeta}` 與 `textures/blocks/solarsystem/io/{io_bricks.png,io_bricks_layer.png,io_bricks_layer.png.mcmeta}` 複製自原版，包括動畫的逐格順序與時間。
- `data/minecraft/tags/blocks/mineable/pickaxe.json`、`data/minecraft/tags/blocks/needs_diamond_tool.json` 加入兩種磚。`loot_tables/blocks/{ceres_bricks,io_bricks}.json` 定義各自的掉落。
- `assets/galaxyspace/lang/{en_us,zh_tw}.json` 加入方塊名稱。

本題另新增根目錄的 `ANSWER.md`。

## 檢查與未驗證事項

已靜態核對兩個 ID 在四個註冊與生成類別的對應，並逐檔比對四張 PNG 和兩份動畫描述檔的 SHA-256，六個檔案均與原版一致。依題意未執行 Gradle、編譯、資料生成、測試或遊戲。重新生成的輸出、實際採掘掉落及遊戲內動畫顯示尚未經執行驗證。
