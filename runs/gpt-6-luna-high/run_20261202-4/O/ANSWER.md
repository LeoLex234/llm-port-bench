# GameTest 回歸修正

## 判定為真正 bug

### Skeleton Boss 隔牆追擊不穩定

- **移植版根因（修改前）**：`galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java:156-158` 在挑出新的最近玩家時只更新 `captureTarget`，沒有像原版一樣向導航器下達追擊命令。
- **原版對應**：`original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java:171-175` 在同一個新目標分支內呼叫導航器前往玩家，之後才更新 `targetEntity`。
- **為什麼會間歇失敗**：移植版把追擊完全交給目標 AI 的排程與目標判定。當 AI 沒有在該次判定中建立攻擊目標／路徑時，更新抓取候選玩家本身不會使 Boss 朝玩家移動；隔牆及不同 tick 時序下便可能出現沒有路徑或沒有鎖定目標的結果。回歸紀錄中該失敗在多次聚焦執行重現，包含沒有明顯伺服器超載的執行。
- **修正**：在選中新玩家時同步呼叫 `getNavigation().moveTo(nearest, WANDER_SPEED)`，恢復原版直接命令導航追擊的行為；保留原有候選玩家與計時邏輯。

## 未判定為程式 bug 的失敗

- GameTest 紀錄中的 `Can't keep up!` 是伺服器落後警告，本身不是測試失敗。多次完整回歸在出現大量落後警告後仍通過。
- `basicsolarmeasureseachblockedcellandbuildstenparts` 只在一筆執行中失敗；該次執行有數千 tick 落後，後續完整回歸通過。現有紀錄不足以將它歸因於穩定的程式錯誤，因此沒有放寬太陽能判斷或修改相關程式。
- `tiertwomarsandhomepreservethirtysixslots` 只在一筆高度落後的執行中失敗，後續完整回歸通過。沒有足夠重現證據支持改動平台生成邏輯。
- `refinerypipeloaderrocketchain` 的單筆錯誤是在 GameTest 取用方收到 `null` block entity 時發生；紀錄沒有顯示該情況重現，也沒有足夠上下文確認是程式行為而非測試時序／載入狀態，因此保留為未確認，不據此改動流體管線。
- Skeleton Boss 捕捉失敗只出現在部分執行。移植版的候選玩家與抓取條件對應原版 `EntitySkeletonBoss.java:114-120`、`:171-179` 的邏輯；目前證據不足以證明它是另一個與追擊路徑不同的穩定偏差，所以未更動抓取條件或測試時序。

## 檢查與未確定之處

- 檢視了 `TASK.md`、`evidence/gametest-runs.txt`、Skeleton Boss 移植版及原版相關程式碼，並檢查修改位置。
- 未執行 Gradle、Java、編譯或測試；需由評分腳本驗證。
- 其他僅出現一次的失敗仍需後續重現才能定論，尤其是流體管線 null block entity 與 Skeleton Boss 捕捉時序。
