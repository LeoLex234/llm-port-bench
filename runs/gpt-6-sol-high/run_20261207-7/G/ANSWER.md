# GalaxySpace 地牢磚補齊

## 原因與原版依據

移植版沒有 `ceres_bricks`、`io_bricks` 的獨立註冊、物品及資源。原版 `original/DungeonBlocks.java` 第 113–115 行把它們列為 metadata 0、1；第 40–44 行把兩個變體放入創造分頁；第 51–65 行表示採掘時掉回方塊本身及原 metadata。`original/GSBlocks.java` 摘錄的**原始行號** 131 設定硬度 1.0，185 以對應物品類別註冊。`original/DungeonBlocks.java` 第 33–37 行設定石頭音效及鎬等級 3；第 84–94 行指定非不透明、非完整方塊及 `CUTOUT_MIPPED` 渲染層。

原版 `original/models/block/ceres_bricks.json`、`io_bricks.json` 第 2–6 行使用 `dungeon_bricks` 母模型、各自底圖和動畫覆蓋層；`original/models/item/ceres_bricks.json`、`io_bricks.json` 第 2 行引用各自方塊模型。名稱來自 `original/en_US.lang` **原始行號** 342–343 與 `original/zh_TW.lang` **原始行號** 312–313。

## 修改內容

- `port/GSBlocks.java`：新增兩個硬度 1.0、石頭音效、不遮擋、需正確工具採掘的方塊，沒有改動既有地牢方塊。
- `port/GSItems.java`、`port/GSCreativeTabs.java`：註冊各自的方塊物品並加入方塊分頁。
- `port/GSDataGenerators.java`：把兩種磚加入方塊定義，採鎬與鑽石工具等級，分別自掉落；以 `null` 貼圖路徑保留手寫分層模型，並讓生成器產生相同語系、掉落與採掘標籤。
- `port/blockstates/`、`port/models/block/`、`port/models/item/`：新增兩種磚的方塊狀態和模型，使用既有 `dungeon_bricks` 母模型，並指定 `minecraft:cutout_mipped`。
- `port/textures/blocks/solarsystem/ceres/`、`io/`：複製原版各自的底圖、動畫覆蓋圖與 `.mcmeta` 動畫設定。
- `port/loot_tables/blocks/`：新增分別掉回自身物品的掉落表；`port/data/minecraft/tags/blocks/`：加入鎬可採與需要鑽石工具標籤；`port/assets/galaxyspace/lang/`：新增英文和繁體中文名稱。

## 檢查與不確定之處

已對照原版程式行號、模型與語系摘錄，並檢視移植版資料生成器的自掉落、標籤及模型處理方式。新增及更新的 JSON 均已做語法解析；六個複製的 PNG／動畫設定檔與原版雜湊相同。依任務限制，未執行 Gradle、編譯、測試或遊戲；渲染及實際採掘行為尚未在遊戲內驗證。
