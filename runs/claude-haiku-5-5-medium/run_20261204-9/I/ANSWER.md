# 星圖選回目前的星球 — 答案

## 原因與依據

問題出在 `port/RocketTravel.java` 的同維度分支。原版同維度選擇時，乘員不會留在火箭上：

- `WorldUtil.java:651–671`（原始行號，同維度分支）：
  - `653`：`player.func_71053_j()`（closeScreen）關閉星圖介面。
  - `655`：`setUsingPlanetSelectionGui(false)`。
  - `656–660`：有 `ridingRocket` 時，目標位置取火箭位置。
  - `662`：`forceMoveEntityToPos(...)` 移動玩家。
- `WorldUtil.java:675–682`：`ridingRocket != null` 時一律收起降落傘（`setUsingParachute(false)`）。
- `WorldUtil.java:710–717`：有 `ridingRocket` 時重新加入火箭（`func_72838_d`），並以 `entity.func_184220_m(ridingRocket)`（`stopRiding`）讓乘員下車。這段不分同維度與跨維度，同維度也會執行。
- `WorldUtil.java:751`：`type.onSpaceDimensionChanged(worldNew, player, ridingRocket != null)`，同維度時參數為 `true`。
- `TeleportTypeMars.java:65`、`TeleportTypeMoon.java:73`、`TeleportTypeAsteroids.java:261`、`TeleportTypeVenus.java:65`：四者都寫 `if (!ridingAutoRocket && ...)`。因此同維度（`ridingAutoRocket == true`）不會生成火星氣球、月球登陸器、小行星或金星進場艙。`ITeleportType.java:20` 為介面宣告。

移植版原本的寫法是 `if (target == source.level()) { source.prepareArrival(landing); return SUCCESS; }`。這裡沒有關閉星圖介面，也沒有讓乘員下車，所以玩家抵達時仍坐在火箭上。這個分支本身跳過進場載具的判斷是正確的，要修的是乘員與介面的處理。

Moon、Mars、Asteroids、Venus 四者的 `LanderKind` 對應與高度（`LanderKind.java`：900 / 900 / 310 / 900）與原版一致，同維度分支在建立載具之前就返回，不受影響。沒有專用載具的目的地走同一條火箭路徑，同維度時也不會建立載具。

## 修改內容

只修改 `port/RocketTravel.java`，同維度分支改為：

```java
if (target == source.level()) {
    pilot.closeContainer();                 // WorldUtil:653 closeScreen
    source.prepareArrival(landing);
    pilot.stopRiding();                     // WorldUtil:717 dismount
    pilot.fallDistance = 0.0F;
    pilot.setDeltaMovement(Vec3.ZERO);
    dev.galacticraftlegacy.galacticraft.survival.ParachuteDeployment.onArrival(pilot, true); // WorldUtil:675-682
    return Result.SUCCESS;
}
```

- 未改動：跨維度流程、`findLanding` 失敗回傳（`NO_LANDING_SITE`，乘員仍在火箭上）、`transferToStation`、回滾邏輯，以及 `LanderKind` 與測試檔。
- 沒有修改或放寬任何測試斷言。

## 不確定之處

- `TieredRocketEntity.prepareArrival`、`ParachuteDeployment.onArrival` 與 `closeContainer` 的實作不在本題資料夾內，無法核對。這裡假設 `prepareArrival` 只設定火箭的降落目標，不會移動乘員。
- 乘員在 `stopRiding()` 後留在火箭目前的位置，沒有另外傳送到降落點。原版 `WorldUtil:656–662` 也是把玩家放在火箭位置，但原版的降落過程在火箭實體內處理，這裡無法確認移植版的降落是否會讓乘員墜落。
- `closeContainer()` 是依 `WorldUtil:653` 加入的。跨維度分支沒有呼叫它，這與原版跨維度路徑（`WorldUtil:597–617`）是否一致，我沒有另外調整，以免超出題目範圍。
- 依規定沒有執行 gradle、編譯或測試，所有結論都是讀檔比對得出，未經實際驗證。
