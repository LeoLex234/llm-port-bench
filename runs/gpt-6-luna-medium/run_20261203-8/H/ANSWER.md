# 修正摘要

## 原因與依據

- `original/TileEntityCargoLoader.java:232-234`、`original/TileEntityCargoUnloader.java:189-191`：兩種貨物機都以 `byIndex().func_176746_e()` 作為電力輸入面，即 `FACING.getClockWise()`。
- `original/TileEntityOxygenCollector.java:137-144`、`original/TileEntityOxygenDistributor.java:295-302`、`original/TileEntityOxygenSealer.java:242-249`：這三種機器同樣以朝向順時針側作為電力輸入面。`original/TileEntityOxygenCompressor.java:118-125` 與 `original/TileEntityOxygenDecompressor.java:109-116` 顯示它們先將方塊朝向順時針旋轉，再回傳該方向作為電力輸入面。
- 氧氣面依原版電力輸入面的相反方向決定：集氧機輸出為 `original/TileEntityOxygenCollector.java:163-175`；壓縮機輸入為 `original/TileEntityOxygenCompressor.java:138-145`；減壓機輸出為 `original/TileEntityOxygenDecompressor.java:124-135`；分配器輸入為 `original/TileEntityOxygenDistributor.java:315-322`；密封機輸入為 `original/TileEntityOxygenSealer.java:262-270`。因此沿用共用氧氣側判斷與各機器既有的輸入／輸出允許設定，只校正其方向來源。
- `original/TileEntityLaserTurret.java:554-565`：LEFT 使用朝向順時針側、RIGHT 使用朝向逆時針側、REAR 為相反面，TOP/BOTTOM 為上下。側面序號與 `LaserTurretBlockEntity` 的 `inputFace` 對應後，原本左右方向相反。

## 修改內容

- `port/CargoMachineBlockEntity.java`：電力連接面改為朝向順時針側。
- `port/OxygenMachineBlockEntity.java`：五種氧氣機的電力連接面統一依原版取朝向順時針側；氧氣輸入／輸出仍使用電力面的相反側。朝向改變時使舊側向能力失效並重建，讓已查詢能力不會沿用舊映射。
- `port/LaserTurretBlockEntity.java`：交換 LEFT 與 RIGHT 對應的順／逆時針方向。

## 檢查與限制

- 以原版摘錄行號及移植版方向、能力建立／重建邏輯作靜態對照。
- 依任務要求，未執行指令、Gradle、編譯或測試。
- 未確認編譯結果及遊戲內行為；氧氣機轉向後側向能力的執行期表現仍待測試。
