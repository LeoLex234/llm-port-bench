# 補齊 GalaxySpace 地牢磚（`ceres_bricks`、`io_bricks`）

## 原因與依據

原版的兩種磚是同一個 meta 方塊 `galaxyspace:dungeon_blocks` 的兩個變體。1.20.1 沒有 metadata，所以拆成兩個獨立方塊，作法和 `ceres_dungeon_top` 相同。

| 行為 | 原版依據 | 1.20.1 寫法 |
|---|---|---|
| 變體 0 = `ceres_bricks`、1 = `io_bricks` | `DungeonBlocks.java:114-115` | 兩個方塊 ID |
| 材質 ROCK（`Material.field_151576_e`） | `DungeonBlocks.java:34` | `mapColor(MapColor.STONE)` |
| 音效 STONE | `DungeonBlocks.java:36` | `sound(SoundType.STONE)` |
| 硬度 1.0 | `GSBlocks.java:131`（`func_149711_c(1.0F)`） | `strength(1.0F)`。1.12 的 setHardness 會把抗爆設成 hardness×5，再由 `getExplosionResistance` 除以 5，實際抗爆等於 1.0，和 `strength(1.0F)` 一樣 |
| 採掘：鎬，等級 3 | `DungeonBlocks.java:37` | 1.12 的等級 3 是鑽石級，所以加入 `mineable/pickaxe` 和 `needs_diamond_tool`。岩石材質必須用正確工具才有掉落，所以加上 `requiresCorrectToolForDrops()` |
| 掉落自己的變體 | `DungeonBlocks.java:51-65`（`getItemDropped` 回傳自身，`damageDropped` 回傳 meta） | 每個方塊各有一份 `dropSelf` 掉落表（含 `survives_explosion`，和示範的 `ceres_dungeon_top` 一致） |
| 創造模式列出全部變體 | `DungeonBlocks.java:41-45` | 加進 GS「方塊」分頁（`pageOf` 會把 BlockItem 歸到 BLOCKS） |
| 物品 | `GSBlocks.java:185`（`ItemBlockDungeonBlocks`） | 兩個 `BlockItem` |
| 渲染層 CUTOUT_MIPPED | `DungeonBlocks.java:92-94` | 方塊模型加上 `"render_type": "minecraft:cutout_mipped"` |
| 不透明、各面實心 | `DungeonBlocks.java:72-82`、`96-98` | 保留預設值（不加 `noOcclusion`） |
| `isFullCube` 回傳 false | `DungeonBlocks.java:84-86` | 1.12 的 `causesSuffocation` 和 `isNormalCube`（決定紅石導電）都要 `isFullCube` 為 true，所以原版這兩種磚不會讓人窒息，也不導電。對應寫成 `isSuffocating(false)` 和 `isRedstoneConductor(false)` |
| 模型：`dungeon_bricks` 父模型加上 side／overlay 貼圖 | `original/models/block/ceres_bricks.json:2-5`、`io_bricks.json:2-5`；物品模型 `models/item/*.json:2` | 照原版搬過來，只多加 `render_type` |
| overlay 動畫 | `ceres_bricks_layer.png.mcmeta:1-45`、`io_bricks_layer.png.mcmeta:1-45` | 原樣複製 |
| 名稱 | `en_US.lang:342-343`、`zh_TW.lang:312-313` | `block.galaxyspace.ceres_bricks` = Ceres Dungeon Brick／穀神星地牢磚；`block.galaxyspace.io_bricks` = Io Dungeon Brick／木衛一地牢磚 |

## 修改內容

**Java（只改了題目允許的四個類別）**
- `port/GSBlocks.java`
  - 新增 `CERES_BRICKS`、`IO_BRICKS`。
  - 新增私有工廠 `dungeonBricks(id)`：STONE 地圖色與音效、`strength(1.0F)`、`requiresCorrectToolForDrops()`、不導電、不窒息。
