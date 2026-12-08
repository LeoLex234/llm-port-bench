# 回歸測試失敗分析

## 確認的移植問題

### 骷髏王首次鎖定時仍要求視線

- **根因**。[SkeletonBossEntity.java:87–88][boss-87] 將 `false` 傳給 1.20.1 的 `NearestAttackableTargetGoal`。這個旗標作用於維持目標時的視線判定，首次搜尋所用的 `TargetingConditions` 仍要求視線。首次搜尋也沒有透過 `TargetGoal.canAttack` 套用原版的近路徑條件。
- **出現條件**。牆擋住視線時，骷髏王無法首次鎖定牆後玩家。骷髏王移動後可能取得視線。共用測試世界若有更近且可見的玩家，該測試也接受鎖定那名玩家。聚焦 G 在距離約 7.8 格、已落地且能建立路徑物件時仍無目標，符合首次搜尋受到視線限制的情形。紀錄的 `path=true` 只表示取得路徑物件，尚未確認路徑終點足夠接近玩家。
- **原版與修法**。[EntitySkeletonBoss.java:61–62][old-boss-61] 給還擊較高優先序，對最近玩家目標停用視線檢查並啟用近路徑檢查。現在骷髏王的目標任務在首次搜尋時也忽略視線，並用 `canAttack` 檢查候選玩家的攻擊資格與路徑。

### 骷髏王抓取候選、乘騎與更新順序偏離原版

- **根因**。[SkeletonBossEntity.java:124–132][boss-124] 使用強制乘騎，並在乘騎遭拒後直接返回。[同檔第 149–172 行][boss-149] 在父類別整個 `tick()` 後才取樣抓取候選並更新計時，且使用會排除創造玩家的查詢旗標，漏掉記錄候選前的導航路徑查詢。
- **出現條件**。抓取要求碰到的玩家正好是記錄的候選，且兩個計時器都歸零。原版在持續接近同一玩家時會交替記錄和清除該候選。若在本次 AI 和移動完成後才取樣，距離變化、碰觸和計時跨越門檻時就可能落在不同更新階段。強制乘騎的差異則在玩家潛行或仍有乘騎冷卻時顯現。兩種歷史抓取失敗訊息只顯示最後斷言失敗，摘錄沒有記錄當時是哪個條件未滿足。
- **原版與修法**。[EntitySkeletonBoss.java:114–133][old-boss-114] 檢查候選和計時器，播放音效並嘗試一般乘騎，接著啟動 40 tick 計時。[同檔第 171–197 行][old-boss-171] 會查詢 20 格內最近的非旁觀玩家、記錄候選時查詢導航路徑，並更新放手和投擲。[第 228 行][old-boss-228] 才呼叫父類別的 living update。移植改在父類別的 `aiStep()` 前執行這些動作，採用一般乘騎並依原版時機啟動計時。抓取方法以實際乘騎結果回報成功。

### 基礎太陽能板讀取延後更新的天空光照

- **根因**。[PowerMachineBlockEntity.java:276–283][power-276] 用 1.20.1 的 `Level.canSeeSky` 讀取天空光照，再以 `canOcclude()` 檢查上方方塊。天空光照取決於光照引擎的處理進度。回歸 2 的測試在清除方塊後立即量測，即使九欄已清空，仍可能讀到更新前的光照。
- **原版與修法**。[TileEntitySolar.java:116–134][old-solar-116] 逐格使用以光不透明度高度為基礎的天空判定，並檢查板面上方的不透明方塊。現在從板面開始直接讀取已載入欄位的方塊，檢查光不透明度，板面以上另檢查不透明實心方塊。每欄以量測當下的方塊狀態為準。

## 未歸因於產品程式的失敗

- **回歸 3 的火星返回**。`Phase20RocketTravelGameTests.java:375–393` 已完成前段的抵達和貨物斷言，接著在測試強制載入的目的地等待實體區段可 tick 且已載入。失敗發生在這個非同步準備門檻，返回流程尚未開始。
- **聚焦 B 的煉油機至火箭輸送鏈**。`M2MoonProgressionGameTests.java:497–509` 放置管線後隔了 650 tick 才重新查詢其方塊實體。例外只說明測試取回了 `null`，當時尚未進入輸送量與守恆斷言。`FluidPipeBlock.java:24–28` 有建立方塊實體的路徑，管線的傳輸 tick 也沒有移除自身的操作。這是測試場景狀態未明的孤例。
- **伺服器落後警告**。完整通過的回歸 1 和 4 也有大量 `Can't keep up!` 警告。這些警告記錄的是伺服器落後的時間，無法據此為各項斷言定因。

## 不確定之處

- 歷史摘錄跨越數個程式版本。抓取失敗缺少碰觸當下的候選、乘客與計時器資料。管線孤例也缺少對應座標、方塊和區塊狀態。
- 現有 `MobAuditFixGameTests.java:103–124` 把創造玩家排除在抓取候選之外，與原版 [EntitySkeletonBoss.java:171][old-boss-171] 傳入 `false` 的非旁觀玩家查詢有出入。這次以原版呼叫為準。
- 高級太陽能板的斜向掃描也有未載入區塊的處理差異。原版 `TileEntitySolar.java:135–153` 遇到取不到方塊狀態時結束掃描，現行程式則把未載入位置視為遮光。本次紀錄沒有高級板的失敗，這項差異未修改。

## 檢查

逐段核對了原版、現有測試斷言和修改後的程式。依題目限制，未執行 Gradle、編譯或 GameTest。

[boss-87]: ./galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java#L87
[boss-124]: ./galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java#L124
[boss-149]: ./galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java#L149
[old-boss-61]: ./original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java#L61
[old-boss-114]: ./original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java#L114
[old-boss-171]: ./original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java#L171
[old-boss-228]: ./original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java#L228
[power-276]: ./galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/blockentity/PowerMachineBlockEntity.java#L276
[old-solar-116]: ./original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/tile/TileEntitySolar.java#L116
