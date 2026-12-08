# GalaxySpace 地牢磚

已補齊 `galaxyspace:ceres_bricks`（穀神星地牢磚）和 `galaxyspace:io_bricks`（木衛一地牢磚）。兩種磚都有對應的方塊物品，列在 GalaxySpace 創造模式的方塊分頁。

## 原版依據與移植方式

| 原版依據 | 1.20.1 移植方式 |
| --- | --- |
| `original/GSBlocks.java` 第 131、185 行 | 註冊地牢磚及其方塊物品，硬度為 `1.0F`。 |
| `original/DungeonBlocks.java` 第 33–38 行 | 使用石頭音效、`mineable/pickaxe` 和 `needs_diamond_tool`，並啟用 `requiresCorrectToolForDrops()`。原版採掘等級 3 對應鑽石級。 |
| `original/DungeonBlocks.java` 第 40–65、113–115 行 | 將原本 metadata 0、1 的變體各自註冊為獨立 ID。兩種方塊物品都加入創造模式分頁，掉落表各自掉落同 ID 的方塊物品。 |
| `original/DungeonBlocks.java` 第 92–94 行、`original/models/block/ceres_bricks.json` 與 `io_bricks.json` 各第 2–5 行、兩種原版物品模型各第 2 行 | 方塊模型採用 `minecraft:cutout_mipped`，透過共用立方體模型疊合原版底圖和動畫覆層。方塊物品沿用各自的方塊模型。PNG 與動畫設定直接複製。 |
| `original/en_US.lang` 第 342–343 行、`original/zh_TW.lang` 第 312–313 行 | 沿用原版中英文名稱，鍵名改用 `block.galaxyspace.<id>`。 |

`GSDataGenerators` 使用既有的自掉落定義，讓生成管線涵蓋掉落表、採掘標籤與語系。模型與方塊狀態由手寫資源提供，以保留動畫覆層。

## 修改的檔案

下列路徑皆相對於 `port/`。

| 目錄 | 檔案 |
| --- | --- |
| 根目錄 | `GSBlocks.java`、`GSItems.java`、`GSCreativeTabs.java`、`GSDataGenerators.java` |
| `blockstates/` | `ceres_bricks.json`、`io_bricks.json` |
| `models/block/` | `ceres_bricks.json`、`io_bricks.json`、`dungeon_brick_layers.json` |
| `models/item/` | `ceres_bricks.json`、`io_bricks.json` |
| `loot_tables/blocks/` | `ceres_bricks.json`、`io_bricks.json` |
| `data/minecraft/tags/blocks/` | `mineable/pickaxe.json`、`needs_diamond_tool.json` |
| `assets/galaxyspace/lang/` | `en_us.json`、`zh_tw.json` |
| `textures/blocks/solarsystem/ceres/` | `ceres_bricks.png`、`ceres_bricks_layer.png`、`ceres_bricks_layer.png.mcmeta` |
| `textures/blocks/solarsystem/io/` | `io_bricks.png`、`io_bricks_layer.png`、`io_bricks_layer.png.mcmeta` |

另新增目前資料夾的 `ANSWER.md`。

## 檢查與待驗證事項

- 靜態檢視四個 Java 類別的註冊引用，解析 13 個新增或更新的 JSON，核對方塊狀態、模型、貼圖、掉落、標籤及語系的 ID。四張 PNG 與兩份動畫設定均與原版逐位元組一致。
- 初次檢視時執行的 `git status --short` 列出了上層儲存庫的路徑。後續檔案讀寫均限於題目資料夾。
- 依題示未執行 Gradle、編譯、資料生成、測試或遊戲。實際採掘結果、創造模式顯示、生成輸出與動畫渲染仍待執行環境驗證。
- 題目附的原版模型引用 `dungeon_bricks` 父模型，但副本未附該檔。移植版依兩張貼圖和方塊外形重建雙層立方體，原父模型的細部幾何無法比對。
