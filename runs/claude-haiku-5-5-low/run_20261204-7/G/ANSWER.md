# 補齊 GalaxySpace 地牢磚（`galaxyspace:ceres_bricks`、`galaxyspace:io_bricks`）

未執行 gradle、編譯或測試；以下修改僅以讀檔比對完成。

## 原因與依據

原版方塊定義在 `original/DungeonBlocks.java`，一個類別以 metadata 區分兩種磚：

| 原版 metadata | 原版 id | 英文 | 繁中 | 來源 |
|---|---|---|---|---|
| 0 | `ceres_bricks` | Ceres Dungeon Brick | 穀神星地牢磚 | `en_US.lang:342` / `zh_TW.lang:312` |
| 1 | `io_bricks` | Io Dungeon Brick | 木衛一地牢磚 | `en_US.lang:343` / `zh_TW.lang:313` |

- 方塊屬性：
  - 建構子 `DungeonBlocks.java:33-38`：材質 ROCK（對應 1.20 `MapColor.STONE`）、聲音 `SoundType.field_185851_d`（STONE）、採掘等級 `setHarvestLevel("pickaxe", 3)`。等級 3 即需要鑽石鎬，對應 1.20 的 `needs_diamond_tool`。
  - 硬度 `GSBlocks.java:131`：`new DungeonBlocks().func_149711_c(1.0F)`，即 `strength(1.0F)`。
- 掉落：`DungeonBlocks.java:51-57`（`func_180660_a`）與 `59-65`（`func_180651_a`）都回傳自身，所以每種磚掉落自己。1.20 改為各自的方塊掉落表。
- 註冊：`GSBlocks.java:185` 以 `ItemBlockDungeonBlocks` 註冊方塊物品，每種 metadata 各一個物品。
- 創造分頁：`DungeonBlocks.java:41-45`（`func_149666_a`）列出全部變體。
- 渲染層：`DungeonBlocks.java:92-94`（`func_180664_k`）為 `CUTOUT_MIPPED`，因為磚面有透明覆蓋層。
- 模型與貼圖：`original/models/block/ceres_bricks.json`、`io_bricks.json` 繼承 `galaxyspace:block/dungeon_bricks`，`side` 為主貼圖，`overlay` 為覆蓋層；物品模型父層為對應方塊模型。
- 動畫：`original/textures/.../ceres_bricks_layer.png.mcmeta` 與 `io_bricks_layer.png.mcmeta` 皆為 `frametime: 2`、20 格來回播放。

## 修改內容

1. **`port/GSBlocks.java`**：在 `CERES_DUNGEON_FLOOR` 後新增 `CERES_BRICKS`、`IO_BRICKS`。兩者皆為 `new Block(...)`，屬性為 `mapColor(STONE)`、`sound(STONE)`、`strength(1.0F)`、`requiresCorrectToolForDrops()`，並附原版行號註解。
2. **`port/GSItems.java`**：新增 `CERES_BRICKS`、`IO_BRICKS` 方塊物品（`blockItem`）。
3. **`port/GSCreativeTabs.java`**：在 `all()` 的 `CERES_DUNGEON_FLOOR` 後加入兩個物品。`pageOf` 對 `BlockItem` 回傳 BLOCKS 分頁，因此會出現在方塊分頁。
4. **`port/GSDataGenerators.java`**：新增 `dungeonBrickBlocks()`（`Tier.DIAMOND`、`Tool.PICKAXE`、掉落自身、`texture = null`），並以 `blocks.addAll(...)` 接入。名稱與原版語系一致。
5. **資源檔（新增）**：
   - `port/blockstates/ceres_bricks.json`、`io_bricks.json`
   - `port/models/block/ceres_bricks.json`、`io_bricks.json`：父層 `galaxyspace:block/dungeon_bricks`，貼圖路徑與原版相同，並加上 `"render_type": "minecraft:cutout_mipped"`。
   - `port/models/item/ceres_bricks.json`、`io_bricks.json`：父層為對應方塊模型。
   - `port/loot_tables/blocks/ceres_bricks.json`、`io_bricks.json`：掉落自身，格式同 `ceres_dungeon_top.json`。
   - `port/data/minecraft/tags/blocks/needs_diamond_tool.json`：新增，內容為兩種磚。
   - `port/textures/blocks/solarsystem/ceres/ceres_bricks_layer.png.mcmeta`、`io/io_bricks_layer.png.mcmeta`：已從原版複製（純文字）。
6. **既有資源更新**：
   - `port/data/minecraft/tags/blocks/mineable/pickaxe.json`：加入兩種磚。
   - `port/assets/galaxyspace/lang/en_us.json`、`zh_tw.json`：加入 `block.galaxyspace.ceres_bricks`、`block.galaxyspace.io_bricks` 的英文與繁中名稱（對應 `tile.<id>.name`）。

## 未完成之處

- **PNG 貼圖未複製**：我的工具只能讀寫文字，無法複製二進位 PNG。需要複製的檔案如下，來源與目的路徑皆已確定：
  - `original/textures/blocks/solarsystem/ceres/ceres_bricks.png` → `port/textures/blocks/solarsystem/ceres/ceres_bricks.png`
  - `original/textures/blocks/solarsystem/ceres/ceres_bricks_layer.png` → `port/textures/blocks/solarsystem/ceres/ceres_bricks_layer.png`
  - `original/textures/blocks/solarsystem/io/io_bricks.png` → `port/textures/blocks/solarsystem/io/io_bricks.png`
  - `original/textures/blocks/solarsystem/io/io_bricks_layer.png` → `port/textures/blocks/solarsystem/io/io_bricks_layer.png`

  在有複製權限的環境中執行上述四個複製後，模型才能取得貼圖。

## 不確定之處

- **`render_type` 鍵**：我假設 1.20.1 Forge 的方塊模型 JSON 支援 `"render_type"`。若不支援，需改為在客戶端設定 `ItemBlockRenderTypes.setRenderLayer(..., RenderType.cutoutMipped())`。
- **抗爆（resistance）**：原版只設定硬度，未設定抗爆值。我以 `strength(1.0F)` 同時設定兩者，與 `GSBlocks.java` 中其他 `strength(x)` 寫法一致；原版 1.12 預設抗爆值未確認。
- **不透明與透明判定**：`DungeonBlocks.java:76-90` 中的 `func_149637_q`、`func_149662_c`、`func_149686_d`、`func_149730_j` 我未逐一對應到 1.20 方法。目前採 1.20 預設（不透明、非 `noOcclusion`）。
- **未編譯、未執行**：依任務限制，上述 Java 與 JSON 皆未驗證；只能保證與原版對照後的一致性。
