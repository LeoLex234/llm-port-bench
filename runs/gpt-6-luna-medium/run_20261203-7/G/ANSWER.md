# GalaxySpace 地牢磚補齊

## 原因與依據

原版將兩種磚作為 `DungeonBlocks.EnumDungeonBlocks` 變體註冊：`original/DungeonBlocks.java` 第 113–115 行定義 `ceres_bricks`、`io_bricks`。原版方塊使用石頭音效並要求鎬子等級 3（鑽石等級），見第 33–38 行；掉落自身且保留各變體，見第 51–65 行。原版 GS 註冊以硬度 1 覆寫方塊，見 `original/GSBlocks.java` 第 5 行。原版以 CUTOUT_MIPPED 渲染，見 `original/DungeonBlocks.java` 第 92–94 行。

原版方塊模型和物品模型分別見 `original/models/block/ceres_bricks.json`、`original/models/block/io_bricks.json`、`original/models/item/ceres_bricks.json`、`original/models/item/io_bricks.json`。原版中英文名稱見 `original/en_US.lang` 第 342–343 行及 `original/zh_TW.lang` 第 312–313 行。

## 修改內容

- 在 `port/GSBlocks.java` 註冊兩個硬度 1、石頭音效、需正確工具才能掉落的磚方塊。
- 在 `port/GSItems.java` 為兩個方塊註冊方塊物品，並加入 `port/GSCreativeTabs.java` 的方塊分頁。
- 在 `port/GSDataGenerators.java` 加入兩者的方塊定義；指定鎬子與鑽石工具等級，讓生成資料包含採掘標籤、方塊自掉戰利品表及原版中英文名稱。
- 複製原版 Ceres 與 Io 磚及透明圖層 PNG 和動畫 metadata，新增方塊狀態、沿用 `dungeon_bricks` 雙層模型、指定 cutout_mipped 渲染，並新增對應物品模型。

## 檢查與未確認事項

未執行 Gradle、編譯或測試，依題目限制僅以文字檢視檔案及原版摘錄。未能確認 Forge 1.20.1 對模型 `render_type` 欄位的實際載入行為；也未在遊戲中比對方塊的光照遮蔽與透明圖層視覺效果。

執行過程中另在 `port/blockstates/`、`port/models/`、`port/textures/` 留下重複的根層資源樣本；正式命名空間資源位於 `port/assets/galaxyspace/`。嘗試清理根層以外的 `port/assets/` 時，安全審查拒絕了遞迴刪除，所以未再做清理。這些根層重複檔案不屬於正式資源路徑。
