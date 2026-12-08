# GameTest 回歸判讀

## 已修正：骷髏 Boss 無法隔牆選定玩家

修改前，`galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java:88` 將 `false, true` 傳給最近玩家目標的建構子。這保留了目標 goal 的 `mustSee=false` 與 `mustReach=true` 設定，但 1.20.1 搜尋候選玩家時另用 `targetConditions`，其預設仍會檢查視線。因此，即使玩家在範圍內而且有路可走，也可能在首次選敵時就被牆遮掉。原版 `original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java:62` 對玩家使用 `checkSight=false, onlyNearby=true`。

在視線一直被擋住的聚焦場景，A 到 G 每次都失敗。D、E、G 甚至記錄了有路徑，G 還記錄了沒有鎖定目標。整套測試看起來偶發，是因為觸發條件取決於選敵當下的視線和可選玩家：Boss 移動後可能看見玩家，共用世界裡也可能有更近、看得見的玩家，而測試接受後者。歷次程式與測試配置略有變動，無法從摘錄確定每次通過的原因。

修改只在骷髏 Boss 的玩家目標 goal 初始化時呼叫 `targetConditions.ignoreLineOfSight()`。最近玩家的選擇、原有 goal 優先順序、索敵間隔、可達性設定和射箭邏輯均沿用既有實作。抓取候選人仍獨立於攻擊目標。

## 其他失敗的判定

| 失敗 | 判讀依據 |
| --- | --- |
| 基礎太陽能板「Nine clear cells」 | 回歸 2 單次發生。測試清理到相對高度 27，隨即量測；實作在面板高度查天空可見性，還會往上檢查到建築高度上限。這兩項檢查對應原版 `core/tile/TileEntitySolar.java:119–132`。摘錄沒有九欄的遮擋或光照資料，無從認定計數公式有錯。 |
| 火星往返保留 36 格 | 回歸 3 在等待火星停機坪的實體區段就緒時已逾時，尚未執行物品欄比對。當時有伺服器落後警告，失敗與測試環境未及時就緒相符。 |
| 精煉廠、管線、裝載機與火箭 | 聚焦 B 的延遲回呼在 650 tick 後讀到空的管線方塊實體，於加總緩衝量前拋出例外。這次紀錄顯示測試所需的管線已無法取得，沒有顯示流量不守恆。管線消失的原因未知。 |
| 抓住並拋出玩家、抓住時擺動並禁止射箭 | A、B 的斷言都停在抓取，未測到後續動作。原版 `core/entities/EntitySkeletonBoss.java:114–120、171–179` 要求計時器歸零、AI 啟用、無乘客，而且玩家必須是當下的抓取候選人。同一玩家持續最近時，候選人會交替設為該玩家與空值。現行測試會註冊玩家、等待恢復時間並對齊候選人；較早紀錄與候選人或測試狀態不符相容。沒有依據把攻擊目標直接當作抓取對象。 |

表中的原版短路徑均相對於 `original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/`。

## 檔案、檢查與不確定之處

修改了上述 `SkeletonBossEntity.java`，新增本檔 `ANSWER.md`。以靜態閱讀比對執行摘錄、相關 GameTest、移植版實作與原版選敵及抓取條件。依任務限制，未執行 Gradle、編譯或 GameTest；實際隔牆選敵結果仍待評分腳本驗證。過載警告也出現在全部通過的回歸中，單靠警告不足以證明其他個案的確切成因。
