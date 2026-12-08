# GameTest 失敗判讀

修正了骷髏王隔牆索敵與基本太陽能板的天空判斷。以下根因行號均以修改前為準。紀錄涵蓋數個稍有差異的版本，因此能從現行程式確認的缺陷，與能從某次失敗訊息確認的現場狀態，分開說明。

## 1. 骷髏王無法鎖定牆後可接近的玩家

- **位置**　`galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java:86–88`。原版對應 `original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java:61–62`。
- **根因**　原版目標 AI 傳入 `checkSight=false, onlyNearby=true`，允許選取看不見但可接近的玩家。移植版照抄兩個布林值，但 1.20.1 的 `NearestAttackableTargetGoal` 在初選玩家時另用戰鬥用的 `TargetingConditions`，預設會檢查視線。目標維持階段的 `mustSee=false` 救不回已在初選被排除的玩家。初選也必須檢查路徑，否則移除視線限制後可能鎖定被完全隔開的玩家。
- **偶發條件**　玩家在選敵時可見、骷髏王繞出牆角，或附近另有可見玩家時，舊程式也能取得目標。聚焦 G 在地面、距離約 7.82 格、能產生路徑，仍記錄到 `lockedTarget=none`，符合初選即被視線擋下的情形。聚焦 F 記錄到未著地且無路徑，單憑該次結果無法證明索敵錯誤。
- **修法**　在原有優先序註冊骷髏王專用的玩家目標 AI。初選忽略視線，依序檢查戰鬥資格、追蹤範圍、活動區域與可達性。按原版附近判定，以路徑終點到玩家方塊的水平距離平方 ≤ 2.25 為準，在合格者中選最近者。仍由目標 AI 的正常排程啟動攻擊，受傷反擊優先。

## 2. 基本太陽能板清空後可能讀不到九格

- **位置**　`galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/blockentity/PowerMachineBlockEntity.java:276–283`。原版對應 `original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/tile/TileEntitySolar.java:116–134`。
- **根因**　原版逐柱以面板高度的天空可見性（由該柱方塊的光阻高度決定）為第一關，再從面板上一格掃描不透明方塊。移植版第一關使用 1.20.1 的 `level.canSeeSky`，讀取天光引擎的結果。第一關若仍讀到舊遮蔽，後面的方塊掃描直接略過。第二關使用的 `canOcclude()` 也只表示方塊可參與遮蔽，不能直接代表完整的不透明立方體。
- **偶發條件**　`M3cPowerGameTests.java:38–41,90–96` 連續清空九柱、確認結構後，隨即量測。剛清掉遮蔽物與天光已更新完畢時，方塊相同卻可能量到不同結果。這個呼叫直接量測，並未經過日夜、天氣或發電換算。
- **修法**　每柱直接讀取當下的方塊狀態，一次掃描完成兩關。從面板本格起檢查 `getLightBlock`，從上一格起另檢查 `isSolidRender`；遇遮蔽只扣該柱。面板零光阻的定義見 `SolarPanelPartBlock.java:26–27`。掃描上限沿用移植版的維度建築高度。

## 其餘失敗

| 紀錄 | 判讀依據 |
| --- | --- |
| 回歸 3，二階火箭往返火星 | `Phase20RocketTravelGameTests.java:353–374` 已檢查去程成功、火星氣球身分、36 格容量、首末貨格與燃料。第 380–393 行才由測試強制載入目的地區塊，等待 `isPositionEntityTicking` 和 `areEntitiesLoaded`。第 90 個測試 tick 仍未就緒就會報出紀錄中的訊息，當時尚未呼叫返程。判為測試的區塊就緒期限；本次沒有證據指向貨物遺失，返程也未受這次結果驗證。 |
| 聚焦 A、B，抓取、擺動與拋擲 | 兩種訊息都出現在抓取當下，尚未驗證擺動或拋擲。原版 `EntitySkeletonBoss.java:114–130,171–179` 碰撞時比對獨立的抓取候選，且同一玩家連續最近時，候選會在玩家與空值間交替。現行移植的 `SkeletonBossEntity.java:123–132,153–165` 保留這個分支、AI 開關與計時門檻。現行 `BossParityGameTests.java:170–179` 與 `Phase15GameTests.java:131–142` 已加入世界玩家並取樣候選。只設定攻擊目標、在空值的 tick 嘗試、或 AI 尚未開啟，都不足以觸發原版抓取。判為舊紀錄未證實抓取邏輯有缺陷；紀錄沒有列出當時是哪個門檻阻止抓取。 |
| 聚焦 B，煉油廠至火箭的流體管線 | `M2MoonProgressionGameTests.java:497–508` 放好三節管線，650 tick 後再讀三個座標。例外發生在對空的方塊實體呼叫 `buffer()`，尚未執行流量守恆斷言。已核對 `GCBlockEntities.java:55–56` 的註冊、`FluidPipeBlock.java:26–28,54–57,70–74` 的建構與鄰接更新，以及 `FluidPipeBlockEntity.java:25–29,45–74` 的傳輸路徑。更新連接只改同一管子的狀態，分配流體只改槽內容。發射台拆除也限定同類發射台方塊（`LandingPadFullBlock.java:73–82`）。這次只證實取樣時缺少實體，無法從紀錄判定是哪一節、當時的方塊或移除原因，故保留未定。 |

## 檢查與不確定之處

已靜態對照失敗斷言、現行正式程式與 1.12.2 對應片段，並回讀兩處修改。修改檔案為上述兩個 Java 檔及本文件。依題意未執行 Gradle、編譯或 GameTest，實際通過情形待評分腳本驗證。

聚焦紀錄的 `path=true` 只表示找到路徑物件，沒有列出終點；因此無法確認每一次隔牆案例都具備原版要求的可達性。太陽能紀錄也未記下九柱的個別天光值，無法重建回歸 2 的光照更新時序。該次斷言只涉及基本面板，本次修正範圍限於基本面板的垂直量測。
