# 判定與修正

## 1. 真正的 bug

### 骷髏王使用了錯誤的實體碰撞尺寸

- 根本原因：修改前的 `galacticraft/src/main/java/dev/galacticraftlegacy/galacticraft/registry/GCEntities.java:95` 把骷髏王註冊成 `.sized(1.8F, 4.2F)`。
- 原版對應：`original/Galacticraft-1.12.2-4.0.7/micdoodle8/mods/galacticraft/core/entities/EntitySkeletonBoss.java:54` 明確呼叫 `setSize(1.5F, 4.0F)`（反編譯名為 `func_70105_a`）。同檔 `:62` 使用不檢查視線、但要求目標可由路徑抵達的最近玩家目標 AI。
- 影響：移植版的骷髏王比原版寬 0.3、高 0.2 格。這不只是外觀差異；碰撞盒會參與 `PathNavigation` 的通行空間及路徑終點判定。`SkeletonBossEntity.java:88` 的 `NearestAttackableTargetGoal(..., false, true)` 只有在 `mustReach` 判定成立時才鎖定玩家，因此錯誤尺寸可讓繞過牆面的路徑成為部分路徑或暫時不可達，最終 `lockedTarget=none`。
- 為什麼偶爾出現：目標 goal 本身有隨機檢查間隔，王在取得目標前也會漫遊；落地點、漫遊位置和進行可達性快取/檢查的 tick 不同，錯誤碰撞盒不一定每次都卡在同一個路徑結果。這與紀錄中失敗時 `ai=true`、距離仍在追蹤範圍內、但 `lockedTarget=none` 相符；單純 `createPath(...) != null` 也不保證該路徑真的到達目標終點。

## 2. 判定不是正式程式 bug 的失敗

- `basicsolarmeasureseachblockedcellandbuildstenparts`：同一份程式碼在回歸 1、3、4 通過，只在回歸 2 的伺服器已落後 651 tick 時出現一次「Nine clear cells」。此測試先清除世界欄位後立即讀天空/方塊狀態；證據沒有顯示穩定的太陽能計算差異，反而與 GameTest 世界建立及負載時序一致。
- `tiertwomarsandhomepreservethirtysixslots`：訊息本身是「entity sections never became ready」，且同一輪伺服器嚴重落後。這是測試所需區塊/實體 section 未及時就緒，不是火箭槽位行為錯誤；其他回歸也能通過。
- `refinerypipeloaderrocketchain`：失敗是測試取方塊實體時得到 `null`，並非精煉廠、流體管或裝載器傳輸斷言失敗；同輪稍後落後 4651 tick，屬於結構/區塊尚未就緒的測試環境失敗。
- `skeletoncaptiveswingsandpreventsarrows` 與 `skeletonbosscapturesandthrowsitsplayertarget`：原版 `EntitySkeletonBoss.java:171-179` 的抓取候選會在相鄰 tick 於最近玩家與 `null` 之間切換，而且這些測試共用世界玩家清單、部分測試還直接 tick 未加入世界的王。全量回歸可通過，聚焦執行又伴隨嚴重延遲；目前沒有證據顯示抓取、擺動、禁止射箭或投擲的正式邏輯偏離原版，因此沒有為了穩定測試而放寬條件或硬塞狀態。

## 3. 修法

只修改 `GCEntities` 的骷髏王 `EntityType` 尺寸：

```java
.sized(1.5F, 4.0F)
```

這直接恢復原版碰撞盒，讓移動、碰撞與 `mustReach` 路徑判斷使用原版幾何條件；沒有強制設定攻擊目標、移除可達性要求、增加測試專用分支或修改 GameTest。

## 4. 不確定之處

- 依任務限制未執行 Gradle、編譯或 GameTest，因此修正後的實際回歸結果仍待評分環境驗證。
- 太陽能、火箭 entity section、管線方塊實體與抓取測試的偶發失敗依現有紀錄判定為負載/共用測試世界時序問題；若在無 `Can't keep up` 且隔離執行時仍能穩定重現，才需要另案追查。目前證據不足以正當化修改正式邏輯。
