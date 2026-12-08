# GalaxySpace 地牢磚補齊

## 原版依據

- `original/DungeonBlocks.java:35-37` 建立石質地牢磚並設定石頭音效與鎬採掘等級 3；`DungeonBlocks.java:114-115` 將 metadata 0、1 分別命名為 `ceres_bricks`、`io_bricks`。
- `original/DungeonBlocks.java:51-63` 讓方塊掉落自身及原本的變體；`DungeonBlocks.java:92` 使用 `CUTOUT_MIPPED` 渲染層。
- `original/GSBlocks.java:131,185` 註冊 `DUNGEON_BLOCKS` 與其方塊物品；`original/en_US.lang:342-343` 及 `original/zh_TW.lang:312-313` 提供名稱。
- 原版模型與貼圖來自 `original/models/{block,item}/{ceres_bricks,io_bricks}.json` 和對應 `original/textures/blocks/solarsystem/` 路徑。

## 修改內容

- 在 `GSBlocks` 以兩個 1.20.1 方塊註冊 `ceres_bricks`、`io_bricks`，保留硬度 1、石頭音效與正確工具掉落需求。
- 在 `GSItems`、`GSCreativeTabs` 登錄對應 `BlockItem` 並加入方塊創造模式分頁。
- 在 `GSDataGenerators` 以自掉落、鎬、鑽石級需求建立資料；模型欄位刻意為 `null`，讓手寫的雙層模型不被 cube-all 生成器覆寫。
- 新增 blockstate、雙層 cutout-mipped 方塊模型、物品模型、自掉落 loot table、鎬採掘與鑽石工具標籤；已從原版複製兩種底圖、覆層圖與覆層動畫 metadata。
- 補齊英文與繁體中文的 `block.galaxyspace.ceres_bricks`、`block.galaxyspace.io_bricks` 名稱。

## 檢查與未確認事項

- 已核對新資源路徑與原版模型／貼圖檔案，以及原版行為和語系摘錄。
- 依任務限制，未執行 Gradle、編譯、runData 或遊戲／GameTest。
- 因未執行資料生成與遊戲載入，尚未在執行期確認 Forge 對 `cutout_mipped` 模型渲染層的載入結果；設定是為對應原版 `CUTOUT_MIPPED` 行為。
