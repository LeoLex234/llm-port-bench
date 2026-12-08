# ANSWER：補齊 GalaxySpace 地牢磚（ceres_bricks / io_bricks）

## 原版依據

- `original/GSBlocks.java:131`：`DUNGEON_BLOCKS = new DungeonBlocks().func_149711_c(1.0F)` —
  `func_149711_c` = `setHardness`，硬度 1.0。
- `original/GSBlocks.java:185`：`registerBlock(DUNGEON_BLOCKS, ItemBlockDungeonBlocks.class)` —
  方塊有對應物品（1.12 以 meta 區變體，1.20.1 拆成兩個獨立方塊／物品）。
- `original/DungeonBlocks.java`：
  - 构造子：石材材质、`func_149672_a(SoundType.field_185851_d)` = `setSoundType(STONE)`、
    `setHarvestLevel("pickaxe", 3)`（1.12 鎬等級 3 = 鐵級 → 1.20 的 `requiresCorrectToolForDrops`
    ＋ `mineable/pickaxe` ＋ `needs_iron_tool`）。
  - 列舉 `EnumDungeonBlocks`：`CERES_BRICKS(0, "ceres_bricks")`、`IO_BRICKS(1, "io_bricks")`。
  - `func_180660_a`（`getItemDropped`）／`func_180651_a`（`damageDropped`）：兩種變體各自掉落自身；
    1.20.1 以各自方塊掉落表（drop self）保留。
  - 其余重寫（`isSideSolid`→true、`func_149637_q`/`func_149662_c`→true、`func_149686_d`/`func_149730_j`→false、
    `BlockFaceShape.SOLID`）都是「完整不透明實心方塊」的標準覆蓋；1.20.1 中普通全方塊石質方塊的
    行為即與此一致，不需額外程式（與示範方塊 `ceres_dungeon_top` 同樣用普通 `Block`）。
- `original/en_US.lang:342-343`：`tile.ceres_bricks.name=Ceres Dungeon Brick`、
  `tile.io_bricks.name=Io Dungeon Brick` → `block.galaxyspace.ceres_bricks` / `block.galaxyspace.io_bricks`。
- `original/zh_TW.lang:312-313`：`tile.ceres_bricks.name=穀神星地牢磚`、`tile.io_bricks.name=木衛一地牢磚`。
- `original/models/block/ceres_bricks.json`、`original/models/block/io_bricks.json`：
  parent 為 `galaxyspace:block/dungeon_bricks`，貼圖鍵 `side`＋`overlay`（overlay 為動畫圖層，
  對應 `*_layer.png` 與 `.mcmeta`）。`original/models/item/*.json` 為 parent 指向方塊模型。
- `port/models/block/dungeon_bricks.json` 已存在（side＋overlay 雙層模型），本次直接沿用為 parent。

## 修改內容

### Java（四個可改的註冊／生成類別）

1. `port/GSBlocks.java`：在 `CERES_DUNGEON_FLOOR` 後新增 `CERES_BRICKS`、`IO_BRICKS` 兩個方塊註冊：
   `Properties.of().mapColor(MapColor.STONE).sound(SoundType.STONE).strength(1.0F).requiresCorrectToolForDrops()`
   （對應 setHardness 1.0、STONE 音效、鎬採掘需正確工具；鐵級需求由標籤達成）。
2. `port/GSItems.java`：新增 `CERES_BRICKS`、`IO_BRICKS` 的 `blockItem(...)` 物品註冊。
3. `port/GSCreativeTabs.java`：`all()` 中在 `CERES_DUNGEON_FLOOR` 後加入兩個物品的 `output.accept(...)`；
   二者為 `BlockItem`，`pageOf` 自動歸入 BLOCKS 分頁。
4. `port/GSDataGenerators.java`：在 blocks 清單加入
   `block(GSBlocks.CERES_BRICKS, null, "Ceres Dungeon Brick", "穀神星地牢磚")` 與
   `block(GSBlocks.IO_BRICKS, null, "Io Dungeon Brick", "木衛一地牢磚")`。
   沿用 `Phase3DataGenerators` 管線產生語系、掉落表（dropSelf）與
   `mineable/pickaxe`、`needs_iron_tool` 標籤；texture 傳 `null` 表示模型為手寫主資源
   （與 `decoMetalBlocks()` 的註解「Hand-written multi-face models live in main resources」一致），
   以保留原版的 side＋動畫 overlay 雙層模型，而不是 datagen 的 `cubeAll` 單貼圖模型。

