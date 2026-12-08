# 回歸失敗調查

## 已確認的缺陷：骷髏首領無法初次鎖定隔牆玩家

`skeletonBossTargetsPlayerBehindWall` 在聚焦 A 至 G 均失敗。根因在修改前的 `galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java:86–88`。原版在 `original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java:61–62` 將受傷反擊排第一，最近玩家排第二，後者使用 `checkSight=false, onlyNearby=true`。因此，首領應能主動鎖定看不見、但有路可接近的玩家。

移植版照抄兩個布林參數，但 1.20.1 的 `NearestAttackableTargetGoal` 在第一次找玩家時使用獨立的戰鬥篩選條件 `targetConditions`。父目標的 `mustSee=false` 控制已取得目標後的視線要求，沒有關閉候選人篩選中的視線檢查。即使路能繞牆，玩家仍在鎖定前遭到排除。聚焦 D、E、G 的距離約為 8 至 12 格，均記錄到 `path=true`，G 更明確記錄 `lockedTarget=none`。F 記錄的是離地且無路，單靠 F 無法辨認這項缺陷。

偶發的是測試結果。目標 AI 間隔抽查，閒逛時首領與牆的相對位置會改變。若某次抽查時已能看見玩家，舊實作就可能通過；若始終被牆遮住，重試仍會拒絕同一人。共用世界中也可能有另一名更近且可見的玩家。摘錄涵蓋過程中略有變動的版本，沒有記下各次成功時的位置或候選人。

## 修法

只在骷髏首領的第二順位目標上關閉初次篩選的視線檢查。沿用原目標的抽查時機、戰鬥資格、追蹤距離與鎖定流程，逐一考慮活動範圍內的合格玩家。尋路終點與玩家腳下方塊的水平距離須在 1.5 格內，才將該玩家列入最近人選。這使隔牆有路的玩家可以入選，也避免較近但無路的玩家蓋過較遠的可達玩家。

射箭另有視線條件，見 `original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntityAIArrowAttack.java:62–68`。首領仍由既有遠程 AI 決定何時開火，並由獨立的碰撞邏輯決定何時抓人。

## 其餘失敗的判讀

| 摘錄中的失敗 | 程式與斷言所能支持的判斷 |
| --- | --- |
| `skeletonCaptiveSwingsAndPreventsArrows`、`skeletonBossCapturesAndThrowsItsPlayerTarget`（聚焦 A、B） | 失敗發生在上乘前。原版 `EntitySkeletonBoss.java:47–50、114–130、171–185` 另存最近玩家作為碰撞候選人，連續兩個 tick 遇到同一人會先選取、再清除。恢復時間初值為 20，抓取還要求 AI 啟用、沒有乘客、計時歸零。移植版修改前第 123–131、153–166 行保留這些條件。只設定攻擊目標或剛好在清除候選人的 tick 呼叫抓取，都不足以觸發。現有兩個測試已將玩家加入世界並對齊候選時機；舊訊息沒有記錄哪個前提不成立，也沒有指向擺動、禁射或投擲本身。 |
| `basicSolarMeasuresEachBlockedCellAndBuildsTenParts`（回歸 2） | 結構斷言已過，清空九柱後立即讀取日照值時失敗。`M3cPowerGameTests.java:38–42、90–96` 中清空與讀值之間沒有世界 tick。`PowerMachineBlockEntity.java:272–289` 對每格先查面板處的天空光，再由上方掃到世界頂，對應 `original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/tile/TileEntitySolar.java:116–133`。負載下光照更新尚未反映清空結果是合理解釋。這個直接量測不受日夜或天氣分支控制。 |
| `tierTwoMarsAndHomePreserveThirtySixSlots`（回歸 3） | `Phase20RocketTravelGameTests.java:377–393` 顯示火星目的地雖已強制載入，仍需等待區段能 tick 且實體載入完成。失敗在第 90 tick 的就緒期限，當時尚未進入回程；訊息無法證明 36 格貨物有損失。 |
| `refineryPipeLoaderRocketChain`（聚焦 B） | `M2MoonProgressionGameTests.java:497–509` 放好管線後等 650 tick 才查三個位置。例外來自其中一處取不到方塊實體，早於燃料守恆斷言。`FluidPipeBlock.java:26、74` 對管線建立實體，鄰居更新只改連接狀態。單次摘錄無法判明當時的方塊或區塊狀態，也未顯示流體傳輸錯誤。 |

## 修改檔案與檢查

- `galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java` — 修正骷髏首領的最近玩家目標。
- `ANSWER.md` — 本調查紀錄。
- 靜態核對原版目標註冊、攻擊與碰撞條件、現行斷言和日誌失敗位置。以修改前後的原始碼比對，變更集中在索敵註冊與其實作，反擊順位、射箭、抓取與投擲程式均保留。依題意未執行 Gradle、編譯或測試。

## 不確定之處

日誌裡的 `path=true` 只代表診斷當下取得路徑物件，沒有記錄路徑終點。未能從摘錄還原每次首領的位置、捕捉當下的候選人、清空後九格的天空光，或失去管線實體的原因。其他失敗暫按測試時序或環境線索處理。新實作在實際 Forge 伺服器上的編譯與行為仍待評分端驗證。
