# GameTest 回歸診斷

## 確認並修正的問題

骷髏 Boss 隔著牆時可能一直無法鎖定可繞路抵達的玩家。修改前的位置是 `galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java:86–88`。第 88 行把 `false, true` 傳給 1.20.1 的 `NearestAttackableTargetGoal`。其中 `mustSee=false` 允許維持看不見的目標，但首次搜尋玩家使用另一組 `TargetingConditions`，預設仍會檢查視線。玩家可能在成為攻擊目標之前就被排除。

原版 `original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java:61–62` 先登記受傷反擊，再登記不要求視線、要求可接近的最近玩家目標。聚焦 D、E、G 都記錄到 Boss 已落地且能建立路徑，G 還明確記錄沒有鎖定目標。路徑存在和眼睛看得見玩家是兩個獨立條件。搜尋時若 Boss 已遊走到能看見玩家的位置，或場內有另一位更近、看得見的合格玩家，同一錯誤就可能沒有表現出來。聚焦 F 當下未落地且無路徑，單看 F 無法判定視線問題。

修正放在骷髏 Boss 自己的玩家目標 goal。它在搜尋時明確忽略視線，沿用戰鬥資格、偵測距離與目標選擇排程，並在選最近玩家前逐人檢查活動範圍與路徑終點。終點與玩家所在方塊的水平距離須在 1.5 格內，因此只走到牆邊的部分路徑不足以鎖定目標。受傷反擊仍有較高優先權，抓取仍由玩家接觸與抓取候選狀態決定。

## 其餘失敗的判讀

| 執行與失敗 | 判讀依據 |
| --- | --- |
| 聚焦 A、B 的 `skeletonCaptiveSwingsAndPreventsArrows`，以及 B 的 `skeletonBossCapturesAndThrowsItsPlayerTarget` | 都在抓取當下失敗，尚未檢查擺動、射箭或拋出。原版同檔第 114–130 行要求碰到指定候選人、AI 開啟、無乘客且兩個計時器歸零。第 171–179 行會在最近玩家已是候選人時清空欄位，因此即使玩家站著不動，抓取也有 tick 相位差。現行程式保留這個分支。歷史訊息沒有當時的候選人或計時器值，無法把這兩個失敗歸因於現行抓取程式。 |
| 回歸 2 的 `basicSolarMeasuresEachBlockedCellAndBuildsTenParts` | 結構檢查已通過，失敗的是清空九個直欄後立即讀取的天空判定。現行 `PowerMachineBlockEntity.java:277–283` 會先查天空再逐欄向上找遮擋，原版 `original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/tile/TileEntitySolar.java:116–134` 也有兩道檢查。這次失敗與伺服器落後 651 ticks 的警告同時發生，符合清空後天光尚未更新的情況。紀錄沒有各格的光照或遮擋資料，無法證實哪一格失敗，也沒有指出發電公式錯誤。 |
| 回歸 3 的 `tierTwoMarsAndHomePreserveThirtySixSlots` | `Phase20RocketTravelGameTests.java:378–393` 等待火星停機坪區段進入 entity-ticking 並完成實體載入，到第 90 tick 仍未就緒便失敗。當時還沒執行回程，這筆訊息能定位到非同步區段準備逾時，無法據此推論 36 格貨物遺失。 |
| 聚焦 B 的 `refineryPipeLoaderRocketChain` | `M2MoonProgressionGameTests.java:497–508` 放好管線後等 650 ticks 才讀取緩衝槽。這次讀取時有一個位置缺少管線方塊實體，守恆斷言尚未執行。`FluidPipeBlock.java:26` 在放置時建立實體。摘錄缺少失敗時的方塊與區段狀態，無法判定管線何時消失，也沒有證據指向流量計算。 |

## 檢查與不確定之處

已對照上述失敗位置、原版選敵與抓取分支，並回讀修改後的 goal 註冊、搜尋條件與路徑終點判斷。變更檔案為 `galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java` 和本份 `ANSWER.md`。

依任務限制僅做靜態核對，未編譯、未執行 Gradle 或 GameTest。實際尋路仍受地形及 Boss 當下位置影響。歷史執行之間程式曾有小幅變動，太陽能的光照時序、管線實體缺失的原因，以及各次抓取失敗時是哪個條件不成立，都無法由摘錄還原。
