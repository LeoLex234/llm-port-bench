# GalaxySpace 地牢磚移植

已補齊 `galaxyspace:ceres_bricks` 與 `galaxyspace:io_bricks`，兩者都可在 GalaxySpace 的創造模式「方塊」分頁取得。

## 修改內容與原版依據

| 項目 | 1.20.1 實作 | 原版依據 |
| --- | --- | --- |
| 方塊與物品 | 將 Ceres、Io 分別註冊為獨立方塊與同名 `BlockItem`，依原變體順序加入分頁。 | `original/GSBlocks.java` 第 131、185 行。`original/DungeonBlocks.java` 第 33–44、47–49、100–106、113–115 行。 |
| 方塊屬性 | 硬度 1.0、石質聲音，採用具有實心方塊面的立方體。 | `original/GSBlocks.java` 第 131 行。`original/DungeonBlocks.java` 第 33–37、72–74、96–98 行。 |
| 採掘與掉落 | 使用 `mineable/pickaxe`、`needs_diamond_tool` 與 `requiresCorrectToolForDrops()`。正確採掘時掉落一個對應磚塊。資料生成定義也使用鑽石級鎬及自身掉落。 | `original/DungeonBlocks.java` 第 37、51–65、104–106 行。 |
| 模型與貼圖 | 方塊模型沿用雙層父模型，並設定 `minecraft:cutout_mipped`。物品模型繼承各自的方塊模型。底圖、覆蓋圖與動畫設定均逐位元組複製。生成定義保留手寫的雙層模型與方塊狀態。 | `original/DungeonBlocks.java` 第 92–94 行。`original/models/block/ceres_bricks.json`、`original/models/block/io_bricks.json` 第 2–6 行，以及對應的原版物品模型第 2 行。 |
| 英文及繁體中文 | 使用 **Ceres Dungeon Brick**／**穀神星地牢磚**、**Io Dungeon Brick**／**木衛一地牢磚**。 | `original/en_US.lang` 第 342–343 行。`original/zh_TW.lang` 第 312–313 行。 |

## 修改及新增的檔案

- 註冊與生成定義　`port/GSBlocks.java`、`port/GSItems.java`、`port/GSCreativeTabs.java`、`port/GSDataGenerators.java`
- 語系　`port/assets/galaxyspace/lang/en_us.json`、`port/assets/galaxyspace/lang/zh_tw.json`
- 採掘標籤　`port/data/minecraft/tags/blocks/mineable/pickaxe.json`、`port/data/minecraft/tags/blocks/needs_diamond_tool.json`
- 方塊狀態　`port/blockstates/ceres_bricks.json`、`port/blockstates/io_bricks.json`
- 方塊模型　`port/models/block/ceres_bricks.json`、`port/models/block/io_bricks.json`
- 物品模型　`port/models/item/ceres_bricks.json`、`port/models/item/io_bricks.json`
- 掉落表　`port/loot_tables/blocks/ceres_bricks.json`、`port/loot_tables/blocks/io_bricks.json`
- Ceres 素材　`port/textures/blocks/solarsystem/ceres/ceres_bricks.png`、`port/textures/blocks/solarsystem/ceres/ceres_bricks_layer.png`、`port/textures/blocks/solarsystem/ceres/ceres_bricks_layer.png.mcmeta`
- Io 素材　`port/textures/blocks/solarsystem/io/io_bricks.png`、`port/textures/blocks/solarsystem/io/io_bricks_layer.png`、`port/textures/blocks/solarsystem/io/io_bricks_layer.png.mcmeta`
- 本報告　`ANSWER.md`

## 已完成的檢查

- 靜態核對兩個方塊的註冊 ID、同名物品、分頁和資料生成定義。
- 解析相關 JSON，核對方塊狀態、模型、貼圖引用、採掘標籤和掉落表。比對既有鎬標籤項目及語系條目。
- 比對四張 PNG 與兩份動畫設定，確認移植副本與原版位元組完全相同。

## 未執行或未驗證

依題目限制，未執行 Gradle、編譯、資料生成、測試或遊戲。尚未確認生成器實際輸出、遊戲內雙層動畫渲染與採掘結果。
