# 補齊 GalaxySpace 地牢磚（`ceres_bricks` / `io_bricks`）

## 1. 原版行為與依據

| 項目 | 原版依據 | 原版值 |
| --- | --- | --- |
| 兩個變體 | `original/DungeonBlocks.java:113-137`（`EnumDungeonBlocks`：`CERES_BRICKS(0,"ceres_bricks")`、`IO_BRICKS(1,"io_bricks")`） | meta 0 / 1，變體名即 1.20 的方塊 id |
| 材質（material） | `DungeonBlocks.java:34` `super(Material.field_151576_e)` = `Material.ROCK` | → `mapColor(MapColor.STONE)` |
| 硬度 | `original/GSBlocks.java:131` `new DungeonBlocks().func_149711_c(1.0F)`（`func_149711_c` = `setHardness`） | 1.0 |
| 音效 | `DungeonBlocks.java:36` `func_149672_a(SoundType.field_185851_d)`（= `setSoundType(SoundType.STONE)`） | `SoundType.STONE` |
| 採掘 | `DungeonBlocks.java:37` `setHarvestLevel("pickaxe", 3)` | 鎬、等級 3（鑽石） |
| 掉落 | `DungeonBlocks.java:51-65`：`func_180660_a`（`getItemDropped`）回傳自身的 ItemBlock、`func_180651_a`（`damageDropped`）回傳自身 meta | 各變體掉落自己 |
| 渲染層 | `DungeonBlocks.java:92-94` `func_180664_k()` = `getBlockLayer` 回傳 `CUTOUT_MIPPED` | cutout_mipped |
| 物品 | `original/GSBlocks.java:185` `registerBlock(DUNGEON_BLOCKS, ItemBlockDungeonBlocks.class)` | 每個變體一個物品 |
| 創造模式 | `DungeonBlocks.java:41-45` `func_149666_a` 列出全部變體；`getCategory`（:68-70）= `EnumSortCategoryBlock.GENERAL` | GS 方塊頁 |
| 英文名稱 | `original/en_US.lang:342-343` `tile.ceres_bricks.name=Ceres Dungeon Brick`、`tile.io_bricks.name=Io Dungeon Brick` | 單數 "Brick"（照抄原版） |
| 繁中名稱 | `original/zh_TW.lang:312-313` `穀神星地牢磚`、`木衛一地牢磚` | — |
| 模型 | `original/models/block/{ceres,io}_bricks.json`、`original/models/item/{ceres,io}_bricks.json` | 兩層模型，parent `galaxyspace:block/dungeon_bricks`，貼圖 `side` + `overlay` |
| 貼圖 | `original/textures/blocks/solarsystem/ceres/ceres_bricks{,_layer}.png(+.mcmeta)`、`.../io/io_bricks{,_layer}.png(+.mcmeta)` | `_layer` 為 20 格來回動畫、`frametime` 2 |

1.12 的 `tile.<id>.name` 對應 1.20 的 `block.galaxyspace.<id>`，所以兩個鍵是
`block.galaxyspace.ceres_bricks` 與 `block.galaxyspace.io_bricks`。

注意：移植版已存在的 `galaxyspace:io_dungeon_bricks`（`port/GSBlocks.java` PHASE4 清單，`DUNGEON` profile）
是原版 `BlockIoBlocks` 的變體，與 `DungeonBlocks` 的 `io_bricks` 是不同方塊，因此沒有改動它，
也沒有重用它的 id；其他方塊的行為一律未動。

## 2. 修改內容

### `port/GSBlocks.java`
* 在 `CERES_DUNGEON_FLOOR` 之後新增 `CERES_BRICKS`、`IO_BRICKS` 兩個 `RegistryObject<Block>`
  （id 直接用原版變體名 `ceres_bricks` / `io_bricks`）。
* 新增 `dungeonBricks(String id)` 私有工廠：
  `Properties.of().mapColor(MapColor.STONE).sound(SoundType.STONE).strength(1.0F).requiresCorrectToolForDrops()`。
  `requiresCorrectToolForDrops()` 對應 1.12 `setHarvestLevel` 造成的「沒有正確工具就不掉落」；
  等級本身改用 1.20 的 tag 表達（見下）。

