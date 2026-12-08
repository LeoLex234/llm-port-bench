# 補齊 GalaxySpace 地牢磚（`ceres_bricks`、`io_bricks`）

## 原因與依據（原版檔名與行號）

1. **方塊變體與註冊**
   - `original/GSBlocks.java:131`：`public static final Block DUNGEON_BLOCKS = new DungeonBlocks().func_149711_c(1.0F);` — 硬度為 `1.0F`（對應 1.20.1 `Properties.strength(1.0F)`）。
   - `original/GSBlocks.java:185`：`registerBlock(DUNGEON_BLOCKS, ItemBlockDungeonBlocks.class);` — 註冊對應的方塊物品。
   - `original/DungeonBlocks.java:33-38`：繼承 `Material.field_151576_e`（`Material.ROCK`，對應 `MapColor.STONE` 且需要正確工具採掘 `requiresCorrectToolForDrops()`）、`this.func_149672_a(SoundType.field_185851_d)`（`SoundType.STONE`）、`this.setHarvestLevel("pickaxe", 3)`（稿子採掘等級 3，對應 1.20.1 `minecraft:mineable/pickaxe` 與 `minecraft:needs_diamond_tool`）。
   - `original/DungeonBlocks.java:113-115`：`EnumDungeonBlocks` 定義兩個變體：`CERES_BRICKS(0, "ceres_bricks")` 與 `IO_BRICKS(1, "io_bricks")`，移植版拆分為 `galaxyspace:ceres_bricks` 與 `galaxyspace:io_bricks`。

2. **創造模式分頁**
   - `original/DungeonBlocks.java:40-45`：`func_149666_a` 將 `EnumDungeonBlocks.values()` 的所有變體（`ceres_bricks`、`io_bricks`）加入創造模式分頁。
   - 移植版 `GSCreativeTabs.pageOf`（`port/GSCreativeTabs.java:55`）會將 `BlockItem` 歸類到 `Page.BLOCKS`（`galaxyspace_blocks`），因此於 `all(...)` 加入兩個方塊物品即可呈現於方塊分頁。

3. **採掘、掉落與資料生成**
   - `original/DungeonBlocks.java:37`：`setHarvestLevel("pickaxe", 3)` 對應 `Phase3DataGenerators.Tool.PICKAXE` 與 `Phase3DataGenerators.Tier.DIAMOND`（分別生成 `minecraft:mineable/pickaxe` 與 `minecraft:needs_diamond_tool` 標籤）。
   - `original/DungeonBlocks.java:51-65`：`func_180660_a`（`getItemDropped`）回傳自身物品、`func_180651_a`（`damageDropped`）回傳自身 metadata，表示兩種變體皆為破壞後掉落自身（`dropSelf` / `BlockDefinition.selfDropping`）。
   - `port/Phase3DataGenerators.java:195`：當 `BlockDefinition.texture()` 為 `null` 時會跳過 `cubeAll` 模型生成，保留手寫多層模型資源；同時仍會由資料生成管線產出掉落表、採掘／工具等級標籤與雙語名稱。

4. **模型、渲染層與動態覆蓋層貼圖**
   - `original/models/block/ceres_bricks.json:1-7`、`original/models/block/io_bricks.json:1-7`：皆繼承 `galaxyspace:block/dungeon_bricks`（移植版已存在 `port/models/block/dungeon_bricks.json`），分別指定 `side` 與 `overlay` 貼圖路徑。
   - `original/models/item/ceres_bricks.json:1-3`、`original/models/item/io_bricks.json:1-3`：物品模型分別繼承 `galaxyspace:block/ceres_bricks` 與 `galaxyspace:block/io_bricks`。
   - `original/DungeonBlocks.java:92-94`：`func_180664_k`（`getBlockLayer`）回傳 `BlockRenderLayer.CUTOUT_MIPPED`，於 1.20.1 Forge 在方塊模型中加入 `"render_type": "minecraft:cutout_mipped"` 以保留雙層覆蓋貼圖的透明鏤空渲染，並維持 `port/models/block/dungeon_bricks.json` 原樣以免影響其他方塊。
   - `original/textures/blocks/solarsystem/ceres/ceres_bricks_layer.png.mcmeta:1-45`、`original/textures/blocks/solarsystem/io/io_bricks_layer.png.mcmeta:1-45`：覆蓋層貼圖為 20 幀往返動畫（`frametime: 2`）。

5. **英文與繁體中文名稱**
   - `original/en_us.lang:342`：`tile.ceres_bricks.name=Ceres Dungeon Brick` → `block.galaxyspace.ceres_bricks`
   - `original/en_us.lang:343`：`tile.io_bricks.name=Io Dungeon Brick` → `block.galaxyspace.io_bricks`
   - `original/zh_tw.lang:312`：`tile.ceres_bricks.name=穀神星地牢磚` → `block.galaxyspace.ceres_bricks`
   - `original/zh_tw.lang:313`：`tile.io_bricks.name=木衛一地牢磚` → `block.galaxyspace.io_bricks`

---

## 修改內容