### 資源（仿照 `ceres_dungeon_top` 的示範配置）

- `port/blockstates/ceres_bricks.json`、`port/blockstates/io_bricks.json`：空 variant 指向對應方塊模型。
- `port/models/block/ceres_bricks.json`、`port/models/block/io_bricks.json`：
  parent `galaxyspace:block/dungeon_bricks`，`side`/`overlay` 貼圖路徑與原版模型檔一致
  （`galaxyspace:blocks/solarsystem/{ceres,io}/...`）。
- `port/models/item/ceres_bricks.json`、`port/models/item/io_bricks.json`：parent 指向方塊模型（同原版）。
- `port/loot_tables/blocks/ceres_bricks.json`、`port/loot_tables/blocks/io_bricks.json`：
  單池 drop self＋`survives_explosion`，格式與 `loot_tables/blocks/ceres_dungeon_top.json` 相同。
- `port/data/minecraft/tags/blocks/mineable/pickaxe.json`、`needs_iron_tool.json`：
  在 `ceres_dungeon_floor` 後加入 `galaxyspace:ceres_bricks`、`galaxyspace:io_bricks`。
- `port/assets/galaxyspace/lang/en_us.json`、`zh_tw.json`：新增
  `block.galaxyspace.ceres_bricks` = "Ceres Dungeon Brick"/"穀神星地牢磚"、
  `block.galaxyspace.io_bricks` = "Io Dungeon Brick"/"木衛一地牢磚"（依字母序插入）。
- `port/textures/blocks/solarsystem/ceres/ceres_bricks_layer.png.mcmeta`、
  `port/textures/blocks/solarsystem/io/io_bricks_layer.png.mcmeta`：自 original/ 逐字複製動畫設定。

### PNG（以路徑檔代替，見下方不確定之處）

- `port/textures/blocks/solarsystem/ceres/ceres_bricks.png.txt` → `original/textures/blocks/solarsystem/ceres/ceres_bricks.png`
- `port/textures/blocks/solarsystem/ceres/ceres_bricks_layer.png.txt` → `original/textures/blocks/solarsystem/ceres/ceres_bricks_layer.png`
- `port/textures/blocks/solarsystem/io/io_bricks.png.txt` → `original/textures/blocks/solarsystem/io/io_bricks.png`
- `port/textures/blocks/solarsystem/io/io_bricks_layer.png.txt` → `original/textures/blocks/solarsystem/io/io_bricks_layer.png`

未動到其他方塊（包含既有的 `io_dungeon_bricks`、`io_top`、`io_floor` 等 Phase4 方塊）的任何行為。

## 不確定之處

1. **PNG 無法複製**：本環境工具只能讀寫文字，無法複製二進位圖檔，故四張 PNG 依補充指示以
   「目標檔名＋.txt、內容為來源相對路徑」的文字檔代替；實際檔案需另行以二進位方式從 original/ 複製，
   模型與 mcmeta 均已就緒。
2. **渲染層 `CUTOUT_MIPPED`**（`DungeonBlocks.func_180664_k`）：1.20.1 的模型 JSON 不支援
   `render_type` 欄位，且本題只允許改四個註冊／生成類別、沒有客戶端類別可调用
   `ItemBlockRenderTypes`/`RenderType`，故未在這次修改中設定。該方塊幾何為完整不透明實心方塊，
   與 `ceres_dungeon_top` 相同，視覺差異僅在 cutout 貼圖的 mipmap 過渡；若需要完全一致，
   應在客戶端初始化事件對兩個方塊設定 `CUTOUT_MIPPED`。
3. **爆炸抗性**：1.12 只呼叫 `setHardness(1.0F)`（抗性維持方塊預設值）；1.20.1 此处沿用專案內
   `ceres_dungeon_top`/裝飾金屬的写法 `.strength(1.0F)`（只定硬度、抗性用 Properties 預設），
   與管線既有慣例一致，但嚴格數值可能與 1.12 預設抗性不同。
4. `func_149637_q`／`func_149662_c`／`func_149686_d`／`func_149730_j` 這四個 1.12 SRG 方法
   的現代對應名稱我无法在此環境查證，判定依據是其重寫值（true/true/false/false）構成
   「完整實心方塊」的標準組合，且 1.20.1 普通全方塊方塊的預設行為已相符；如原版語意另有特殊
   之處，需對照 1.12 反編譯原始碼再確認。