### `port/GSItems.java`
* 在 `CERES_DUNGEON_FLOOR` 之後用既有的 `blockItem(...)` 管線新增 `CERES_BRICKS`、`IO_BRICKS`
  兩個 `BlockItem`（對應原版的 `ItemBlockDungeonBlocks`，每個 meta 一個物品）。

### `port/GSCreativeTabs.java`
* `all(...)` 中在 `CERES_DUNGEON_FLOOR` 之後 `output.accept(...)` 兩個新物品。
  `pageOf` 對 `BlockItem` 已回傳 `Page.BLOCKS`，所以兩者落在「GalaxySpace: Blocks / 星空|方塊」分頁，
  與原版 GS 方塊頁 + `EnumSortCategoryBlock.GENERAL` 一致。

### `port/GSDataGenerators.java`
* 在 phase-3 `blocks` 清單（`CERES_DUNGEON_FLOOR` 之後）加入兩筆 `BlockDefinition`，附上語系行號註解。
* 新增 `dungeonBricks(block, english, chinese)` 工廠：`BlockDefinition.selfDropping(...)`、
  `Tool.PICKAXE`、`Tier.DIAMOND`、`texture = null`。
  * `selfDropping` → `Phase3BlockLoot.generate()`（`Phase3DataGenerators.java:274-284`）產生 `dropSelf` 掉落表，
    對應原版 `getItemDropped` / `damageDropped` 的「掉自己」。
  * `Tier.DIAMOND` → `Phase3DataGenerators.java:362-364` 的 `BlockTags.NEEDS_DIAMOND_TOOL`，
    即 1.12 harvest level 3；`Tool.PICKAXE` → `BlockTags.MINEABLE_WITH_PICKAXE`。
  * `texture = null`：`Phase3BlockStates.registerStatesAndModels()`（`Phase3DataGenerators.java:195`）會跳過，
    不產生 `cube_all` 模型——這兩種磚是雙層模型，必須用手寫資源，做法與 `decoMetalBlocks()`
    （`GSDataGenerators.java:191` 的「Null texture: hand-written main resources」）相同。

### 新增／更新的資源（沿用 `ceres_dungeon_top` 示範的路徑慣例）
* `port/blockstates/{ceres,io}_bricks.json` — 單一 variant 指向 `galaxyspace:block/<id>`。
* `port/models/block/{ceres,io}_bricks.json` — 照抄原版：parent `galaxyspace:block/dungeon_bricks`
  （該 parent 已存在於 `port/models/block/dungeon_bricks.json`，含 `#side` 本體層與 `#overlay` 疊加層），
  貼圖 `side`/`overlay` 指向 `galaxyspace:blocks/solarsystem/<body>/<id>{,_layer}`，
  並加上 `"render_type": "minecraft:cutout_mipped"` 取代 1.12 的 `func_180664_k()`
  （題目允許「在模型或客戶端設定渲染層」；客戶端設定類別不在可修改範圍內，故寫在模型裡，
  且寫在兩個子模型而非共用 parent，避免依賴 parent 繼承 render_type 的行為）。
* `port/models/item/{ceres,io}_bricks.json` — 照抄原版，parent 為對應的方塊模型。
* `port/loot_tables/blocks/{ceres,io}_bricks.json` — 與 `ceres_dungeon_top.json` 同格式的 `dropSelf` 表
  （`survives_explosion`、rolls 1、`random_sequence: galaxyspace:blocks/<id>`）。
* `port/data/minecraft/tags/blocks/mineable/pickaxe.json` — 在 `ceres_dungeon_floor` 之後插入兩個 id
  （位置對應它們在 `GSDataGenerators` `blocks` 清單中的順序）。
* `port/data/minecraft/tags/blocks/needs_diamond_tool.json` — 新檔，只含這兩個 id
  （原本沒有這個 tag 檔，因為先前沒有 harvest level 3 的方塊）。
* `port/assets/galaxyspace/lang/en_us.json` / `zh_tw.json` — 依字母序插入
  `block.galaxyspace.ceres_bricks` / `block.galaxyspace.io_bricks`，文字照抄原版語系檔。
* `port/textures/blocks/solarsystem/ceres/ceres_bricks_layer.png.mcmeta`、
  `port/textures/blocks/solarsystem/io/io_bricks_layer.png.mcmeta` — 由原版 `.mcmeta` 逐字複製
  （`frametime` 2，0→19→1 來回 38 格）。

