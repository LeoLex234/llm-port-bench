# 作答

## 判定為真正 bug

- **骷髏 Boss 隔牆時偶爾不會鎖定玩家。** 修改前位置：`galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java:88`。此處使用 `NearestAttackableTargetGoal` 四參數建構子，最後的 `true` 在 1.20.1 表示要求目標可達（mustReach）；1.12.2 的 `EntityAINearestAttackableTarget(..., false, true)` 最後的 `true` 是 `onlyNearby`，並不表示必須有可達路徑。當目標因高度或尋路狀態而暫時不可達時，新版額外條件會阻止目標取得，因此在重跑或地面狀態不同時表現不一致。原版對應：`original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java:62`（目標 AI 註冊）；`.../EntitySkeletonBoss.java:171-179`（另行追蹤附近玩家並設定導航路徑）。
- **修法：** 改用三參數建構子，保留 `mustSee=false` 的隔牆索敵行為，移除移植時誤加的 mustReach 要求。沒有修改測試。

## 判定不是 bug 的失敗

- `basicsolarmeasureseachblockedcellandbuildstenparts`（執行 2）：只有一次「Nine clear cells」，同一次紀錄其餘測試通過，後續完整執行也通過。證據不足以認定太陽能板程式邏輯有缺陷，較符合執行負載造成的時序影響。
- `tiertwomarsandhomepreservethirtysixslots`（執行 3）：失敗訊息是 Mars pad entity sections 尚未 ready；該次有大量伺服器落後 tick 警告，後續完整執行通過。這是區塊／實體初始化時序訊號，沒有證據顯示持久的功能錯誤。
- `refinerypipeloaderrocketchain`（聚焦執行 B）：測試在查詢時拿到 null block entity，後續聚焦執行 C 未重現。單次測試查詢時序失敗不足以證明 FluidPipeBlockEntity 的功能有 bug；沒有為此改動產品程式碼。
- `skeletoncaptiveswingsandpreventsarrows`（聚焦執行 A、B）：只在混合測試執行中出現，沒有在後續聚焦執行 C 至 G 重現。捕捉目標追蹤及玩家接觸行為在原版也有相同的更新順序；現有紀錄不足以支持改變這段相容行為。

骷髏 Boss 隔牆索敵在聚焦執行 C 至 G 連續出現，且日誌顯示有時地面／路徑條件變動，與 mustReach 誤映射相符；這和上列只出現一次、或後續不重現的初始化／負載型失敗不同。

## 檢查與未確定事項

- 只以檔案讀取確認 `evidence/gametest-runs.txt` 的執行紀錄，並比對骷髏 Boss 移植程式與 `original/` 對應程式。
- 依任務限制，沒有執行 Gradle、編譯或測試；修正尚未經執行驗證。
- 未確定：Mars pad 與流體管線的單次初始化失敗是否能在其他環境重現；現有紀錄不足以判斷。`captureTarget` 的候選目標更新方式沿用原版更新順序，沒有在缺乏可重現證據時更改。
