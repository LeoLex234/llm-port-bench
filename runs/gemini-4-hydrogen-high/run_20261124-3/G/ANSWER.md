# 補齊 GalaxySpace 地牢磚（`galaxyspace:ceres_bricks`、`galaxyspace:io_bricks`）

## 一、原因與原版依據

1. **方塊變體與 ID**
   - `original/DungeonBlocks.java` 第 113–115 行：`EnumDungeonBlocks` 定義兩個變體 `CERES_BRICKS(0, "ceres_bricks")` 與 `IO_BRICKS(1, "io_bricks")`。1.20.1 移植版拆分為獨立方塊 `galaxyspace:ceres_bricks` 與 `galaxyspace:io_bricks`。

2. **方塊屬性（硬度、材質、音效、採掘需求）**
   - `original/GSBlocks.java` 原始行號 `131`：`new DungeonBlocks().func_149711_c(1.0F)`，設定硬度為 `1.0F`（對應 1.20.1 `Properties.strength(1.0F)`）。
   - `original/DungeonBlocks.java` 第 34 行：`super(Material.field_151576_e)`（`Material.ROCK`），對應 `MapColor.STONE` 與 `requiresCorrectToolForDrops()`。
   - `original/DungeonBlocks.java` 第 36 行：`this.func_149672_a(SoundType.field_185851_d)`，對應 `SoundType.STONE`。
   - `original/DungeonBlocks.java` 第 37 行：`this.setHarvestLevel("pickaxe", 3)`，1.12.2 Forge 採掘等級 3 為鑽石級工具，對應 1.20.1 `minecraft:mineable/pickaxe` 與 `minecraft:needs_diamond_tool`（以及 `Phase3DataGenerators.Tool.PICKAXE`、`Phase3DataGenerators.Tier.DIAMOND`）。

3. **對應物品與創造模式分頁**
   - `original/GSBlocks.java` 原始行號 `185`：`registerBlock(DUNGEON_BLOCKS, ItemBlockDungeonBlocks.class)`。
   - `original/DungeonBlocks.java` 第 40–45 行：`func_149666_a` 將 `EnumDungeonBlocks.values()` 加入創造模式分頁。在 1.20.1 中由 `GSCreativeTabs.all(...)` 輸出 `BlockItem`，並經 `GSCreativeTabs.pageOf(...)`（`port/GSCreativeTabs.java` 第 55 行）歸入 `GSCreativeTabs.BLOCKS`（`galaxyspace_blocks`）。

4. **掉落行為**
   - `original/DungeonBlocks.java` 第 51–65 行：`func_180660_a`（`getItemDropped`）與 `func_180651_a`（`damageDropped`）回傳自身與對應 metadata，對應 1.20.1 各自方塊掉落表（`dropSelf` / `minecraft:item` 掉落自身）。

5. **模型、渲染層與動態貼圖**
   - `original/models/block/ceres_bricks.json` 第 1–7 行與 `original/models/block/io_bricks.json` 第 1–7 行：皆以 `galaxyspace:block/dungeon_bricks`（對應現有 `port/models/block/dungeon_bricks.json`）為父模型，指定 `"side"` 底圖與 `"overlay"` 發光／無陰影覆蓋層。
   - `original/DungeonBlocks.java` 第 92–94 行：`func_180664_k` 回傳 `BlockRenderLayer.CUTOUT_MIPPED`，於 1.20.1 方塊模型 JSON 中加入 `"render_type": "minecraft:cutout_mipped"`。
   - `original/models/item/ceres_bricks.json` 第 1–3 行與 `original/models/item/io_bricks.json` 第 1–3 行：物品模型分別繼承對應方塊模型。
   - `original/textures/blocks/solarsystem/ceres/ceres_bricks_layer.png.mcmeta` 第 1–45 行與 `original/textures/blocks/solarsystem/io/io_bricks_layer.png.mcmeta` 第 1–45 行：提供 `overlay` 層動畫影格設定。

6. **語系名稱**
   - `original/en_us.lang` 原始行號 `342`：`tile.ceres_bricks.name=Ceres Dungeon Brick`；原始行號 `343`：`tile.io_bricks.name=Io Dungeon Brick`。
   - `original/zh_tw.lang` 原始行號 `312`：`tile.ceres_bricks.name=穀神星地牢磚`；原始行號 `313`：`tile.io_bricks.name=木衛一地牢磚`。

---

## 二、修改與新增內容

