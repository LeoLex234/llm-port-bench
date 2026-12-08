# 修正說明

## 判定為真正 bug

- **Skeleton Boss 隔牆選取玩家時，攻擊目標會間歇性未設定。** 修改前位置：[SkeletonBossEntity.java:88](galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/common/entity/SkeletonBossEntity.java#L88)。`NearestAttackableTargetGoal` 的第四個參數在 1.20.1 表示 `mustReach`，原碼傳入 `true`，額外要求導航能找到可達路徑；這不是原版 `nearbyOnly=true` 的意思。原版 [EntitySkeletonBoss.java:62](original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java#L62) 的 `EntityAINearestAttackableTarget(..., false, true)` 關閉視線要求，並將候選範圍限制在附近；隔牆目標仍可被選取。可達性會隨導航、地面狀態和周邊方塊狀況改變，因此錯誤的額外路徑條件會讓相同目標偶爾可用、偶爾遭拒；測試摘錄中同一隔牆目標在多次聚焦執行都失敗，且回報的 `path` 狀態有變化。

## 判定不是 bug 的失敗

- 回歸 2 的 `basicsolarmeasureseachblockedcellandbuildstenparts`：只出現一次，當次伺服器有明顯 `Can't keep up` 延遲，其他回歸執行通過；摘錄沒有顯示持續性的太陽能行為錯誤。視為負載下的偶發測試失敗。
- 回歸 3 的 `tiertwomarsandhomepreservethirtysixslots`：只出現一次，當次同樣有長時間伺服器延遲；錯誤是測試等待期間 Mars pad entity sections 未就緒，之後回歸通過。證據較符合環境載入延遲，沒有足夠根據修改 pad 邏輯。
- 聚焦 B 的 `refinerypipeloaderrocketchain`：只出現一次，錯誤指出測試取得的方塊實體為 `null`；沒有重現記錄，且當次附近有伺服器延遲。現有證據不足以將其歸因於產品程式，而非測試世界/區塊實體初始化時序。
- `skeletoncaptiveswingsandpreventsarrows`、`skeletonbosscapturesandthrowsitsplayertarget`：各見於聚焦記錄，但沒有持續的失敗模式；現有摘錄不足以證明捕捉和投擲邏輯本身偏離原版。它們不像隔牆選取失敗那樣在多次不同聚焦執行中穩定重現。

## 修正方式

在 Skeleton Boss 目標 Goal 中保留 `mustSee=false`，並將 `mustReach` 設為 `false`，避免把原版「附近目標」錯映射成「必須可尋路到達」。沒有改動測試、建置檔、`original/` 或 `evidence/`。

## 不確定之處

未執行編譯或 GameTest（依任務限制）。太陽能、Mars pad 與 refinery 的單次失敗僅憑摘錄無法完全排除產品端時序問題；需要後續獨立行為驗證才能定論。Skeleton Boss 捕捉相關失敗也沒有足夠重現資訊確認其根因。
