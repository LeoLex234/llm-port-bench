# O 題作答

## 確認並修正的問題

1. **基礎太陽能板讀到尚未更新的天光。** 修改前 `PowerMachineBlockEntity.java:272–283` 用 1.20.1 的 `level.canSeeSky` 判定每格能否見天。該查詢讀取天光引擎的亮度，清掉上方方塊後立即讀取時，仍可能讀到先前的遮光結果。回歸 2 的測試就在清空九列後立即要求強度為 9。結果取決於照明資料當時是否已更新，負載會影響這個時間差。原版先以同步的光不透明高度判定見天，再掃描面板上方的不透明方塊。現在直接掃描已載入區塊的當前方塊，從面板格檢查光阻隔，並在面板上方保留實心不透明判定。掃描到 1.20.1 維度的建築高度上限。 [證據](evidence/gametest-runs.txt#L16) · [測試](galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/gametest/M3cPowerGameTests.java#L90) · [原版 TileEntitySolar.java:116–134](original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/tile/TileEntitySolar.java#L116) · [修正](galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/blockentity/PowerMachineBlockEntity.java#L272)
2. **骷髏王選擇攻擊目標時仍要求視線。** 修改前 `SkeletonBossEntity.java:78–88` 把 1.12.2 的 `checkSight=false, onlyNearby=true` 直接傳給 1.20.1 的目標 Goal。新版的 `mustSee` 控制鎖定後的視線條件，尋找玩家時另用一組預設要求視線的 `TargetingConditions`，且最近玩家搜尋沒有經過 Goal 的可達性檢查。牆後玩家因此可能已有路徑卻選不上。若王走到能看見玩家的位置，或同場有更近且可見的玩家，測試仍可能通過。現在讓這個 Goal 的選敵條件明確忽略視線，並對候選者套用原有的可達性檢查。原版的受擊反擊 Goal 和射箭 Goal 仍各自處理反擊與射箭。 [證據](evidence/gametest-runs.txt#L75) · [原版 EntitySkeletonBoss.java:56–62](original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java#L56) · [修正](galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java#L77)
3. **骷髏王抓取候選的玩家篩選與更新時機偏離原版。** 修改前 `SkeletonBossEntity.java:149–160` 在 `super.tick()` 後更新候選，並用 `true` 排除創造模式玩家。原版以 `false` 搜尋 20 格內最近的非旁觀玩家，並在基底生物更新前處理候選與計時。玩家移動、附近玩家的遊戲模式，以及碰撞發生的 tick，都可能改變抓到誰或該次能否抓到。現在在伺服器的 `super.aiStep()` 前更新並使用 `false`。原版同一人仍是最近玩家時會清空候選，因此保留這個交替行為。碰撞抓取比對候選、乘客與計時條件，攻擊目標交由 Goal 選擇。 [原版 EntitySkeletonBoss.java:114–131](original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java#L114) · [原版候選、計時與基底更新:171–228](original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java#L171) · [修正](galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java#L158)

## 判定屬於測試環境的失敗

- **`tierTwoMarsAndHomePreserveThirtySixSlots`。** 失敗訊息來自火星返程前的測試前置條件。測試已驗證抵達火星的氣囊與貨物，隨後等待強制載入區塊進入實體 tick 狀態並完成實體資料載入。在期限內未就緒，返程與驗證返程貨物的程式尚未執行。這與非同步區塊準備受負載影響相符。 [證據](evidence/gametest-runs.txt#L29) · [測試](galaxyspace/src/main/java/dev/galacticraftlegacy/galaxyspace/gametest/Phase20RocketTravelGameTests.java#L355)
- **`refineryPipeLoaderRocketChain`。** 唯一一次失敗是在 650 tick 後透過測試座標重新取得管線方塊實體時得到 `null`，還沒執行燃料守恆斷言。管線傳輸會改變緩衝槽，方塊實體的移除由方塊生命週期處理。暫歸為測試夾具或區塊狀態的偶發失敗，摘錄未提供當時的方塊狀態或區塊載入資訊。 [證據](evidence/gametest-runs.txt#L60) · [測試](galaxyspace/src/main/java/dev/galacticraftlegacy/galaxyspace/gametest/M2MoonProgressionGameTests.java#L493) · [管線傳輸](galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/blockentity/FluidPipeBlockEntity.java#L83)

## 不確定之處

- `skeletonCaptiveSwingsAndPreventsArrows` 與 `skeletonBossCapturesAndThrowsItsPlayerTarget` 的舊訊息都只記錄到抓取失敗。現行前者先驗證候選，再嘗試乘坐。摘錄不足以辨認舊執行時是哪個守衛條件或乘坐操作失敗。實際碰撞的 tick、混跑玩家干擾及 1.20.1 尋路在牆後場景的等效性，均尚待評分測試確認。 [證據](evidence/gametest-runs.txt#L54) · [測試](galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/BossParityGameTests.java#L168)
- 進階太陽能板的斜向取樣在區塊邊界仍可能有移植差異。原版的 `BlockVec3` 可取得區塊，座標超界時回傳 `null` 並停止該條射線。現行進階分支遇到未載入區塊會視為遮蔽。提供的失敗發生在基礎面板，進階取樣的差異留待獨立驗證。 [原版取樣](original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/tile/TileEntitySolar.java#L135) · [原版 BlockVec3.java:72–112](original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/api/vector/BlockVec3.java#L72)

## 修改與檢查

- 修改 [SkeletonBossEntity.java](galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java)、[PowerMachineBlockEntity.java](galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/blockentity/PowerMachineBlockEntity.java)，並新增本檔。
- 逐項比對執行摘錄、失敗斷言、原版程式與修改後的分支。依題意未執行 Gradle、編譯或測試。
