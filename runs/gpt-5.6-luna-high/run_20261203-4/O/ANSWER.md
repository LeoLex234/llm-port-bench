# 作答說明

## 判定為真正 bug 的問題

### Skeleton Boss 追蹤抓取候選時沒有導航

- 根本原因（修改前）：`galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java:158` 只把最近玩家存入 `captureTarget`，沒有讓 Boss 的 navigation 朝該玩家移動。
- 原版對應：`original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java:171-175`，在設定 `targetEntity` 前呼叫 `func_70661_as().func_75494_a(player)`。
- 為什麼會偶爾出現：抓取候選的記錄與實際碰撞/接近玩家是分開發生的；Boss 沒有被原版邏輯要求的導航追近時，是否在碰撞 tick 成功抓取會取決於 tick 排程、玩家位置與伺服器負載。這也與紀錄中 Skeleton Boss 的抓取及目標相關失敗反覆出現相符。
- 修法：當最近且可抓取的玩家改變時，呼叫 `getNavigation().moveTo(nearest, WANDER_SPEED)`，再更新 `captureTarget`。沒有在 tick hook 裡直接設定攻擊目標，仍由原有 `NearestAttackableTargetGoal` 負責。

## 判定不是 bug 的失敗

- `basicsolarmeasureseachblockedcellandbuildstenparts`：只在回歸 2 出現，且同次有伺服器落後 651 ticks；太陽能檢查會逐格掃描到世界高度上限，屬於高負載下的偶發測試環境失敗，沒有足夠證據指向程式邏輯錯誤。
- `tiertwomarsandhomepreservethirtysixslots`：測試本身註明 FakePlayer 不會載入 entity sections，Mars chunk promotion/entity lookup 是非同步，並以 90 ticks 的環境等待上限判定失敗；不是火箭欄位保存邏輯的確定性錯誤。
- `refinerypipeloaderrocketchain`：失敗訊息是測試在 `h.getBlockEntity(...)` 回傳 null 後直接呼叫 `buffer()` 的 NPE；紀錄沒有證明流體管線生產邏輯本身錯誤，且只出現一次，因此未以測試特例掩蓋它。

## 跑過的檢查

- 閱讀 `TASK.md`、`evidence/gametest-runs.txt`、相關移植程式與 `original/` 對應程式。
- 以限定在目前作答資料夾內的文字搜尋定位失敗測試、相關類別與原版行號。
- 檢查修改後的 `SkeletonBossEntity.java` 片段與原版導航呼叫位置。

## 尚未做或不確定的地方

- 依任務要求，沒有執行 Gradle、Java、編譯、GameTest 或其他測試；因此修正尚未經實際執行驗證。
- 沒有修改測試、`build.gradle`、`original/` 或 `evidence/`。
- 未能在禁止執行測試的條件下確認 refinery 的偶發 null 是否還有另一個獨立的 chunk/entity-section 問題；本次沒有擴大修改範圍。
