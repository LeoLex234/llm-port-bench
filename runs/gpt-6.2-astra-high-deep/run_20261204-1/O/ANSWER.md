# 回歸失敗調查

## 確認的缺陷與修正

骷髏首領應能鎖定牆後仍可走近的玩家。缺陷位於修改前的 `galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java:86–88`。對照 `original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java:61–62`，受傷反擊優先，其次才搜尋最近的可攻擊玩家。搜尋最近玩家時，原版關閉視線要求，並開啟 `onlyNearby` 的路徑檢查。

移植版把相同的兩個布林值傳給 1.20.1 的 `NearestAttackableTargetGoal`。其中 `mustSee=false` 允許已鎖定的目標離開視線，但首次搜尋用的戰鬥 `TargetingConditions` 仍會以視線篩掉玩家。該搜尋也沒有逐一套用 `mustReach` 的路徑適格檢查。只取消首次搜尋的視線檢查，會連無法走近的玩家也選進來。

聚焦 A 到 G 都記錄了牆後索敵失敗。G 在地面、相距約 7.82 格且能建立路徑時仍無目標。此處的 `path=true` 只代表有路徑物件，沒有記錄終點。首次選敵時若牆擋住視線就會漏選。若首領先遊走取得視線、較早已鎖定玩家，或同一世界有另一名更近且可見的合格玩家，觀察結果就可能不同。現有測試也接受更近的其他玩家（`BossParityGameTests.java:263–281`）。F 則同時記錄了離地且無路徑，該筆本身無法區分視線與可達性的影響。

修正限於骷髏首領的玩家索敵 goal。首次搜尋明確呼叫 `ignoreLineOfSight()`，沿用戰鬥條件對玩家資格及感知距離的篩選，檢查活動範圍，再依距離由近到遠查路。須有路徑終點，且終點與玩家方塊的水平距離平方不超過 2.25，才會選取該玩家。較近者無法走近時會繼續檢查下一位。沿用既有 goal 的抽查間隔、啟動、持續及結束機制。射箭仍由遠程攻擊 goal 處理。

## 其他失敗的判讀

| 紀錄 | 失敗發生的位置與判斷 |
| --- | --- |
| 聚焦 A、B 的抓取、擺動、投擲測試 | 兩個訊息都停在抓取，後面的擺動、弓箭與投擲斷言尚未執行。原版 `EntitySkeletonBoss.java:114–130、171–179` 以獨立欄位追蹤 20 格內的最近玩家。同一玩家已是候選時，下一次更新會清空欄位。修改前 `SkeletonBossEntity.java:124–130、153–161` 保留這個交替及抓取的 AI、乘客、冷卻條件。攻擊目標與當刻抓取候選可以不同。現有測試已先等冷卻，再等候選相符（`BossParityGameTests.java:173–179`、`Phase15GameTests.java:137–142`）。早期紀錄符合測試取樣時機或玩家配置差異，沒有指出現行抓取條件有缺陷。 |
| 回歸 2 的 `Nine clear cells` | 測試清空九根方柱後立即量測（`M3cPowerGameTests.java:38–41、90–95`）。基本板逐格查面板高度的天空光，再從面板上一格向上查遮蔽（`PowerMachineBlockEntity.java:276–283`），與 `original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/tile/TileEntitySolar.java:116–133` 的順序一致。這次讀值可能受清場後的天空光更新時序影響。該斷言沒有記錄各格的光照或遮蔽物。 |
| 回歸 3 的火星 36 槽往返 | `Phase20RocketTravelGameTests.java:367–393` 先核對抵達後的載具、槽數與貨物，再等待目的地同時允許實體 tick 且完成實體區段載入。失敗出在測試第 90 tick 的就緒期限，當時尚未進入返航驗證。這是目的地載入前置條件逾時。 |
| 聚焦 B 的煉油機、管線、裝填機與火箭 | `M2MoonProgressionGameTests.java:497–508` 放置三段管線，650 tick 後讀其中一段的方塊實體時取得 null，流量守恆斷言尚未執行。`FluidPipeBlock.java:26、74` 會建立管線實體，鄰接更新調整連接狀態。此筆顯示當時缺少測試預期的實體。紀錄不足以定位消失原因，亦未顯示流體計量有誤。 |

## 修改與檢查

- 修改 `galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java`，新增本報告 `ANSWER.md`。
- 靜態比對原版索敵註冊、逐刻抓取候選、碰撞抓取及持有乘客時的射箭條件。另核對每個失敗訊息所在的斷言，以及到該處已完成的檢查。
- 回讀修改範圍，核對隔牆可達、無路、路徑終點過遠、較近玩家不可達等分支，以及反擊優先序與抓取計時器。依任務限制未執行 Gradle、編譯或 GameTest。

## 不確定之處

各次紀錄之間有小幅改版。摘錄沒有保留早期抓取時的候選、冷卻或其他玩家位置，也沒有逐格光照、管線方塊最後狀態或區塊事件。因此無法把這些單次失敗精確歸因於某次更新或跨測試干擾。回歸 1 和 4 即使嚴重落後仍通過全部 837 項，單靠過載警告無法解釋個別失敗。修改後在實際 Forge 伺服器的編譯與行為仍待評分端驗證。
