# 回歸失敗診斷

修正兩個可從原始碼確認的行為差異：骷髏魔王取得隔牆攻擊目標，以及基本太陽能板計算九格採光。以下修正位置均為**修改前行號**。原版路徑以 `original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/` 為起點。

## 骷髏魔王無法鎖定隔牆玩家

- **位置與根因**　`galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java:86–88`。原版 `core/entities/EntitySkeletonBoss.java:61–62` 讓受傷反擊優先，平時搜尋最近的可攻擊玩家，允許視線受阻，但要求能尋路接近。移植版照抄了 `false, true`。在 1.20.1，目標維持時的 `mustSee` 與初次搜尋用的 `TargetingConditions` 是兩道判斷。關掉前者，初選仍會以視線淘汰牆後玩家。一般最近玩家搜尋也不會替每個候選檢查路徑終點。
- **為何時好時壞**　聚焦 D、E、G 查得到路徑卻沒有鎖定牆後玩家。路徑存在、路徑足夠接近、當下看得見，是三件不同的事。搜尋有隨機間隔，魔王也會走動；若搜尋時已繞到能看見玩家的位置，舊程式就可能成功。測試亦接受較近的其他玩家，所以完整回歸通過，不能證明隔牆初選正確。聚焦 F 當時尚未著地，也查不到路徑，單憑該次失敗無法診斷視線問題。
- **修法**　用魔王專用的最近玩家目標，在初選明確忽略視線，沿用戰鬥資格、追蹤距離及 AI 搜尋排程。在活動範圍內，逐一比對候選的路徑終點與玩家方塊座標，水平距離平方不超過 2.25 才算能接近，最後選最近的合格玩家。這也涵蓋「最近者被封住、次近者可達」的情形。反擊仍有較高優先權。

## 基本太陽能板偶爾少算已清空的格子

- **位置與根因**　`galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/blockentity/PowerMachineBlockEntity.java:272–289`。原版 `core/tile/TileEntitySolar.java:116–133` 對九格各自先查面板高度的直通天空條件，再從底座上方第三格起排除不透明實心方塊。1.12.2 的天空判斷取決於該直欄的遮光高度。移植版使用 1.20.1 的 `level.canSeeSky`，讀到的是天空光照值；即使直欄已清空，光照尚未更新時也會提早判定失敗。後面的 `canOcclude()` 又只表示方塊可以參與遮蔽，範圍比原版的不透明實心判斷廣。
- **為何時好時壞**　`M3cPowerGameTests.java:38–42、90–96` 清空九欄後立即量測。方塊狀態已更新，光照資料能否反映同一次變動則受更新時機影響。這能解釋回歸 2 的「Nine clear cells」；該斷言直接呼叫量測，不經日夜、天氣或發電公式。
- **修法**　每格從面板高度起讀取已載入區塊的實際方塊狀態，一次掃到世界建築上限。任何有正遮光值的格子都會擋住直射天空，面板之上另查 `isSolidRender`。因此清空九欄即可數到九格，正上方加一塊石頭只會扣掉對應的一格。這項修改只用於基本型面板。

## 其他失敗的判讀

| 紀錄 | 查核與判定 |
| --- | --- |
| 聚焦 A、B：`skeletonCaptiveSwingsAndPreventsArrows`、`skeletonBossCapturesAndThrowsItsPlayerTarget` | 失敗發生在抓取，還沒驗到揮動、射箭或投擲。原版 `core/entities/EntitySkeletonBoss.java:114–130、171–189` 使用獨立的 20 格抓取候選。當同一玩家仍是最近者，原版會在下一次更新走入清空分支，所以候選可能隔 tick 才出現一次。移植版修改前 `SkeletonBossEntity.java:124–132、153–169` 保有這個規則、初始 20 tick 冷卻、AI 與乘客條件。現有 `BossParityGameTests.java:168–179` 和 `Phase15GameTests.java:129–143` 已將玩家加入世界並對準候選時機。把攻擊目標直接當作可抓取者，或讓候選永遠有效，都會改掉原版行為。早期摘錄沒有記下哪個抓取條件不成立，無從認定是現版另一個抓取缺陷。 |
| 回歸 3：`tierTwoMarsAndHomePreserveThirtySixSlots` | `Phase20RocketTravelGameTests.java:350–393` 已成功移轉到火星並核對氣球、火箭物品及首尾貨格，才要求強制載入停機坪。報錯條件直接檢查目的區塊是否可 tick、實體區段是否已載入；到第 90 tick 仍未同時滿足，尚未進入返程。判定為測試等待非同步區塊就緒逾時，沒有觀察到 36 格貨物遺失。 |
| 聚焦 B：`refineryPipeLoaderRocketChain` | `M2MoonProgressionGameTests.java:493–509` 放置三節管線，650 tick 後重新用座標取方塊實體。例外發生在呼叫 `buffer()` 前，燃料守恆斷言尚未執行。`FluidPipeBlock.java:26、55–57、70–74` 建立管線實體，鄰居改變只更新同一方塊的連線屬性；`FluidPipeBlockEntity.java:83–131` 的傳輸路徑只改儲液量與同步狀態。測試查值時至少一個位置缺少方塊實體，現有證據不足以把它歸為輸送邏輯錯誤。 |

## 不確定之處與檢查範圍

依題意僅逐段比對失敗摘錄、現版測試、正式程式與 1.12.2 原始碼，並回讀修改後的兩條程式路徑。未執行 Gradle、編譯或 GameTest。歷次執行間程式有小幅變動，摘錄也沒有逐 tick 的候選、光照值、管線方塊狀態或區塊載入紀錄。尤其無法判明聚焦 B 哪一節管線在何時消失，或回歸 3 的兩個就緒條件究竟是哪一項逾時。伺服器落後警告本身無法回答這些問題。
