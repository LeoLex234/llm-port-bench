# ANSWER

## 修改內容

- 在 `port/GSBlocks.java` 註冊 `ceres_bricks` 與 `io_bricks`，兩者採用石頭材質色、石頭音效、硬度 1，並要求正確工具才能掉落。
- 在 `port/GSItems.java` 為兩方塊註冊對應 BlockItem；在 `port/GSCreativeTabs.java` 將其加入 GalaxySpace 方塊分頁。
- 在 `port/GSDataGenerators.java` 加入自掉落方塊定義、各自原版底層貼圖、鑽石工具等級（對應原版鎬子採掘等級 3）及中英文名稱。生成器產生方塊模型、物品模型、採掘標籤和自掉落表。
- 新增兩個 blockstate、兩個方塊模型及兩個物品模型，方塊模型沿用 `port/models/block/dungeon_bricks.json` 的側面與 overlay 幾何。
- 從原版複製 Ceres、Io 的磚貼圖與 overlay 動畫 metadata；在 `en_us.json` 和 `zh_tw.json` 加入名稱。

## 原版依據

- `original/DungeonBlocks.java`：第 35–37 行使用石材、石頭音效並設定鎬子採掘等級 3；第 51–64 行依方塊狀態掉落本方塊並保留 metadata；第 92 行指定 CUTOUT_MIPPED；第 109–110、114–115、118–119、122–123、126–127 行列出 enum 名稱及 metadata 0/1。
- `original/GSBlocks.java`：第 131 行將共用地牢方塊硬度設為 1；第 185 行註冊專用地牢磚物品。
- `original/models/block/ceres_bricks.json` 與 `io_bricks.json` 使用共同 `dungeon_bricks` 模型及各自底層／overlay 貼圖；`original/models/item/ceres_bricks.json` 與 `io_bricks.json` 以對應方塊模型為父模型。
- `original/en_US.lang` 第 342–343 行及 `original/zh_TW.lang` 第 312–313 行提供名稱。

## 檢查

- 未執行指令建置、編譯或測試，依任務要求只做檔案靜態檢視。
- PowerShell `ConvertFrom-Json` 成功解析兩份語系及四份模型 JSON。兩個 blockstate JSON 的檢查命令在 PowerShell 參數解析階段失敗，未能以該方式確認；檔案內容已人工檢視，結構為單一空狀態 variant。
- 確認兩組底層貼圖、overlay 貼圖及 `.png.mcmeta` 已複製到 `port/textures/blocks/solarsystem/`。

## 不確定之處

- 舊版共用方塊的 CUTOUT_MIPPED 渲染層屬客戶端行為；本題允許的四個 GS 註冊／生成類別中沒有現成的逐方塊渲染層設定，因此未加入新的客戶端程式碼。模型保留原版 overlay 紋理與幾何，但最終渲染層仍需在完整遊戲端驗證。
- 原版 metadata 0/1 在移植版以兩個獨立方塊 ID 表達，掉落表各自自掉落；metadata 不再作為單方塊狀態保留。
