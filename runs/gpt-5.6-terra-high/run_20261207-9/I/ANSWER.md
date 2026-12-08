# 修正結果

已修正同維度的星圖目的地選擇。火箭由火星升空後選回火星時，不再在目的地已有專用進場載具的情況下提早保留原火箭；月球、火星、小行星、金星會走既有的目的地進場載具建立流程。沒有專用載具的目的地仍維持原本的火箭降落流程。

## 依據

- `original/WorldUtil.java:649–667` 是同維度玩家處理分支：關閉選擇畫面、重設選擇狀態，並以既有 `ridingRocket` 或目的地出生點決定放置位置。
- 原版目的地進場回呼分別位於 `original/TeleportTypeMoon.java:71`、`TeleportTypeMars.java:64`、`TeleportTypeAsteroids.java:260`、`TeleportTypeVenus.java:64`；它們分別建立月球登陸器、火星降落氣球、小行星進入艙與金星進入艙。移植版以 `LanderKind.forDestination` 表示這項選擇。

## 修改內容

- `port/RocketTravel.java:41–63`
  - 先判定是否同維度及目的地的 `LanderKind`。
  - 僅當同維度且目的地沒有專用載具時，才保留原本 `source.prepareArrival()` 的提早成功返回。
  - 同維度的專用載具目的地改走既有建立、傳送、上車與失敗回復流程。
  - `ForgeHooks.onTravelToDimension` 與目標世界 UUID 衝突檢查仍只在跨維度傳送時執行。
  - 同維度時不複用尚在世界註冊中的來源火箭 UUID，避免新進場載具加入世界時發生 UUID 衝突；失敗路徑仍可丟棄新載具並讓玩家回到原火箭。

## 檢查

- 已進行修改範圍的靜態檢查，確認同維度、專用載具、無專用載具與跨維度檢查的分支關係。
- 依題目限制，未執行 Gradle、編譯或任何測試。

## 不確定之處

未在遊戲執行期驗證各目的地實體的實際生成；這需要後續在允許測試的環境中以 GameTest 驗證。
