# ANSWER：補齊 GalaxySpace 地牢磚（ceres_bricks / io_bricks）

## 狀態摘要

- 程式碼、模型、方塊狀態、戰利品表、採掘標籤、語系皆已完成（見下方修改內容）。
- **未完成**：4 張原版 PNG 貼圖尚未複製到 `port/`（見「不確定之處」第 1 點）。在複製之前，兩種磚會顯示缺貼圖。
- 依題目限制，未執行 gradle、未編譯、未跑測試；以下皆為讀檔比對後的結論。

## 原因與依據

原版單一方塊 `DungeonBlocks` 以 meta 區分兩種磚，移植版改為兩個獨立方塊（`ceres_bricks`、`io_bricks`）。

| 項目 | 原版依據 | 移植處理 |
|---|---|---|
| 註冊 | `original/GSBlocks.java` 原始行號 131（`DUNGEON_BLOCKS = new DungeonBlocks().func_149711_c(1.0F)`）、185（`registerBlock`） | `port/GSBlocks.java` 新增 `CERES_BRICKS`、`IO_BRICKS` |
| 硬度 | `GSBlocks.java` 原始行號 131 的 `func_149711_c(1.0F)` = `setHardness` | `strength(1.0F, 5.0F)`（見不確定之處第 3 點） |
| 材質／音效 | `original/DungeonBlocks.java` 第 34 行 `Material.field_151576_e`（ROCK），第 36 行 `SoundType.field_185851_d`（STONE） | `mapColor(MapColor.STONE).sound(SoundType.STONE)` |
| 採掘等級 | `DungeonBlocks.java` 第 37 行 `setHarvestLevel("pickaxe", 3)`；1.12 的 3 級為鑽石級 | `requiresCorrectToolForDrops()`，資料面為 `needs_diamond_tool` 與 `mineable/pickaxe` |
| 掉落 | `DungeonBlocks.java` 第 51–57 行 `getItemDropped` 預設回傳自身 `Item.getItemFromBlock(this)`；第 59–65 行 `damageDropped` 回傳 meta | 每種磚掉落自身（`dropSelf`） |
| 創造分頁 | `DungeonBlocks.java` 第 41–45 行 `getSubBlocks` 列出兩種 meta；分類為 `GENERAL`（第 68–70 行） | 放入 `GSCreativeTabs` 的方塊分頁（`BlockItem` 走 BLOCKS 頁） |
| 渲染層 | `DungeonBlocks.java` 第 92–94 行 `CUTOUT_MIPPED` | 寫入模型 `"render_type": "minecraft:cutout_mipped"`（見不確定之處第 2 點） |
| 不透明性 | `DungeonBlocks.java` 第 72–90 行的布林方法：第 72–74 行回傳 true（`isSideSolid`）、第 76–78 行回傳 true、第 80–82 行回傳 true、第 84–86 行回傳 false、第 88–90 行回傳 false；第 96–98 行 `SOLID` | 使用預設不透明方塊（不呼叫 `noOcclusion`）。原版方法名為混淆名稱，對應 1.20 的哪個旗標是我依回傳值推定的，未逐一查證 |
| 模型 | `original/models/block/ceres_bricks.json`、`io_bricks.json`：parent `galaxyspace:block/dungeon_bricks`，`side` + `overlay` | 移植版已有 `port/models/block/dungeon_bricks.json`，新增兩個子模型 |
| 物品模型 | `original/models/item/ceres_bricks.json`、`io_bricks.json`：parent 指向各自方塊模型 | `port/models/item/*.json` |
| 動畫層 | `original/textures/.../ceres_bricks_layer.png.mcmeta`、`io_bricks_layer.png.mcmeta`：`frametime 2`、共 38 格來回 | 兩個 `.mcmeta` 逐字複製到 `port/textures/` |
| 名稱 | `original/en_US.lang` 第 342–343 行；`original/zh_TW.lang` 第 312–313 行（`tile.<id>.name`） | `block.galaxyspace.<id>`：英文「Ceres/Io Dungeon Brick」，繁中「穀神星地牢磚」、「木衛一地牢磚」 |

## 修改內容

**Java（4 個允許的類別）**

- `port/GSBlocks.java`：新增 `CERES_BRICKS`、`IO_BRICKS`（`Block`，`mapColor STONE`、`SoundType.STONE`、`strength(1.0F, 5.0F)`、`requiresCorrectToolForDrops()`）。
- `port/GSItems.java`：新增兩個 `blockItem`。
- `port/GSCreativeTabs.java`：在 `CERES_DUNGEON_FLOOR` 之後加入兩個物品。
- `port/GSDataGenerators.java`：在方塊清單加入兩筆 `BlockDefinition.selfDropping`，`texture = null`（與 `decoMetalBlocks` 相同做法，多面模型由主資源提供）、`Tool.PICKAXE`、`Tier.DIAMOND`。英文與繁中名稱同原版語系。

