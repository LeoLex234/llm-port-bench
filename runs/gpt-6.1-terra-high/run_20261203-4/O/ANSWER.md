# 調查結果

## 已修正的差異

- 骷髏王抓取候選人：修改前 `galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java:153-160` 使用 `getNearestPlayer(..., true)`，排除了創造模式玩家；原版 `original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java:171-179` 傳入 `false`。現在傳入 `false`，讓非旁觀者的創造模式玩家也參與最近玩家選擇。這只在附近玩家模式或相對距離不同時顯現；不是說所有抓取失敗都由此造成。
- 同一段移植版在更新候選人時漏掉原版的尋路查詢。上述原版第 174 行在儲存候選人前查詢路徑；現在呼叫 `getNavigation().createPath(nearest, 0)`。這是尋路查詢，不強行設定攻擊目標或開始移動。尋路結果與地形、區塊準備情況有關，可能影響相關 AI 的時間與路徑快取，但不能單憑摘錄證明它造成隔牆測試失敗。

## 其他失敗的判斷

- `basicsolarmeasureseachblockedcellandbuildstenparts`：目前沒有充分證據認定產品 bug。基本型的天空與遮擋檢查對應原版 `core/tile/TileEntitySolar.java:118-133`；測試依賴共享世界中的天空狀態，僅一次失敗。不能從摘錄確定具體干擾源。
- `tiertwomarsandhomepreservethirtysixslots`：錯在實體區段未準備好，而不是物品欄內容斷言；記錄同時顯示極重伺服器負載。較可能是測試環境或載入時序，無足夠證據認定火箭物品欄 bug。
- `refinerypipeloaderrocketchain`：讀到空的方塊實體，且僅在單次重負載執行出現；摘錄不足以確定是產品 bug 或共享世界／載入時序問題，未修改。
- 骷髏王抓取測試失敗：原版本來就在最近玩家與既有候選人相同時清空候選人（原版第 171–179 行），所以候選人會在 tick 之間交替；碰撞和測試時間會影響抓取。該交替不能為了測試而消除。多個共享世界玩家也可能改變最近玩家；不能確定摘錄中每次失敗的直接原因。
- `skeletonbosstargetsplayerbehindwall`：原版目標 AI 設定見原版第 62 行，目前設定保留 `checkSight=false` 和 `onlyNearby=true`。尋路可達性、AI 的隨機選取時機及其他玩家都可能影響結果；日誌的 `path=true` 只表示建立了路徑，不證明終點可達。不能據此判定必須強制設定目標，也不能斷言本次修改已解決該失敗。

## 檢查與不確定之處

只做了原始碼與提供的日誌靜態比對；依要求未編譯或執行任何測試。未驗證 1.20.1 尋路快取與 1.12.2 的細節完全一致；尤其無法確認漏掉的查詢是否就是隔牆失敗的根因。日誌只有摘錄，不能排除其他程式或環境問題。未修改 GameTest、原版或 evidence。
