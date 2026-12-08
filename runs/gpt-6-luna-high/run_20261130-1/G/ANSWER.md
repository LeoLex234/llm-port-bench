# GalaxySpace 地牢磚移植

## 原版依據

- `original/GSBlocks.java` 左欄原始行號 131（摘錄第 5 行）以 `new DungeonBlocks().func_149711_c(1.0F)` 建立地牢磚，硬度為 1.0。
- `original/DungeonBlocks.java:33-38` 指定岩石材質、石頭音效與 `pickaxe` 採掘等級 3；因此新版採用石頭音效、硬度 1.0、`mineable/pickaxe` 與 `needs_diamond_tool`。
- `original/DungeonBlocks.java:51-65` 的掉落物是方塊本身，變體由狀態決定；拆成兩個獨立方塊後各自掉落自身。
- `original/DungeonBlocks.java:92-94` 指定 `CUTOUT_MIPPED`；新版模型使用 `minecraft:cutout_mipped`，以保留覆層透明與動畫效果。
- `original/models/block/ceres_bricks.json:2-5`、`io_bricks.json:2-5` 指定共用 `dungeon_bricks` 模型及各自的底層／覆層貼圖；`original/models/item/ceres_bricks.json:1-2`、`io_bricks.json:1-3` 指定物品模型沿用方塊模型。
- `original/en_US.lang` 左欄原始行號 342-343（摘錄第 4-5 行）與 `original/zh_TW.lang` 左欄原始行號 312-313（摘錄第 4-5 行）提供英文及繁體中文名稱。

## 修改內容

- 在 `port/GSBlocks.java` 註冊 `ceres_bricks`、`io_bricks`，設定石頭音效、1.0 硬度及正確工具掉落要求；在 `port/GSItems.java` 各自註冊方塊物品，並在 `port/GSCreativeTabs.java` 加入方塊分頁。
- 在 `port/GSDataGenerators.java` 加入自我掉落、鎬挖掘及鑽石工具等級定義，並提供原版雙語名稱。
- 新增兩種方塊的 blockstate、共用原版 `dungeon_bricks` 幾何的方塊模型、物品模型與自我掉落戰利品表；方塊模型指定 cutout-mipped 渲染層。
- 將原版 Ceres、Io 底層貼圖、動畫覆層貼圖及 `.mcmeta` 複製到對應資源路徑；更新中英文語系與鎬／鑽石工具標籤資料。

## 檢查與未確認事項

- 使用 JSON 解析器檢查 12 個新增或更新的 JSON 檔案，皆可解析。
- 比對 6 個複製貼圖／動畫檔與原版來源的 SHA-256，雜湊皆相同。
- 依任務限制，未執行 Gradle、編譯、runData 或遊戲測試。因此 Forge 對模型 `render_type` 的載入及遊戲內渲染效果尚未實際確認。