**資源（`port/`）**

- `models/block/ceres_bricks.json`、`models/block/io_bricks.json`：新增（內容同原版，並加入 `render_type`）。
- `models/item/ceres_bricks.json`、`models/item/io_bricks.json`：新增。
- `blockstates/ceres_bricks.json`、`blockstates/io_bricks.json`：新增單一 variant，格式同 `ceres_dungeon_top.json`。
- `loot_tables/blocks/ceres_bricks.json`、`io_bricks.json`：新增，格式同 `ceres_dungeon_top.json`，掉落自身。
- `data/minecraft/tags/blocks/needs_diamond_tool.json`：新增，列出兩種磚。
- `data/minecraft/tags/blocks/mineable/pickaxe.json`：加入兩種磚。`needs_iron_tool.json` 未改動。
- `assets/galaxyspace/lang/en_us.json`、`zh_tw.json`：各新增 `block.galaxyspace.ceres_bricks`、`block.galaxyspace.io_bricks`。
- `textures/blocks/solarsystem/ceres/ceres_bricks_layer.png.mcmeta`、`textures/blocks/solarsystem/io/io_bricks_layer.png.mcmeta`：新增（逐字複製原版內容）。

**未修改**：`port/` 既有的 `io_dungeon_bricks`（另一個已存在的方塊 ID，語系為「Io Dungeon Bricks」）、`ceres_dungeon_top`、`ceres_dungeon_floor` 及其他方塊的行為。

## 不確定之處

1. **PNG 貼圖未複製（阻塞項）**：本環境只提供讀、寫、編輯文字的工具，無法複製二進位 PNG。請手動複製下列四個檔案：
   - `original/textures/blocks/solarsystem/ceres/ceres_bricks.png` → `port/textures/blocks/solarsystem/ceres/ceres_bricks.png`
   - `original/textures/blocks/solarsystem/ceres/ceres_bricks_layer.png` → `port/textures/blocks/solarsystem/ceres/ceres_bricks_layer.png`
   - `original/textures/blocks/solarsystem/io/io_bricks.png` → `port/textures/blocks/solarsystem/io/io_bricks.png`
   - `original/textures/blocks/solarsystem/io/io_bricks_layer.png` → `port/textures/blocks/solarsystem/io/io_bricks_layer.png`

   在複製完成前，模型會引用不存在的貼圖。

2. **渲染層**：原版設定 `CUTOUT_MIPPED`（`DungeonBlocks.java` 第 92–94 行）。我把 `"render_type": "minecraft:cutout_mipped"` 寫進模型 JSON，但未能在本環境確認 Forge 1.20.1 的方塊模型是否會讀取此鍵。若不生效，需在客戶端設定 `ItemBlockRenderTypes.setRenderLayer(..., RenderType.cutoutMipped())`。該位置屬於題目允許修改的四個類別之外，因此未改動。

3. **抗爆（resistance）值**：原版只寫 `setHardness(1.0F)`，`Block.java` 副本不在資料夾中，無法查證。我依 1.12 `setHardness` 的慣例（抗爆至少為硬度 × 5）推定為 5.0。若要以原版為準，需確認原版 `Block.setHardness` 實作。

4. **採掘等級**：將 1.12 的 `setHarvestLevel("pickaxe", 3)` 映射為鑽石級（`needs_diamond_tool`），依據是 1.12 等級 3 = 鑽石。該映射是我的推定，未查到原版 `Block.java` 的對照。

5. **未編譯**：`GSBlocks`、`GSItems`、`GSCreativeTabs`、`GSDataGenerators` 的修改僅靠讀檔檢查，未經編譯驗證。`BlockDefinition.selfDropping` 的參數順序與 `Phase3DataGenerators.java` 第 115–136 行一致。

6. **資料生成與手寫檔案重複**：`Phase3DataGenerators` 也會為新方塊產生語系與戰利品表。我依照既有 `ceres_dungeon_top` 的模式，同時保留手寫檔案。兩者內容相同，但若之後執行資料生成，請確認是否產生衝突。

7. **既有 `io_dungeon_bricks`**：移植版已有另一個 ID 為 `io_dungeon_bricks` 的方塊（`GSBlocks.PHASE4_BLOCKS`，`DUNGEON` 類型）。本次依題目使用 `io_bricks`，未合併或移除既有方塊，以保留其他方塊的行為。