### Java 類別（保留其他方塊行為）
- `port/GSBlocks.java`：新增 `CERES_BRICKS`（`ceres_bricks`）與 `IO_BRICKS`（`io_bricks`），屬性為 `mapColor(MapColor.STONE).sound(SoundType.STONE).strength(1.0F).requiresCorrectToolForDrops()`。
- `port/GSItems.java`：新增對應 `BlockItem`：`CERES_BRICKS`（`ceres_bricks`）與 `IO_BRICKS`（`io_bricks`）。
- `port/GSCreativeTabs.java`：在 `all(...)` 中加入 `GSItems.CERES_BRICKS.get()` 與 `GSItems.IO_BRICKS.get()`。
- `port/GSDataGenerators.java`：在 Phase 3 `blocks` 清單新增 `CERES_BRICKS` 與 `IO_BRICKS` 的 `BlockDefinition.selfDropping(...)`，`texture` 設為 `null`（避免覆寫多層模型），工具為 `Tool.PICKAXE`、等級為 `Tier.DIAMOND`，並設定原版英文與繁體中文名稱。

### 資源檔（新增與更新）
- Blockstates：
  - 新增 `port/blockstates/ceres_bricks.json`
  - 新增 `port/blockstates/io_bricks.json`
- Block Models（含 `"render_type": "minecraft:cutout_mipped"`）：
  - 新增 `port/models/block/ceres_bricks.json`
  - 新增 `port/models/block/io_bricks.json`
- Item Models：
  - 新增 `port/models/item/ceres_bricks.json`
  - 新增 `port/models/item/io_bricks.json`
- 掉落表：
  - 新增 `port/loot_tables/blocks/ceres_bricks.json`
  - 新增 `port/loot_tables/blocks/io_bricks.json`
- 採掘與工具等級標籤：
  - 更新 `port/data/minecraft/tags/blocks/mineable/pickaxe.json`，加入 `galaxyspace:ceres_bricks`、`galaxyspace:io_bricks`
  - 新增 `port/data/minecraft/tags/blocks/needs_diamond_tool.json`，加入 `galaxyspace:ceres_bricks`、`galaxyspace:io_bricks`
- 語系檔：
  - 更新 `port/assets/galaxyspace/lang/en_us.json`，依字母順序加入 `block.galaxyspace.ceres_bricks` 與 `block.galaxyspace.io_bricks`
  - 更新 `port/assets/galaxyspace/lang/zh_tw.json`，依字母順序加入 `block.galaxyspace.ceres_bricks` 與 `block.galaxyspace.io_bricks`
- 動態貼圖 `.mcmeta`：
  - 新增 `port/textures/blocks/solarsystem/ceres/ceres_bricks_layer.png.mcmeta`
  - 新增 `port/textures/blocks/solarsystem/io/io_bricks_layer.png.mcmeta`

---

## 不確定之處與工具限制

1. **PNG 二進位檔未能以目前內建檔案工具複製（工具限制）**
   - 本環境的 `write_file` 工具僅接受 UTF-8 文字 `Content`，未提供 `source` 路徑複製參數或二進位複製工具，且依題目要求禁止使用終端指令，因此以下四個原版 PNG 無法直接以位元組原樣複製到 `port/`（未偽造假檔）：
     - `original/textures/blocks/solarsystem/ceres/ceres_bricks.png` → `port/textures/blocks/solarsystem/ceres/ceres_bricks.png`
     - `original/textures/blocks/solarsystem/ceres/ceres_bricks_layer.png` → `port/textures/blocks/solarsystem/ceres/ceres_bricks_layer.png`
     - `original/textures/blocks/solarsystem/io/io_bricks.png` → `port/textures/blocks/solarsystem/io/io_bricks.png`
     - `original/textures/blocks/solarsystem/io/io_bricks_layer.png` → `port/textures/blocks/solarsystem/io/io_bricks_layer.png`
   - 若環境支援二進位複製，直接將上述四個 PNG 複製至對應路徑即可與已建立的模型、`.mcmeta` 完整銜接。

2. **原版 `isFullCube` / `isFullBlock`（`original/DungeonBlocks.java:84-90`）**
   - 原版同時實作 `func_149662_c`（`isOpaqueCube`）= `true`、`func_149637_q`（`isBlockNormalCube`）= `true`、`isSideSolid` = `true`、`func_193383_a`（`getBlockFaceShape`）= `SOLID`，但 `func_149686_d`（`isFullCube`）與 `func_149730_j`（`isFullBlock`）為 `false`（1.12.2 常見用於讓發光覆蓋層免受平滑光照／AO 異常）。1.20.1 的 `dungeon_bricks.json` 覆蓋層已具 `"shade": false`，搭配模型 `"render_type": "minecraft:cutout_mipped"` 且不加 `.noOcclusion()`（保留完整不透明方塊的面剔除與遮擋）；若實際遊戲內需要完全對應 1.12.2 不參與環境光遮蔽的細微光照表現，可視需要額外覆寫 `Block` 光照屬性。

3. **未執行編譯或測試**
   - 依題目規定未執行 gradle、編譯或測試，已人工逐檔檢查 Java 語法、型別、JSON 結構與原版對照。
