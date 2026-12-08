# 骷髏首領隔牆索敵

## 根因與修正

修改前的 `galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java:86–88` 把 `false, true` 傳給 1.20.1 的 `NearestAttackableTargetGoal`。原版依據是 `original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java:61–62`：受傷反擊優先，主動索敵時可選擇視線受阻、但能走近的玩家。移植版兩個布林值雖相同，玩家搜尋使用的 `targetConditions` 卻仍是預設戰鬥條件。它在取得目標前就會因牆壁擋住視線而排除玩家。關閉目標維持階段的視線要求，無法讓已被篩掉的玩家進入候選名單。

聚焦 A 到 G 都有隔牆失敗。D、E、G 顯示 AI 已開啟、首領已落地且能產生路徑，G 更記錄到沒有鎖定任何目標。索敵有抽查間隔，首領也會移動；搜尋當下若已繞到能看見玩家的位置，或混跑時選到較近且可見的玩家，原來的測試就可能通過。紀錄沒有逐 tick 的候選玩家與路徑終點，無法還原每次通過的原因。

修正在同一檔案的目標選擇器內。搜尋玩家時明確忽略視線，並對候選人檢查可達性：在追蹤範圍內，導航路徑的終點與玩家所在方格的水平距離須在 1.5 格以內。這能區分繞得過去的牆和只產生部分路徑的死路。最近合格玩家的選擇、戰鬥資格、搜尋間隔與反擊優先序仍由既有 AI 處理。原版射箭另有視線判斷（同目錄 `EntityAIArrowAttack.java:59–68`）；此次只修改索敵。

## 其他失敗的判讀

| 紀錄 | 判讀與依據 |
| --- | --- |
| 聚焦 A、B 的抓人、擺動與拋擲 | 失敗點都在抓取，尚未驗到擺動、射箭或拋擲。原版 `EntitySkeletonBoss.java:114–120、171–179` 要求 AI 已啟用、沒有乘客、計時器歸零且玩家正是抓取候選。同一人連續最近時，候選會在該玩家與空值間交替。現有 `BossParityGameTests.java:169–179` 與 `Phase15GameTests.java:129–142` 已讓玩家加入世界、經過恢復期並對準候選狀態。較早的測試若只設定攻擊目標，或恰在候選為空時抓取，就會失敗。這兩筆不足以判定目前抓取邏輯有錯。 |
| 回歸 2 的基本太陽能板 | `M3cPowerGameTests.java:90–96` 清柱後立即量測。移植版 `PowerMachineBlockEntity.java:276–283` 與原版 `original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/tile/TileEntitySolar.java:116–133` 都要求各面板格能見天，再檢查上方遮蔽物。單次斷言沒有列出哪一格失敗或當時的天空光照；清柱後光照更新的時序是可能原因。沒有依據移除天空檢查。 |
| 回歸 3 的火星往返與 36 格貨艙 | `Phase20RocketTravelGameTests.java:386–393` 在第 90 tick 因火星發射台所在位置尚未進入實體更新狀態，或實體分區尚未載入而中止。當時正在等待返航前置條件，紀錄沒有顯示貨艙資料遺失。 |
| 聚焦 B 的煉油廠管線 | `M2MoonProgressionGameTests.java:497–508` 放置管線，650 ticks 後讀取各管線的緩衝槽。該次取得的方塊實體為空，尚未比較燃料收支。`FluidPipeBlock.java:26` 確實會建立管線實體。這筆孤例支持測試場景狀態異常，無法據此判定流體傳輸有錯。 |

## 檢查與不確定之處

修改檔案為上述 `SkeletonBossEntity.java` 與本交付檔 `ANSWER.md`。已靜態比對紀錄、現行測試的失敗位置、移植實作與原版來源。各次執行間曾有小幅修改；日誌中的過載警告不能單獨證明失敗由負載造成。尤其管線消失的原因、太陽能量測當下的光照，以及聚焦 F 未落地時的實際可達性，摘錄均不足以確定。依任務限制未執行 Gradle、編譯或 GameTest，修正後的執行結果待評分腳本驗證。