- `port/GSItems.java`：新增 `CERES_BRICKS`、`IO_BRICKS` 兩個 `BlockItem`。
- `port/GSCreativeTabs.java`：在 `CERES_DUNGEON_FLOOR` 後面加入這兩個物品。
- `port/GSDataGenerators.java`
  - 方塊清單加入兩筆定義，由新的 `dungeonBricks(...)` 產生：PICKAXE、`Tier.DIAMOND`、掉落自身、英文與繁中名稱。
  - 貼圖傳 `null`，和裝飾金屬方塊同一套作法。這樣 `Phase3BlockStates` 會跳過，不會用 `cubeAll` 蓋掉手寫的雙層模型。掉落表、標籤和語系仍由資料生成器產出。

**資源（依照 port 的生成結果，同步手寫）**
- 新增：
  - `port/blockstates/ceres_bricks.json`、`io_bricks.json`
  - `port/models/block/ceres_bricks.json`、`io_bricks.json`（父模型 `galaxyspace:block/dungeon_bricks`，`render_type` 為 `cutout_mipped`）
  - `port/models/item/ceres_bricks.json`、`io_bricks.json`
  - `port/loot_tables/blocks/ceres_bricks.json`、`io_bricks.json`
  - `port/data/minecraft/tags/blocks/needs_diamond_tool.json`
  - `port/textures/blocks/solarsystem/ceres/ceres_bricks_layer.png.mcmeta`、`port/textures/blocks/solarsystem/io/io_bricks_layer.png.mcmeta`
- 更新：
  - `port/data/minecraft/tags/blocks/mineable/pickaxe.json`：加入兩種磚。
  - `port/assets/galaxyspace/lang/en_us.json`、`zh_tw.json`：依字母順序插入兩個名稱。
- 沒有改動 `dungeon_bricks.json` 和其他方塊。

## 不確定之處

1. **PNG 貼圖還沒複製，需要手動處理。** 我能用的工具只能寫文字檔，寫不出二進位內容，所以四張 PNG 目前不在 port 裡。在補上之前，模型會顯示缺少貼圖。請照下表原樣複製（路徑不變，模型已經指向這些位置）：
   - `original/textures/blocks/solarsystem/ceres/ceres_bricks.png` → `port/textures/blocks/solarsystem/ceres/ceres_bricks.png`
   - `original/textures/blocks/solarsystem/ceres/ceres_bricks_layer.png` → `port/textures/blocks/solarsystem/ceres/ceres_bricks_layer.png`
   - `original/textures/blocks/solarsystem/io/io_bricks.png` → `port/textures/blocks/solarsystem/io/io_bricks.png`
   - `original/textures/blocks/solarsystem/io/io_bricks_layer.png` → `port/textures/blocks/solarsystem/io/io_bricks_layer.png`
2. **不導電、不窒息是我依記憶的 SRG 名稱推出來的。** 我把 `func_149686_d` 對應成 `isFullCube`，再依 1.12 的 `causesSuffocation` 和 `isNormalCube` 推論。題目的名稱對照表沒有列出這個 SRG 名稱。如果這個對應有誤，在 `GSBlocks.dungeonBricks` 刪掉 `isRedstoneConductor` 和 `isSuffocating` 兩行即可。其餘屬性不受影響。
3. **鑽石標籤要靠 Phase4 產生。** 依 `Phase3DataGenerators.java:92` 的註解，標籤由 Phase4 的彙總器寫出，但這次沒有提供它的原始碼。我假設它會讀 `phase3Namespaces` 裡的 `Tier.DIAMOND`，並寫出 `needs_diamond_tool`（`Phase3BlockTags` 本身支援 DIAMOND）。手寫的 `needs_diamond_tool.json` 與預期的生成結果一致。
4. **創造模式分頁內的位置是我選的。** 原版是依註冊順序列在 `FAKE_BLOCK` 之後（`GSBlocks.java:184-185`），但 port 的分頁本來就沒照原版順序排，所以我放在穀神星地牢方塊旁邊。
5. 依題目規定，沒有編譯，也沒有跑測試。
