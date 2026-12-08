# 回歸失敗調查

以下移植版行號以修改前為準。原版路徑皆相對於本目錄。

## 確認的問題與修正

### 骷髏王在牆後找不到攻擊目標

- 移植版 `galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java:86–88` 把視線旗標設成 `false`，但這個旗標控制目標能否繼續保留。1.20.1 的 `NearestAttackableTargetGoal` 搜尋新目標時另用一組預設會檢查視線的 `TargetingConditions`。因此即使能算出路徑，只要視線一直被牆擋住，搜尋仍會失敗。王繞到看得見的位置，或同一世界有其他可見且符合條件的玩家時，測試可能通過。
- 原版 `original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java:56–62` 的玩家攻擊目標 goal 在搜尋時就關閉視線要求。修正讓骷髏王的玩家目標搜尋條件也忽略視線，保留 goal 的其他參數、受傷反擊以及射箭 goal 的視線判斷。

### 骷髏王的抓取候選與原版不同

- 移植版 `galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java:149–166` 在父類 tick 之後更新抓取候選與計時，還用 `true` 排除創造模式玩家，且漏了原版的候選路徑查詢。最近玩家是一般生存玩家、位置穩定且接觸時剛好有候選時，兩版仍可能作出相同判定。玩家模式、順序與相對位置會影響結果。原版自己的候選也會在同一玩家連續最近時交替設定與清除，抓取判斷原本就有 tick 相位差。
- 原版 `original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java:114–130、171–197、228` 用非旁觀玩家搜尋挑出候選，對新候選查詢路徑，再於父類生物更新之前更新抓取與投擲狀態。修正將伺服器端更新移至 `super.aiStep()` 前，恢復非旁觀搜尋和路徑查詢，保留候選交替清除、抓取門檻與投擲延遲。攻擊目標仍由目標 goal 選取。

### 初級太陽能板讀到過期的天空光照

- 移植版 `galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/blockentity/PowerMachineBlockEntity.java:276–283` 用 `level.canSeeSky` 先篩掉格子。1.20.1 的這個查詢讀取天空光照，剛移除上方方塊時仍可能拿到舊結果。先前有遮蔽物且光照更新尚未完成時，已清空的格子就可能漏算。測試在清除九格上方的方塊後立即量測，容易碰到這個時序。
- 原版 `original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/tile/TileEntitySolar.java:116–134` 用天空遮蔽高度與上方不透明方塊判斷每一格。修正直接依當下的方塊狀態檢查九格上方的擋光方塊，並保留原有的不透明方塊檢查。掃描上限沿用目前維度的建築高度。

## 歸為測試環境的失敗

- `tierTwoMarsAndHomePreserveThirtySixSlots` 在 `Phase20RocketTravelGameTests.java:375–393` 由測試強制載入火星停機坪後，等到測試 tick 上限仍未取得可 tick 且實體已載入的區塊。斷言發生在測試開始回程裝載之前，記錄沒有指出火箭貨艙的行為錯誤。
- `refineryPipeLoaderRocketChain` 在 `M2MoonProgressionGameTests.java:497–508` 放置管道後延遲 650 ticks 查詢方塊實體，當時其中一個查詢結果為 null。它在燃料轉移和守恆斷言前就中止。現有摘錄只支持測試設施當時不可讀；缺少方塊、區塊與其他測試的狀態，無法確定是卸載、覆寫或其他原因。
- `Can't keep up!` 在全數通過的回歸中也會出現。它反映伺服器落後，無法單獨解釋任何特定斷言。

## 不確定之處

- 兩個抓取失敗訊息沒有記錄當時的候選、計時器、乘騎狀態或 Forge 事件結果。抓取流程的移植差異可以從原始碼確認，但無法把每一筆歷史失敗歸到特定條件。
- 初級太陽能板已改用即時方塊資料。1.12.2 與 1.20.1 的擋光和方塊形狀規則有差異，部分方塊與流體的邊界行為未經實測。進階太陽能板遇到未載入區塊時的斜向掃描也有可另行核對的差異，本次未改動。

## 修改檔案與檢查

- `galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java`
- `galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/blockentity/PowerMachineBlockEntity.java`
- `ANSWER.md`

已靜態比對失敗斷言、移植實作與原版對應段落，並重讀修改後的程式。依題目限制，未執行 Gradle、編譯或 GameTest。
