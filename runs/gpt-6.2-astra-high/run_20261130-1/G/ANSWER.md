# GalaxySpace 地牢磚

1.12.2 用同一方塊的 metadata 區分兩種地牢磚。1.20.1 移植以兩個方塊 ID 保留這個差異，每種各有同名的 BlockItem，並列入 GalaxySpace 方塊分頁。

| 原版 metadata | 移植 ID | 英文名稱 | 繁體中文名稱 |
| --- | --- | --- | --- |
| 0 | `galaxyspace:ceres_bricks` | Ceres Dungeon Brick | 穀神星地牢磚 |
| 1 | `galaxyspace:io_bricks` | Io Dungeon Brick | 木衛一地牢磚 |

## 原版依據與修改

| 項目 | 原版檔案與行號 | 移植方式 |
| --- | --- | --- |
| 方塊、物品與創造分頁 | `original/DungeonBlocks.java` 第 41–45、113–115 行；`original/GSBlocks.java` 第 185 行 | 原版將兩個變體分別加入創造清單，並為地牢磚註冊物品。移植版依原順序加入兩個 BlockItem，由既有的 `pageOf` 分到方塊頁。 |
| 硬度、聲音與工具 | `original/GSBlocks.java` 第 131 行；`original/DungeonBlocks.java` 第 33–38 行 | 硬度 1.0、石頭音效。原版要求等級 3 的鎬，移植使用 `requiresCorrectToolForDrops()`、`minecraft:mineable/pickaxe` 和 `minecraft:needs_diamond_tool`。這個設定只套用在新增的兩種磚。 |
| 掉落 | `original/DungeonBlocks.java` 第 51–65、100–106 行 | 原版掉落方塊物品並保留 metadata。兩個新 ID 各用自己的掉落表，每次成功採收掉落一個對應物品。 |
| 模型、貼圖與渲染 | `original/DungeonBlocks.java` 第 92–94 行；`original/models/block/{ceres_bricks,io_bricks}.json` 各第 2–5 行；同名原版物品模型各第 2 行 | 方塊狀態和物品都指向對應的方塊模型。模型繼承 `galaxyspace:block/dungeon_bricks`，使用原版的 `side`、`overlay` 貼圖與 `minecraft:cutout_mipped` 渲染層。兩份原版 `*_bricks_layer.png.mcmeta` 第 2–43 行指定每幀 2 tick，從 0 播到 19，再倒播到 1，與貼圖一併複製。 |
| 語系 | `original/en_US.lang` 第 342–343 行；`original/zh_TW.lang` 第 312–313 行 | 使用上表原文，對應到各自的 `block.galaxyspace.<id>` 鍵。 |

兩種磚的資料生成定義共用 `selfDropping`，設為 `PICKAXE` 與 `DIAMOND`。貼圖參數傳入 `null`，沿用 `port/Phase3DataGenerators.java` 第 192–199 行跳過自動生成單貼圖模型的分支。如此可保留手寫雙層模型，同時生成掉落表、工具標籤與語系。既有的 `io_dungeon_bricks` 保有原本的註冊與資源。

## 修改與新增檔案

以下路徑相對於題目資料夾。

- `port/GSBlocks.java`
- `port/GSItems.java`
- `port/GSCreativeTabs.java`
- `port/GSDataGenerators.java`
- `port/blockstates/ceres_bricks.json`
- `port/loot_tables/blocks/ceres_bricks.json`
- `port/models/block/ceres_bricks.json`
- `port/models/item/ceres_bricks.json`
- `port/blockstates/io_bricks.json`
- `port/loot_tables/blocks/io_bricks.json`
- `port/models/block/io_bricks.json`
- `port/models/item/io_bricks.json`
- `port/textures/blocks/solarsystem/ceres/ceres_bricks.png`
- `port/textures/blocks/solarsystem/ceres/ceres_bricks_layer.png`
- `port/textures/blocks/solarsystem/ceres/ceres_bricks_layer.png.mcmeta`
- `port/textures/blocks/solarsystem/io/io_bricks.png`
- `port/textures/blocks/solarsystem/io/io_bricks_layer.png`
- `port/textures/blocks/solarsystem/io/io_bricks_layer.png.mcmeta`
- `port/data/minecraft/tags/blocks/mineable/pickaxe.json`
- `port/data/minecraft/tags/blocks/needs_diamond_tool.json`
- `port/assets/galaxyspace/lang/en_us.json`
- `port/assets/galaxyspace/lang/zh_tw.json`
- `ANSWER.md`

## 檢查與未驗證範圍

- 靜態核對兩個 ID 的方塊註冊、BlockItem 建構和分頁入口，並核對資料生成定義與資源檔。
- 解析全部 14 份異動的 JSON 與動畫中繼資料，逐一比對模型引用、掉落 ID 與雙語名稱。兩種磚在鎬和鑽石工具標籤各出現一次，在石與鐵工具需求標籤各出現零次。
- 逐位元組比對四張 PNG 與兩份動畫中繼資料，六份均與原版相符。
- 依題意未執行 Gradle、runData、編譯或測試，也未啟動遊戲。實際資料生成結果、遊戲內採掘掉落與動畫顯示尚未驗證。
