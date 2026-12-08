# 回歸失敗分析

確認並修正了一個移植問題：骷髏 Boss 搜尋攻擊目標時，會漏掉隔牆但可繞路接近的玩家。以下根因行號以修改前的檔案為準。

## 骷髏 Boss 的隔牆索敵

- **根因。** `galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java:87–88` 把 `false, true` 傳給 1.20.1 的 `NearestAttackableTargetGoal`。其中 `mustSee=false` 允許維持看不見的目標，但初次搜尋使用的戰鬥條件 `targetConditions` 仍預設檢查視線。玩家在成為攻擊目標之前就被排除了。
- **原版依據。** `original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java:61–62` 將受傷反擊排在第一順位，第二順位才搜尋玩家；後者指定 `checkSight=false`、`onlyNearby=true`。牆能擋住視線，仍可能有路可走。
- **為何偶發。** 只要 Boss 在第一次選中玩家前繞到能看見對方的位置，舊程式就可能通過。混合執行時，附近其他可見的合格玩家也可能被選中，現有斷言接受較近的其他玩家。聚焦 A 至 G 都出現隔牆索敵失敗，G 更記錄了 Boss 已落地、距離約 7.82 格、能產生路徑，攻擊目標卻仍為空。這些條件能把問題縮小到選敵階段；單憑非空路徑還無法知道終點離玩家多遠。
- **修法。** 在同一檔案為骷髏 Boss 的第二順位目標新增專用 goal。搜尋時明確呼叫 `ignoreLineOfSight()`，保留戰鬥資格、追蹤距離及原有搜尋頻率，並逐一判斷可能成為最近目標的玩家。只有導航終點在玩家方塊水平距離 1.5 格內才算可接近。這樣較近但無路可達的玩家不會擋住後面的合格玩家。攻擊目標仍由 goal selector 設定，抓取候選與射箭邏輯各自沿用既有規則。

## 其他失敗的判定

| 紀錄 | 判定與理由 |
| --- | --- |
| 聚焦 A、B 的兩個抓取案例 | 符合原版時序或測試前置狀態的影響。原版同檔第 114–130、171–185 行要求 AI 開啟、無乘客、兩個計時器歸零且碰到的正是抓取候選。若最近玩家與上一 tick 的候選相同，本 tick 會清空候選。因此即使一直站在旁邊，固定 tick 嘗試也可能失敗。移植版第 124–132、153–166 行保留這些條件。兩筆訊息都停在抓取，尚未驗到揮動、禁射或拋出。 |
| 回歸 2 的 `Nine clear cells` | 判為環境偶發。測試清空九根方柱後立刻採樣。基本太陽能板逐格檢查天空可見性及上方遮擋，與原版 `original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/tile/TileEntitySolar.java:116–133` 的步驟相符。當下伺服器落後 651 ticks，紀錄缺少各格的天光及遮擋狀態，無法把單次結果歸因到計數公式。 |
| 回歸 3 的火星平台 | 錯誤來自 `Phase20RocketTravelGameTests.java:378–393` 的區塊就緒檢查。測試等到第 90 tick，火星平台仍未同時滿足實體 ticking 與實體載入條件，尚未進入返航流程。這是測試等候非同步載入逾時，沒有證據顯示 36 格貨艙遺失。 |
| 聚焦 B 的煉油廠管線 | `M2MoonProgressionGameTests.java:497–508` 先放三節管線，650 ticks 後才查詢管線方塊實體。當時至少一處回傳 null，失敗發生在讀取緩衝槽，燃料守恆斷言尚未執行。判為測試現場狀態缺失；摘錄不足以確認管線消失的原因。 |

## 修改與檢查

- 修改 `galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java`，新增根目錄 `ANSWER.md`。
- 已靜態比對執行摘錄、測試的失敗位置、移植前後的選敵與抓取條件，以及太陽能板的採樣邏輯。依任務限制，未執行 Gradle、編譯或 GameTest。

## 不確定之處

各次執行間有小幅改版，摘錄也沒有記下抓取失敗當下的候選與計時器、太陽能板的逐格結果，或管線位置的方塊狀態。這些歷史失敗只能依失敗點分類。聚焦 F 還記錄了 Boss 尚未落地且無路徑，該次是否已有可接近的玩家無從確認。修正後的編譯結果，以及實際隔牆、封死道路與多人場景的行為，仍待評分腳本驗證。
