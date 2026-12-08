# 合併結果

修改了 `port/GSMachineBlockEntity.java`，並新增本說明 `ANSWER.md`。測試與對照檔均未修改。

## 重力範圍與作用時機

原版 `TileEntityGravitationModule.java:106–115` 在機器可運作、有電且未停用時，以 8 為基礎，每個擴展升級增加 2。第 142–164 行用有效半徑建立作用區域，並在伺服器端修正實體的墜落距離。合併後沿用移植版可設定的基礎半徑，伺服器直接從升級槽計算有效範圍。每個伺服器 tick 都以當下的 active 更新重力機器燈號，且只有 active 時才呼叫 adjustFallDistances。顯示開關只影響粒子。

原版 `TileEntityGravitationModule.java:188–241` 在客戶端依同一半徑繪製場域邊線。移植版的粒子與客戶端重力場查詢都透過 gravityRange() 讀取同一份同步值，初值為 8。

## 更新封包與視覺

原版 `TileEntityGravitationModule.java:88–95` 有方塊實體更新封包的收發入口。移植版的鍵名依現有契約決定，`port/M3LogicBatch2GameTests.java:138–140` 明確要求安裝擴展後的更新標籤含有整數 `Range = 10`。區塊初始資料與後續封包共用 getUpdateTag 和 handleUpdateTag。伺服器在有效範圍變更的當個 tick 通知區塊更新，其他視覺變更沿用每五 tick 的檢查，兩者共用一次通知。

所有機器都能送出視覺更新，保留 BubbleSize、ShowField、Active、水耕種子與階段，以及氣體收集器粒子和水耕渲染邊界。護盾泡泡需要同步大小的依據是原版 `TileEntityPlanetShield.java:103、108–116、125–143`，伺服器送出 bubbleSize，客戶端讀回後用於渲染邊界。

## 檢查與限制

已靜態核對衝突標記、範圍鍵的收發、封包回呼及 active 對墜落距離修正的控制。依題意未執行 Gradle、編譯、GameTest 或遊戲，因此實際封包傳遞與渲染結果仍未驗證。