### 1. 修改四個 GS 註冊／生成類別
- `port/GSBlocks.java`：新增 `CERES_BRICKS`（`"ceres_bricks"`）與 `IO_BRICKS`（`"io_bricks"`），使用 `MapColor.STONE`、`SoundType.STONE`、`strength(1.0F)`、`requiresCorrectToolForDrops()`。
- `port/GSItems.java`：新增 `CERES_BRICKS` 與 `IO_BRICKS` 的 `BlockItem`（`blockItem(...)`）。
- `port/GSCreativeTabs.java`：於 `all(...)` 中加入 `GSItems.CERES_BRICKS.get()` 與 `GSItems.IO_BRICKS.get()`。
- `port/GSDataGenerators.java`：於 `blocks` 清單加入 `CERES_BRICKS` 與 `IO_BRICKS` 的 `Phase3DataGenerators.BlockDefinition`，`texture` 設為 `null`（沿用 `decoMetalBlocks()` 作法，保留手寫雙層模型與 `render_type` 不被 `cubeAll` 覆寫），工具設為 `Tool.PICKAXE`、等級設為 `Tier.DIAMOND`，自掉落並附上英文與繁體中文名稱。

### 2. 新增／更新資源與資料檔案
- Blockstates：
  - 新增 `port/blockstates/ceres_bricks.json`
  - 新增 `port/blockstates/io_bricks.json`
- Block models（含 `"render_type": "minecraft:cutout_mipped"` 與原版雙層貼圖鍵）：
  - 新增 `port/models/block/ceres_bricks.json`
  - 新增 `port/models/block/io_bricks.json`
- Item models：
  - 新增 `port/models/item/ceres_bricks.json`
  - 新增 `port/models/item/io_bricks.json`
- 貼圖動畫中繼資料：
  - 新增 `port/textures/blocks/solarsystem/ceres/ceres_bricks_layer.png.mcmeta`
  - 新增 `port/textures/blocks/solarsystem/io/io_bricks_layer.png.mcmeta`
- 方塊掉落表：
  - 新增 `port/loot_tables/blocks/ceres_bricks.json`
  - 新增 `port/loot_tables/blocks/io_bricks.json`
- 採掘標籤：
  - 更新 `port/data/minecraft/tags/blocks/mineable/pickaxe.json`（加入 `galaxyspace:ceres_bricks`、`galaxyspace:io_bricks`）
  - 新增 `port/data/minecraft/tags/blocks/needs_diamond_tool.json`（含 `galaxyspace:ceres_bricks`、`galaxyspace:io_bricks`）
- 語系檔：
  - 更新 `port/assets/galaxyspace/lang/en_us.json`（加入 `block.galaxyspace.ceres_bricks` 與 `block.galaxyspace.io_bricks`）
  - 更新 `port/assets/galaxyspace/lang/zh_tw.json`（加入 `block.galaxyspace.ceres_bricks` 與 `block.galaxyspace.io_bricks`）

---

## 三、不確定之處與限制

1. **四個原版 PNG 二進位貼圖無法透過目前工具複製**
   - 本次環境禁止執行任何終端指令，且內建 `write_file` 工具僅支援文字 `Content` 參數、不支援以 `source` 路徑複製二進位檔（`read_file` 讀取 PNG 亦僅供視覺檢視而非輸出原始位元組）。因此下列四個 PNG 檔尚未複製到 `port/`，需另行以檔案複製補齊：
     - `original/textures/blocks/solarsystem/ceres/ceres_bricks.png` → `port/textures/blocks/solarsystem/ceres/ceres_bricks.png`
     - `original/textures/blocks/solarsystem/ceres/ceres_bricks_layer.png` → `port/textures/blocks/solarsystem/ceres/ceres_bricks_layer.png`
     - `original/textures/blocks/solarsystem/io/io_bricks.png` → `port/textures/blocks/solarsystem/io/io_bricks.png`
     - `original/textures/blocks/solarsystem/io/io_bricks_layer.png` → `port/textures/blocks/solarsystem/io/io_bricks_layer.png`
2. **`original/ItemBlockDungeonBlocks.java` 未附於 `original/` 中**
   - 依 `original/GSBlocks.java`（`185`）與語系檔／題目說明推論其僅負責 metadata 變體名稱對應，無額外特殊物品行為，因此以標準 `BlockItem` 註冊；若原版 `ItemBlockDungeonBlocks` 曾包含額外 tooltip 或堆疊設定，本快照中無法驗證。
3. **`DungeonBlocks.java` 第 84–90 行（`func_149686_d` 與 `func_149730_j` 回傳 `false`）**
   - 移植版使用標準 `Block`（全方塊模型 `dungeon_bricks.json`）搭配 `"render_type": "minecraft:cutout_mipped"`；因無法編譯與啟動遊戲，實際遊戲內 `cutout_mipped` 與鄰接面光影表現未經實測。
4. **未執行編譯、Datagen 與測試**
   - 依題目規定未執行 gradle、編譯或測試，上述 Java 與 JSON 修改皆以靜態對照完成。
