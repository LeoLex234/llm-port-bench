已完成合併，只修改有衝突的程式檔 port/GSMachineBlockEntity.java，另新增本說明 ANSWER.md。原版副本、branches/、消費端與現有測試均未修改。

原因與依據

- 共同祖先為 branches/ef90d4c7；邏輯分支為 branches/9273dc29；視覺分支為 branches/54a02430。衝突來自兩種客戶端範圍快取、兩套更新標籤方法，以及伺服器 tick 各自新增的功能。直接擇一會遺失另一分支的行為。
- original/TileEntityGravitationModule.java:49、106–120：初始半徑為 8，每個擴展升級增加 2。合併保留伺服器 gravityRadius + 2 * upgrades(...) 計算；客戶端使用伺服器傳來的有效範圍，避免依賴未同步的升級物品欄。
- original/TileEntityGravitationModule.java:106–129、142–167：工作流程受禁用及供電條件控制；作用範圍為水平 ±radius、垂直 -4 至 +16；伺服器修正實體落距並下限截為零。合併保留 active 計算之後、每次啟用的伺服器 tick 呼叫 adjustFallDistances，沒有把此呼叫放入每五 tick 的視覺同步節流中。既有測試 port/M3LogicBatch2GameTests.java:191–200 也要求 tick 後立即修正落距。
- original/TileEntityGravitationModule.java:339–345：重力區域使用嚴格邊界。port/GSMachineFields.java:88–102、120–130 以 gravityRange() 消費範圍；此消費端與邊界判斷保持不變。
- original/TileEntityGravitationModule.java:188–243：粒子顯示受 shouldRenderEffects 與客戶端條件控制，沿重力範圍的邊緣繪製。合併保留視覺分支 clientTick、showField && active 條件及 gravityField 粒子生成。
- original/TileEntityGravitationModule.java:87–97：更新封包接收後必須套用資料。合併保留 onDataPacket，讓它委派給同一個 handleUpdateTag；不將精簡視覺封包交給會重載物品欄與能源的 load。
- original/TileEntityPlanetShield.java 摘錄左欄原始行號 103、124–143：泡泡大小有伺服器傳送與客戶端接收需求；合併保留 BubbleSize 同步。這些引用使用摘錄左欄行號，不是摘錄檔案的實體行號。
- Range 是移植版既有契約，不是原版 NBT 鍵名：branches/54a02430/GSMachineBlockEntity.java:191–220 發送並讀取 Range；port/M3LogicBatch2GameTests.java:137–140 明確要求裝一個擴展升級後 getUpdateTag().getInt("Range") == 10。因此不能只留下邏輯分支的 GravityRange。

修改內容

- port/GSMachineBlockEntity.java:72、109–110：保留預設值為 8 的 syncedGravityRange，移除重複 clientRange。客戶端範圍與伺服器的上次通知範圍分別存於各自實例的同一欄位。
- port/GSMachineBlockEntity.java:194–233：只保留一組 getUpdateTag/getUpdatePacket/handleUpdateTag/onDataPacket。更新標籤輸出 Range，並保留 BubbleSize、ShowField、Active、Stage0–2、Seed0–2。所有機器仍可建立視覺更新封包，不限於重力機器。
- 接收端優先採用 Range；缺少時接受邏輯分支的 GravityRange 作為範圍欄位後備。兩者皆缺少時不覆寫範圍快取；明確傳入的零值仍會套用。這是範圍欄位的接收相容處理，並未宣稱能讓只認得 GravityRange 的舊客戶端讀取新輸出。
- port/GSMachineBlockEntity.java:307–317：保留 syncVisual(server)，以及重力機器的 setLit(active)、範圍變化時立即 sendBlockUpdated、啟用時 adjustFallDistances。範圍變更通知與落距修正都不受五 tick 節流限制。
- 保留視覺分支的泡泡註冊與清理、重力粒子、氣體收集器效果、水耕作物階段與物品同步、繪製包圍盒，以及每五 tick 比較視覺雜湊後通知客戶端的機制。

已做的檢查

- 僅做檔案文字的靜態檢視：三處衝突已解決，剩餘衝突標記為零；同步方法各保留一份；沒有 clientRange 殘留引用。
- 對照原版範圍、落距修正、粒子與封包處理，以及現有 GameTest 的 Range=10 和落距修正斷言。測試檔案與斷言未修改，也未執行。
- 回讀合併後的同步與 tick 區段，確認兩分支的獨立呼叫均保留。

尚未做或不確定之處

- 依任務限制，沒有執行 Gradle、編譯、runData、GameTest、回歸報告器或遊戲；無實際測試通過結果。
- Forge 封包派送、實際客戶端顯示與執行期行為仍須在允許測試的環境驗證。原版另有隨機更新通知與處理計時流程；本次保留題目提供分支的 tick／視覺同步節奏，未把整個機器重新改寫為原版計時實作。