## 3. 未完成項目（必須補）

**四個 PNG 無法複製。** 本次只能使用讀檔／搜尋／編輯工具，寫檔工具不接受 `source`（二進位複製）參數，
而 PNG 內容無法以文字還原，因此下列檔案尚未建立，需要以檔案複製的方式補上（內容原封不動）：

| 來源 | 目標 |
| --- | --- |
| `original/textures/blocks/solarsystem/ceres/ceres_bricks.png` | `port/textures/blocks/solarsystem/ceres/ceres_bricks.png` |
| `original/textures/blocks/solarsystem/ceres/ceres_bricks_layer.png` | `port/textures/blocks/solarsystem/ceres/ceres_bricks_layer.png` |
| `original/textures/blocks/solarsystem/io/io_bricks.png` | `port/textures/blocks/solarsystem/io/io_bricks.png` |
| `original/textures/blocks/solarsystem/io/io_bricks_layer.png` | `port/textures/blocks/solarsystem/io/io_bricks_layer.png` |

兩個 `_layer.png.mcmeta` 已經放在上表的目標目錄中，PNG 補進去即完整。
（`_layer.png` 是直向排列的動畫圖集，`.mcmeta` 引用到第 19 格，必須整檔複製，不可裁切或改尺寸。）

## 4. 不確定之處

1. **爆炸抗性。** 原版只呼叫 `setHardness(1.0F)`；1.12 `setHardness` 會順便把 `blockResistance`
   提升到 `hardness * 5 = 5.0`，而 1.12 `getExplosionResistance()` 回傳 `blockResistance / 5 = 1.0`。
   1.13+ 的 `explosionResistance` 欄位語意不同（1.12 石頭 resistance 10 ↔ 1.20 `strength(1.5F, 6.0F)`，
   比例 0.6），嚴格換算會是 3.0。這裡採用專案既有慣例 `strength(1.0F)`——
   `GSBlocks.java:80,295-296` 的 `BlockDecoMetals`（原版同樣只有 `setHardness(1.0F)`）就是 `strength(1.0F)`。
   若專案要求嚴格換算，應改成 `strength(1.0F, 3.0F)`。
2. **遮蔽／光照細節。** `DungeonBlocks.java:80-90` 同時是 `func_149662_c`（isOpaqueCube）= true、
   `func_149686_d`（isFullCube）= false、`func_149730_j`（isFullBlock）= false。1.20 只保留
   `canOcclude`（對應 isOpaqueCube），所以沿用預設（未加 `noOcclusion()`）；
   isFullCube/isFullBlock 回傳 false 在 1.12 影響的是光照不透明度與 `isNormalCube`，
   1.20 沒有等價開關，未另外模擬。`isSideSolid` / `func_193383_a` 回傳 SOLID 在 1.20 是整方塊的預設行為。
3. **`render_type` 的生效方式。** 用的是 Forge 1.20.1 模型 JSON 的 `render_type`。
   若本專案習慣在客戶端 setup（`ItemBlockRenderTypes`）設定渲染層，請改到那裡設為 `cutout_mipped`；
   相關客戶端類別不在本題可修改的四個類別內，無法確認專案偏好。
4. **產生檔 vs 手寫檔。** `port/assets/.../lang/*.json`、`data/minecraft/tags/...`、`loot_tables/...`
   看起來是 datagen 產物並連同快照一起提交，所以我同時改了產生器與產物，兩邊保持一致。
   `mineable/pickaxe.json` 裡新增項目的位置是依 `GSDataGenerators` 清單順序推得；
   若實際由 `Phase4DataGenerators`（本題未提供原始碼）以不同順序輸出，重跑 datagen 時順序可能會變動
   （只影響 diff，不影響行為）。我也假設 `Phase4DataGenerators` 的彙總 tag/語系 provider
   與 `Phase3DataGenerators.java:347-367,248-262` 一樣會處理 `Tier.DIAMOND` 與 `BlockDefinition` 名稱。
5. **英文單數名稱。** 原版 `en_US.lang:342-343` 是單數 "Ceres Dungeon Brick" / "Io Dungeon Brick"
   （移植版既有的 `io_dungeon_bricks` 則是複數 "Io Dungeon Bricks"）。依「以原版為準」照抄單數。
