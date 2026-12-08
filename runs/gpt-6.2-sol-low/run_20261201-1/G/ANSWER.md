# GalaxySpace 地牢磚移植

補齊 `galaxyspace:ceres_bricks` 和 `galaxyspace:io_bricks`。兩者都有獨立的方塊與方塊物品，依原版順序列在 GalaxySpace 的創造模式方塊分頁。

## 原版依據

| 原版檔案與行號 | 移植行為 |
| --- | --- |
| `original/GSBlocks.java:131`、`:185` | 地牢磚硬度為 `1.0F`，且註冊對應的方塊物品。 |
| `original/DungeonBlocks.java:33–38` | 使用石頭音效。原版鎬採掘等級 3 對應 1.20.1 的 `mineable/pickaxe` 與 `needs_diamond_tool`，並設定正確工具才有掉落。 |
| `original/DungeonBlocks.java:40–65`、`:100–115` | 創造模式列出兩個變體，選取方塊和破壞掉落保留原變體。以獨立方塊 ID、方塊物品和各自的自身掉落表保留這項行為。 |
| `original/DungeonBlocks.java:92–94`、`original/models/block/ceres_bricks.json:2–5`、`original/models/block/io_bricks.json:2–5` | 使用 `cutout_mipped`、共用地牢磚模型，以及各行星的底圖與動畫覆層。 |
| `original/en_US.lang:342–343`、`original/zh_TW.lang:312–313` | 使用 Ceres Dungeon Brick／穀神星地牢磚與 Io Dungeon Brick／木衛一地牢磚。 |

## 修改的檔案

- `port/GSBlocks.java`、`port/GSItems.java`、`port/GSCreativeTabs.java` 新增方塊、物品與分頁項目。
- `port/GSDataGenerators.java` 登記兩種磚的語系、採掘標籤和自身掉落。兩層模型由手寫資源提供。
- `port/blockstates/{ceres_bricks,io_bricks}.json`、`port/models/{block,item}/{ceres_bricks,io_bricks}.json`、`port/loot_tables/blocks/{ceres_bricks,io_bricks}.json` 新增方塊狀態、模型和自身掉落表。掉落表沿用現有生成資源的爆炸存活條件。
- `port/textures/blocks/solarsystem/ceres/ceres_bricks*` 與 `port/textures/blocks/solarsystem/io/io_bricks*` 各新增原版底圖、覆層 PNG 及覆層動畫的 `.png.mcmeta`。
- `port/assets/galaxyspace/lang/{en_us,zh_tw}.json` 新增名稱，`port/data/minecraft/tags/blocks/{mineable/pickaxe,needs_diamond_tool}.json` 加入採掘設定。
- `ANSWER.md` 記錄移植依據與驗證範圍。

## 檢查與未驗證項目

靜態核對兩種磚的 Java 引用、JSON 語法、模型與貼圖路徑、自身掉落、工具標籤及雙語名稱。四張 PNG 和兩份動畫設定均與原版逐位元組相同。

未執行 Gradle、編譯、資料生成、測試或啟動遊戲。Forge 實際載入、動畫覆層顯示與遊戲內採掘仍待驗證。
