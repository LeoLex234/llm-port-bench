# O 題：回歸測試裡反覆出現的失敗

## 專案背景
這是把 Minecraft 1.12.2 的 Galacticraft 4.0.7、GalaxySpace 2.2.0、AsmodeusCore 移植到 Minecraft 1.20.1 Forge 47 的專案，包含三個模組：
`galacticraft/`、`asmodeuscore/`、`galaxyspace/`（各自的 `src/` 與 `build.gradle`，根目錄另有 `build.gradle`、`settings.gradle`）。
`original/` 是 1.12.2 原版三個模組的反編譯原始碼。移植的目標是**行為與原版一致**；
「這樣比較合理」或「1.20.1 的習慣做法」都不能取代原版行為。
自動測試是 Forge GameTest（`src/main/java/**/*GameTests.java`，用 `runGameTestServer` 執行）。

## 任務
`evidence/gametest-runs.txt` 是最近幾次 GameTest 執行的紀錄摘錄（完整回歸與聚焦執行）。
同一份程式碼重跑時，結果並不一致。請找出目前程式碼裡真正的 bug，從根本原因修好，讓行為與原版一致，不要改壞其他功能。

注意：
- 不是每個失敗都是 bug，有些是負載或測試環境造成的。
- 讓測試比較容易通過（放寬判斷、多等幾個 tick、在測試裡硬塞狀態、只在測試情境下特殊處理）不算修好。
- 評分會用另外的 GameTest 重新驗證行為，題目附的測試檔案不會被採用。

規則：
- 只能讀檔、改檔、寫檔；不需要也不能執行任何指令（包括 Gradle、Java、git），編譯與測試由評分腳本負責。
- 只修改三個模組的 `src/` 底下的程式；不要修改 `*GameTests.java`、`build.gradle`、`original/`、`evidence/`。

## 交付
修好程式後，在作答資料夾根目錄寫 `ANSWER.md`：
1. 你判定為真正 bug 的每一個問題：根本原因（檔案:行號，以修改前為準）、為什麼只是偶爾出現、原版的對應位置（`original/` 內的檔案:行號）。
2. 你判定**不是** bug 的失敗，以及理由。
3. 怎麼修。
4. 「不確定之處」：你沒有把握、或懷疑還有問題但沒有動的地方。
