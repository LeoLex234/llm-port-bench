# 補齊 GalaxySpace 地牢磚：ceres_bricks / io_bricks

## 阻礙項（先看）

- **四張 PNG 尚未複製，移植版貼圖目前缺失。** 本工具只能讀寫文字，無法以 `source` 路徑複製二進位 PNG。請在有檔案複製能力的環境執行以下四個複製：
  - `original/textures/blocks/solarsystem/ceres/ceres_bricks.png` → `port/textures/blocks/solarsystem/ceres/ceres_bricks.png`
  - `original/textures/blocks/solarsystem/ceres/ceres_bricks_layer.png` → `port/textures/blocks/solarsystem/ceres/ceres_bricks_layer.png`
  - `original/textures/blocks/solarsystem/io/io_bricks.png` → `port/textures/blocks/solarsystem/io/io_bricks.png`
  - `original/textures/blocks/solarsystem/io/io_bricks_layer.png` → `port/textures/blocks/solarsystem/io/io_bricks_layer.png`
- 未執行 gradle、編譯或測試（依題目限制）。以下正確性皆以閱讀程式碼確認。

## 原因與依據

| 項目 | 原版依據 | 移植處理 |
|---|---|---|
| 方塊存在、兩種變體 | `original/DungeonBlocks.java:114-115`（`CERES_BRICKS(0,"ceres_bricks")`、`IO_BRICKS(1,"io_bricks")`）；`original/GSBlocks.java:131,185` | 註冊 `CERES_BRICKS`、`IO_BRICKS` 兩個方塊與方塊物品 |
| 硬度 | `original/GSBlocks.java:131` `new DungeonBlocks().func_149711_c(1.0F)` | `strength(1.0F)` |
| 聲音 | `original/DungeonBlocks.java:36` `func_149672_a(SoundType.field_185851_d)`（STONE） | `sound(SoundType.STONE)` |
| 採掘等級 | `original/DungeonBlocks.java:37` `setHarvestLevel("pickaxe", 3)`（等級 3 = 鑽石鎬） | `requiresCorrectToolForDrops()`、`mineable/pickaxe`、`needs_diamond_tool` |
| 掉落 | `original/DungeonBlocks.java:51-57` 掉落自身；`:59-65` `damageDropped` 回傳 meta | 每個變體各自掉落自己（獨立方塊，`dropSelf`） |
| 渲染層 | `original/DungeonBlocks.java:92-93` `CUTOUT_MIPPED` | 見下方「不確定之處」 |
| 不透明／遮擋 | `original/DungeonBlocks.java:76-90`（`func_149662_c`=true，`func_149686_d`=false，`func_149730_j`=false） | 維持預設 `Properties`（不透明，與 `ceres_dungeon_top` 相同） |
| 模型 | `original/models/block/ceres_bricks.json`、`io_bricks.json`（parent `dungeon_bricks`，side + overlay） | 新增同內容的 block 模型；`port/models/block/dungeon_bricks.json` 已存在 |
| 物品模型 | `original/models/item/*_bricks.json`（parent 方塊模型） | 新增 item 模型，parent 指向方塊模型 |
| 動畫貼圖 | `original/textures/.../*_bricks_layer.png.mcmeta`（frametime 2，0–19–1 往返） | 原文複製到 port |
| 名稱 | `original/en_US.lang:342-343`、`original/zh_TW.lang:312-313` | en：Ceres Dungeon Brick／Io Dungeon Brick；zh：穀神星地牢磚／木衛一地牢磚；`block.galaxyspace.*` 鍵 |

## 修改內容

**Java（四個允許的類別）**

- `port/GSBlocks.java`：`CERES_BRICKS`、`IO_BRICKS` 註冊（`Properties.of().mapColor(STONE).sound(STONE).strength(1.0F).requiresCorrectToolForDrops()`），附原版行號註解。
- `port/GSItems.java`：以 `blockItem` 註冊兩個方塊物品 `ceres_bricks`、`io_bricks`。
- `port/GSCreativeTabs.java`：兩個物品加入方塊分頁，放在 `CERES_DUNGEON_FLOOR` 之後。
- `port/GSDataGenerators.java`：新增 `dungeonBrickBlocks()`，以 `Phase3DataGenerators.BlockDefinition` 註冊（texture 為 null，因分層模型為手寫；工具 PICKAXE、等級 DIAMOND；掉落自身），並在 `gatherData` 加入 `blocks.addAll(dungeonBrickBlocks())`。

**資源（port/）**

- `blockstates/ceres_bricks.json`、`blockstates/io_bricks.json`：`variants ""` 指向各自的方塊模型。
- `models/block/ceres_bricks.json`、`models/block/io_bricks.json`：parent `galaxyspace:block/dungeon_bricks`，side/overlay 貼圖路徑與原版相同。
- `models/item/ceres_bricks.json`、`models/item/io_bricks.json`：parent 指向方塊模型。
- `textures/blocks/solarsystem/ceres/ceres_bricks_layer.png.mcmeta`、`textures/blocks/solarsystem/io/io_bricks_layer.png.mcmeta`：與原版逐字相同（PNG 見阻礙項）。
- `loot_tables/blocks/ceres_bricks.json`、`loot_tables/blocks/io_bricks.json`：格式與 `ceres_dungeon_top` 相同，掉落自身。
- `data/minecraft/tags/blocks/mineable/pickaxe.json`：加入 `galaxyspace:ceres_bricks`、`galaxyspace:io_bricks`。
- `data/minecraft/tags/blocks/needs_diamond_tool.json`（新檔，`replace: false`）：加入兩個方塊。
- `assets/galaxyspace/lang/en_us.json`、`zh_tw.json`：加入 `block.galaxyspace.ceres_bricks`、`block.galaxyspace.io_bricks`（方塊物品的翻譯鍵與方塊相同）。

## 不確定之處

1. **渲染層未設定。** 原版為 CUTOUT_MIPPED（`DungeonBlocks.java:92-93`）。Java 端需在客戶端設定渲染層，而允許修改的四個類別中沒有客戶端類別。我也未確認 1.20 Forge 是否支援模型 JSON 的 `render_type` 欄位，因此沒有加入。若貼圖帶透明像素，會看到錯誤的面渲染，需要補上。
2. **爆炸抗性。** 原版只設定硬度（`func_149711_c`），未設定抗性。`strength(1.0F)` 會同時把爆炸抗性設為 1.0。我未能確認 1.12 `Block` 的預設 `blockResistance`，因此此處可能與原版有差異。
3. **掉落資料來源重複。** `ceres_dungeon_top` 同時有手寫的 loot table 與 `GSDataGenerators` 的 Phase3 定義。本次對兩種磚採相同做法，若 datagen 與手寫檔案寫到同一路徑，可能衝突，需要確認。
4. **語言檔為手寫。** `Phase3DataGenerators.register` 沒有註冊 `Phase3Language`，因此語系名稱直接寫在 `port/assets/.../lang` 中。
5. **創造分頁位置。** 原版分頁未在本題檔案中指定，此處放在 `CERES_DUNGEON_FLOOR` 之後。`DungeonBlocks.java:68-69` 的分類為 GENERAL。
6. **`needs_diamond_tool` 是新檔。** 原版等級 3 對應鑽石，這是依 1.12 採掘等級慣例推定的，本次未在檔案中找到直接依據。
