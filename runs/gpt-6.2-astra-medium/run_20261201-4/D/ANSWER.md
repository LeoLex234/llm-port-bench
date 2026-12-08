原版 `original_TileEntityLaunchController.java` 第 399–402 行的 `byIndex()` 讀取方塊的 `FACING`，第 405–407 行的 `getElectricInputDirection()` 再以 `func_176746_e()` 將該方向順時針轉 90°，取得電力輸入面。
移植版的能源側面設定與 Forge 能源能力查詢都使用逆時針旋轉，因此接在輸入貼圖面的電纜查不到能源能力。
已將 `LaunchControllerBlockEntity.java` 第 64、244 行都改用 `getClockWise()`，使兩處依照原版規則選取同一個輸入面。
已靜態核對兩處修改，依題意未編譯、執行測試或啟動遊戲，實際充電行為尚未驗證。
