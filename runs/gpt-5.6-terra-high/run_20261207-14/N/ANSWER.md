# 修正說明

1. 原因：修改前 `src/mobai/TargetingConditions.java:45` 的 `withRange` 以
   `forCombat()` 建立全新的條件，因而遺失呼叫端已設定的
   `ignoreLineOfSight()`。`TargetingQuery`（第 19 行）每次查找都會呼叫
   `withRange`，所以 `SkeletonBoss` 雖在第 13 行指定 `mustSee=false`，實際
   查詢時仍被迫要看得見玩家。它偶爾會鎖定，是因為隨機漫步後剛好取得視線，
   並非正確地忽略牆壁。

2. 修正：將 `withRange` 改成由 `copy()` 複製既有條件後才覆寫距離。如此能保留
   視線與玩家模式等篩選設定；骷髏王會忽略視線、仍由其 target goal 要求可步行
   到達，而其他原本需要視線的生物維持原行為。

3. 不確定之處：依題目限制未編譯或執行測試。另 `TargetingQuery.java:34` 在沒有
   候選者通過額外接受條件時會回傳第一個基本條件合格的候選者；這可能值得另行
   檢視其對「必須可到達」的邊界情況，但與本次隔牆偶爾鎖定的直接原因無關，
   因此沒有擴大修改範圍。
