# GameTest 回歸判讀

## 骷髏 Boss 隔牆選敵

修改前的 `galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java:87–88` 把 `false, true` 傳給 1.20.1 的 `NearestAttackableTargetGoal`。其中 `mustSee=false` 控制目標追蹤，但搜尋新玩家時，獨立的 `targetConditions` 仍會檢查視線。原版 `original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java:61–62` 要求 Boss 能選中可繞路接近的玩家，即使兩者之間有牆。

聚焦 D、E、G 都有路徑，卻沒有鎖定受測玩家。不同次執行時，Boss 的移動、抽查目標的時機，以及共用世界中是否有更近且可見的玩家，都會改變結果。G 的 `lockedTarget=none` 排除了當次已鎖定其他玩家的解釋。F 當下尚未落地且查無路徑，單靠 F 無法認定選敵有錯。

修正在原有優先序的選敵 goal 內完成。搜尋沿用戰鬥資格與偵測距離，明確忽略視線，並逐一檢查候選玩家的路徑終點。終點與玩家方塊的水平距離在 1.5 格內才算可接近，之後選擇最近的合格者。因此，較近但無路可達的玩家也不會擋住較遠的合格者。報復目標仍有較高優先序。

同檔修改前第 156–160 行還漏掉原版 `EntitySkeletonBoss.java:171–179` 的一次路徑查詢。已在更新抓取候選人時補回。原版第 174 行只計算路徑，取得候選人的流程不據此啟動導航或指定攻擊目標。這項遺漏可由原碼確認，但紀錄無法把某一次抓取失敗單獨歸因於它。

## 基礎太陽能板清空後低於九格

修改前的 `galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/blockentity/PowerMachineBlockEntity.java:276–283` 逐格呼叫現代 `canSeeSky`。它讀取天空光照，清除屋頂後，方塊狀態可能已更新，光照仍是舊值；沒有原生天空光照的維度也不能據此判斷直上方是否暢通。回歸 2 在清空九根直柱後立即量測，符合這個時序，但該次紀錄沒有各格的光照資料。

原版 `original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/tile/TileEntitySolar.java:116–133` 先依直柱的不透光高度判斷面板能否見天，再檢查面板上方的實心不透明方塊。現在每格從面板所在高度起讀取實際方塊，遇到擋光方塊即判陰影，從面板上方一格起也檢查實心不透明方塊。掃描上限沿用移植版的維度建築高度。九格各自計數，進階板仍使用原有的斜射線。

## 其他失敗的判讀

| 紀錄 | 判讀依據 |
| --- | --- |
| 聚焦 A、B 的兩個抓取案例 | 原版 `EntitySkeletonBoss.java:114–130、171–186` 要求碰到的玩家正好是當下的抓取候選人，且 AI 已啟用、沒有乘客、兩個計時器皆為零。若最近玩家一直是同一人，候選人會逐 tick 在該玩家與空值間切換。因此「已有攻擊目標」或「已過 20 tick」都不足以保證當刻能抓。現有兩份測試已先等候候選人；舊紀錄只印出抓取斷言，無法還原當刻的條件。抓取、擺動及禁射規則均保留。 |
| 回歸 3 的火星往返與 36 格貨艙 | `Phase20RocketTravelGameTests.java:378–393` 在第 90 tick 檢查火星平台區塊能否執行實體 tick，以及實體區段是否載入。失敗發生在這道準備檢查，尚未進入返航及貨艙驗證。紀錄支持非同步載入逾時。 |
| 聚焦 B 的煉油機、管線、裝載機與火箭 | `M2MoonProgressionGameTests.java:497–508` 放置三段管線，650 tick 後才逐段讀取。例外指出其中一次取得的管線方塊實體為空，在流體守恆斷言前就已中止。紀錄沒有指出哪段消失或原因，無從據此修改流體傳輸。 |

## 修改檔案與檢查

- `galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java`：修正攻擊目標搜尋，補回登記抓取候選人時的路徑查詢。
- `galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/blockentity/PowerMachineBlockEntity.java`：修正基礎板逐格見天判斷。
- `ANSWER.md`：記錄診斷、修改前行號及原版依據。

已靜態核對原版程式、對應 GameTest 的失敗位置與修改後的程式分支。回歸 1、4 的 837 項全過是題目提供的歷史紀錄。

## 不確定之處

依題意未執行 Gradle、編譯或測試，尚無本次修改的執行結果。歷次測試程式略有不同，紀錄也沒有路徑終點、失敗當刻的抓取候選人或遺失管線位置；因此個別執行的直接原因仍有推斷成分。
