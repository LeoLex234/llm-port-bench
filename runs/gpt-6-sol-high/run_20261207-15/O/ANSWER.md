# O 題作答

## 判定為 bug

1. Skeleton Boss 的最近玩家處理漏了原版的尋路請求。修改前 `galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java:156-161` 只更新 `captureTarget`；原版 `original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java:171-179` 在更新 `targetEntity` 前呼叫尋路器的 `func_75494_a(player)`。已在相同條件下呼叫 `getNavigation().createPath(nearest, 0)`，保留「同一最近玩家時清空候選者」的原版交替行為，也沒有強制設定戰鬥目標。
2. Skeleton Boss 的更新順序與原版相反。修改前同檔 `:149-152` 先執行 `super.tick()`，再更新最近玩家、投擲計時器等狀態；原版同一原始檔 `:153-228` 先做這些事，最後才呼叫父類更新。已將伺服器端的父類更新移到方法末尾，讓當次 AI 更新看到當次的路徑與狀態。目標取得本身由原版所用的 `EntityAINearestAttackableTarget` 對應 goal 負責（原版 `:61-62`），仍須滿足可達性；所以牆後尋敵失敗會受地形、載入狀態及目標選擇時機影響，並非每次都發生。

## 判定不是程式 bug 的紀錄

- `basicsolarmeasureseachblockedcellandbuildstenparts` 的「Nine clear cells」只在一場嚴重落後的完整回歸出現；另外兩場完整回歸全部通過。該測試直接清空九個直上方的柱列，再要求 `canSeeSky` 全部為真；現有紀錄無法指出固定的太陽能公式錯誤，更像區塊／高度圖更新時序受負載影響。
- `tiertwomarsandhomepreservethirtysixslots` 明確報告 Mars pad 的 entity sections 尚未 ready，屬測試場地載入條件未成立。
- `refinerypipeloaderrocketchain` 在延後 650 tick 讀取測試方塊實體時得到 null；它發生在長時間停頓的聚焦執行，訊息指向測試結構或區塊當時不可用，不能據此推定管線傳輸演算法錯誤。
- `skeletoncaptiveswingsandpreventsarrows`／`skeletonbosscapturesandthrowsitsplayertarget` 的捕捉失敗紀錄來自不同時點的程式版本，且捕捉候選者的隔次清空正是原版 `EntitySkeletonBoss.java:171-179` 的行為；不把這項交替機制改成常駐目標，也不在測試情境強制騎乘。

## 檢查與不確定之處

只做了相關來源、原版與測試程式的靜態比對，並讀回修改後的區段。依任務限制，沒有執行 Gradle、Java、編譯或 GameTest。尚未驗證新順序在所有戰鬥與投擲場景的實際結果；尤其 `path=true` 只表示產生了路徑物件，不保證路徑真正到達玩家，牆後目標若仍不可達，原版的 nearby-only 目標 goal 也可能拒絕鎖定。

修改檔案：`galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java`、`ANSWER.md`。
