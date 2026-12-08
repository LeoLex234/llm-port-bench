# GalaxySpace 地牢磚補齊

已新增 `galaxyspace:ceres_bricks` 與 `galaxyspace:io_bricks`，僅修改題目允許的四個 GS 類別與兩種磚所需的資源。

## 原因與原版依據

- `original/DungeonBlocks.java:114-115`：兩種變體分別為 CERES_BRICKS（metadata 0）與 IO_BRICKS（metadata 1）；移植後各用獨立 ID。
- `original/GSBlocks.java` 摘錄原始第 **131** 行：`DUNGEON_BLOCKS` 硬度為 **1.0F**；原始第 **185** 行：註冊對應 ItemBlock。沒有套用其他地牢地板／頂部的硬度 3.0。
- `original/DungeonBlocks.java:36-37`：石頭音效、pickaxe 採收等級 **3**。使用 `requiresCorrectToolForDrops()`、`mineable/pickaxe` 與 `needs_diamond_tool`；沒有降低為石鎬或鐵鎬。
- `original/DungeonBlocks.java:41-44`：創造模式列出兩個變體；第 47-64 行：選取及掉落保留各自變體。移植版使用兩個 BlockItem，放入既有 GS 方塊分頁，兩張掉落表分別掉落自身。
- `original/DungeonBlocks.java:84-93`：非不透明方塊，渲染層為 `CUTOUT_MIPPED`。新方塊設定 `noOcclusion()`，各自模型設定 `minecraft:cutout_mipped`，不修改共用模型。
- `original/models/block/ceres_bricks.json:2-6`、`original/models/block/io_bricks.json:2-6`：沿用 `galaxyspace:block/dungeon_bricks`，包含 `side` 與 `overlay`。`original/models/item/ceres_bricks.json:2`、`original/models/item/io_bricks.json:2`：物品繼承各自方塊模型。
- `original/textures/blocks/solarsystem/ceres/ceres_bricks_layer.png.mcmeta:3` 及 io 同名覆層描述第 3 行：`frametime` 為 2；完整複製兩份描述及四張 PNG，保留動畫幀序。
- `original/en_US.lang` 摘錄原始第 **342-343** 行：`Ceres Dungeon Brick`、`Io Dungeon Brick`；`original/zh_TW.lang` 摘錄原始第 **312-313** 行：`穀神星地牢磚`、`木衛一地牢磚`。

## 修改與新增檔案

| 檔案 | 內容 |
| --- | --- |
| `port/GSBlocks.java` | 新增兩個方塊註冊，硬度 1.0、石頭音效、正確工具採收及不透明度設定。 |
| `port/GSItems.java` | 新增兩個 BlockItem。 |
| `port/GSCreativeTabs.java` | 將兩個物品加入既有分頁輸出，沿用 BlockItem 的 BLOCKS 分類。 |
| `port/GSDataGenerators.java` | 新增兩筆 selfDropping 定義、PICKAXE／DIAMOND 及原版雙語名稱；texture 使用 null，避免生成器以 cube_all 覆寫手寫模型。 |
| `port/assets/galaxyspace/lang/en_us.json`、`port/assets/galaxyspace/lang/zh_tw.json` | 新增兩種磚的方塊名稱。 |
| `port/data/minecraft/tags/blocks/mineable/pickaxe.json` | 追加兩個 ID，保留既有項目。 |
| `port/data/minecraft/tags/blocks/needs_diamond_tool.json` | 新增兩個 ID，`replace: false`。 |
| `port/blockstates/ceres_bricks.json`、`port/blockstates/io_bricks.json` | 空狀態指向各自模型。 |
| `port/models/block/ceres_bricks.json`、`port/models/block/io_bricks.json` | 原版雙層材質路徑與 cutout_mipped 渲染設定。 |
| `port/models/item/ceres_bricks.json`、`port/models/item/io_bricks.json` | 繼承各自方塊模型。 |
| `port/loot_tables/blocks/ceres_bricks.json`、`port/loot_tables/blocks/io_bricks.json` | 各自掉落一個自身物品，沿用範例的爆炸存活條件。 |
| `port/textures/blocks/solarsystem/ceres/ceres_bricks.png` | 複製原版基底貼圖。 |
| `port/textures/blocks/solarsystem/ceres/ceres_bricks_layer.png` | 複製原版覆層貼圖。 |
| `port/textures/blocks/solarsystem/ceres/ceres_bricks_layer.png.mcmeta` | 複製原版動畫描述。 |
| `port/textures/blocks/solarsystem/io/io_bricks.png` | 複製原版基底貼圖。 |
| `port/textures/blocks/solarsystem/io/io_bricks_layer.png` | 複製原版覆層貼圖。 |
| `port/textures/blocks/solarsystem/io/io_bricks_layer.png.mcmeta` | 複製原版動畫描述。 |
| `ANSWER.md` | 本次修改、依據與驗證限制。 |

## 已做的檢查

- 靜態核對兩個 ID 的方塊／物品註冊、創造分頁輸出與資料生成定義。
- 對照 `port/Phase3DataGenerators.java:195-198`：null texture 會保留手寫模型；第 276-281 行處理自身掉落，第 360-363 行支援 DIAMOND 標籤。該參考檔未修改。
- 四張複製 PNG 與兩份 mcmeta 均逐一比較 SHA-256，全部與 original 對應檔案相同。
- 未修改既有方塊定義、共用 `dungeon_bricks` 模型或既有石／鐵工具標籤，未修改任何測試。

## 未做或不確定之處

依本題限制，未執行 Gradle、runData、編譯、GameTest、回歸測試或遊戲。資源依題目提供的 port 範例位置補齊；實際載入、生成器執行、採收掉落與動畫顯示尚未以執行結果驗證。
