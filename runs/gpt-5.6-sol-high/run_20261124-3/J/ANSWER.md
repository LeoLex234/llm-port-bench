# 完成說明

## 原因與依據

衝突來自兩個分支在同一區域加入不同用途的客戶端範圍鏡像與同步流程：邏輯分支需要在重力範圍改變時通知客戶端，並在伺服器 tick 修正實體墜落距離；視覺分支則已有包含泡泡、運作狀態、農作物與重力範圍的完整更新封包，且使用既有的 `"Range"` 欄位。

- `original/TileEntityGravitationModule.java:87-97`：原版提供更新封包，收包後載入封包 NBT，因此合併後保留 `onDataPacket` 並交給合併後的 `handleUpdateTag`。
- `original/TileEntityGravitationModule.java:100-136`：重力機器在 tick 中依可運作及供能狀態執行；其中 `112-115` 顯示每個範圍升級增加 2 格。
- `original/TileEntityGravitationModule.java:142-167`：作用範圍使用重力半徑，伺服器端對範圍內實體修正並將負的墜落距離夾到 0。
- `original/TileEntityGravitationModule.java:188-241`：客戶端在作用範圍邊界產生重力場粒子。
- `port/M3LogicBatch2GameTests.java:126-143`：現有整合契約要求擴展器將範圍增至 10，並由合併後的更新標籤以 `"Range"` 分享。

## 修改內容

- 解決 `port/GSMachineBlockEntity.java` 的全部衝突標記。
- 客戶端 `gravityRange()` 使用視覺分支既有的 `clientRange`；伺服器仍由半徑加上擴展器數量計算範圍。
- 沿用完整視覺更新標籤及既有 `"Range"` 鍵，避免另增不相容的 `"GravityRange"` 格式。
- 保留明確的 `onDataPacket` 委派，讓收到的封包套用完整合併後更新標籤。
- 伺服器 tick 同時保留 `syncVisual(server)`、重力範圍變更通知、方塊運作狀態及啟用時的墜落距離修正。
- `syncedGravityRange` 僅作伺服器端範圍變更快取；`clientRange` 僅作客戶端封包鏡像，避免兩種責任互相覆蓋。

## 檢查

- 靜態確認沒有剩餘合併衝突標記。
- 靜態確認 `gravityRange`、`getUpdateTag`、`getUpdatePacket` 等合併入口沒有重複定義。
- 靜態確認 `"Range"` 寫入／讀取一致，且沒有殘留競爭格式 `"GravityRange"`。
- 靜態確認視覺同步、即時範圍通知、墜落距離修正及客戶端範圍鏡像均保留。
- 靜態確認 Java 大括號平衡。

## 未做或不確定之處

- 依題目限制，未執行 Gradle、編譯、GameTest 或遊戲客戶端；因此尚未以編譯器及執行期驗證。
