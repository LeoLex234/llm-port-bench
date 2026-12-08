# 作答

## 真正修正的問題

1. `galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java:83-85` 的行為目標優先序不是原版的優先序。原本把巡邏、注視玩家與隨機張望排在 5、6、7；1.12.2 則分別是 2、3、3。這會在目標選擇器與行為目標競爭時改變王停止、移動和注視的時機，因而使以有限 tick 觀察的結果隨執行排程而變。原版對應 `original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java:55-62`。已還原為 2、3、3。

2. `SkeletonBossEntity.java:126` 額外要求 `isNoAi()` 為 false，原版抓取條件沒有這一項。這讓停用 AI 但仍發生玩家碰撞的王與原版不同，且是否剛好由一般實體更新觸發碰撞會讓問題看起來偶發。原版對應 `EntitySkeletonBoss.java:114-120`。已移除此條件。

3. `SkeletonBossEntity.java:149-170` 先呼叫了 `super.tick()`，才設定抓取候選者、倒數與丟出狀態；原版在呼叫父類別的 living update 之前就做完這些事。因此父類別處理玩家碰撞時，移植版會讀到前一 tick（或空）的 `captureTarget`，錯過原本應抓住玩家的那一次碰撞。候選玩家查詢也由原版的 `getClosestPlayer(..., false)` 改成了篩除旁觀者的版本。這些差異只有在玩家剛進入碰撞範圍、目標切換或伺服器落後時才特別明顯。原版對應 `EntitySkeletonBoss.java:157-215`，尤其是 171 與最後的 `super.func_70636_d()`。現在會先在伺服器端依原版順序更新，再呼叫 `super.tick()`，並使用 `false` 查詢旗標。

## 判定不是程式 bug 的紀錄

- `basicsolarmeasureseachblockedcellandbuildstenparts: Nine clear cells` 只在「回歸 2」出現；同樣測試集合在回歸 1、3 都完整通過，而失敗回歸同時持續落後數千 tick。這是負載下的結構／方塊更新時序，不是放寬太陽能遮蔽判定的理由。
- `refinerypipeloaderrocketchain` 的空 block entity 發生在伺服器已落後 4,651 tick 後；這是 GameTest 結構未及時建立或卸載造成的測試環境狀態，沒有證據顯示管線載入邏輯違反原版。
- 骷髏王的 `skeletonBossTargetsPlayerBehindWall` 與直接呼叫 `tryCaptureTarget` 的測試仍可能受測試世界內其他玩家、路徑建立與手動連續呼叫 `boss.tick()` 影響。原版本來就以最近玩家做抓取候選、在候選已相同時清空它，且目標 AI 使用 `onlyNearby=true`；因此這些測試不能把某一個固定 tick 的候選／目標狀態當作額外規格。沒有為了這些現象放寬視線、路徑、目標或計時判定。

## 未確定之處

- 依題意沒有編譯、執行 Gradle 或 GameTest；需要由評分環境驗證 Forge 1.20.1 的實際排程。
- 原版 `getClosestPlayer(..., false)` 的旁觀者納入規則已按呼叫旗標保留；現代 API 對旁觀者與 FakePlayer 的內部分類仍可能讓專用 GameTest 的觀察值不同，但不應以測試便利性改變原版呼叫。
