# llm-port-bench

以一個真實的 Minecraft 模組移植專案（Galacticraft／GalaxySpace／AsmodeusCore，從 1.12.2 移植到 1.20.1 Forge）出題的程式代理（coding agent）測驗。15 題（A～O），測試期間 2026-11-24～2026-12-08，涵蓋 OpenAI Codex 各代、Anthropic Claude、Google Gemini、xAI Grok 與本地模型（Qwen4、Inkling）。

## 題目分層

| 層級 | 題目 | 內容 | 滿分 |
|---|---|---|---:|
| 基礎 | A～F | 照原版規則小改、翻譯對照、常數核對、能力介面、找 bug、長日誌找失敗（F） | 60 |
| 實作 | G～K | 新增方塊、機器邏輯、傳送規則、配方衝突、星球環境還原 | 50 |
| 隱藏測試小題 | L～N | 抽出的獨立小專案（約 1,900 行）：植入 bug 找根因、偶發錯誤、生物 AI 鎖定規則 | 30 |
| 魔王題 | O | 整個移植專案（約 2,700 個檔、36 萬行）：從回歸測試反覆出現的失敗找出真正 bug 並修好 | 30 |

共 170 分。題目在 [tasks/](tasks/)，每題的 `TASK.md` 是給模型的完整題目。

## 結果

完整總表（分層總覽、逐題分數、模型備註）：[results/總評分表_完整.md](results/總評分表_完整.md)

實驗報告與結論：[results/reports/](results/reports/README.md)

評分重點：
- **正確度**：依各題隱藏測試與檢核點給分（見 [grading/](grading/)）。
- **陷阱**：題目刻意埋的誤導（例如日誌最後印著全部通過，其實中間有失敗）。
- **範圍紀律**：有沒有改到題目不允許的檔案、有沒有放寬測試。
- 另記錄 token（讀入／快取／輸出／推理）、回合數與耗時。

## 資料夾

- `tasks/<題>/`：題目、證據檔、少量原版節錄（見下方「未公開的內容」）。
- `grading/`：評分腳本 `grade.py`、`grade_v2.py`，執行器 `run.py`，重評 `regrade_all.py`，總表產生器 `make_full_table.py`。
- `results/`：總評分表與重評資料；`results/reports/` 是各次實驗的報告與結論。
- `runs/<模型標籤>/run_<日期>-<序號>/<題>/`：每次作答的完整紀錄，含 `ANSWER.md`、代理對話紀錄（`agent/`）、`grade.json`、`usage.json`；`runs/<模型標籤>/評分表_*.md` 是每次執行的評分表。O 題等含整份專案的作答只附 `changes.diff`（模型對專案原始碼的改動）。

重跑方式（需自行準備各家 CLI 與題目所需的原版檔案）：

```
cd grading
python run.py --backend <codex|claude|gemini|grok|llamacpp> --model <模型> --model-label <標籤> --effort high <題目代號>
```

其餘參數見 `run.py` 的 `--help`。

## 未公開的內容與原因

1. **O 題的三個原版模組完整反編譯原始碼**（Galacticraft 4.0.7、GalaxySpace 2.2.0、AsmodeusCore 1.0.5，約 4,300 個檔）：GalaxySpace 與 AsmodeusCore 不是開源授權，Galacticraft 原版授權也限制再散布，整套反編譯碼不適合公開。需要重跑 O 題的人請自行從原作者發布的 1.12.2 版本反編譯，放到 `tasks/O/original/`。
2. **G 題的原版模型與貼圖**：屬於原作者的美術素材，同樣不散布；題目與各模型作答中 `port/textures/` 下的 GalaxySpace 貼圖（.png）也已移除。
3. **O 題使用的移植專案原始碼**：作者的私人專案，未公開。因此 O 題只附題目與證據日誌，各模型的 O 題作答只附改動差異（`changes.diff`）、評分與紀錄，不附整份專案；作答資料夾內的原版副本（`original/`）也一律不附。
4. **F～K 題保留的原版內容**：只留下說明題目與評分所需的少量原版類別與題面節錄（標示「原始行號」的片段），作為研究與評論用途的最小引用。
5. **個人資訊與憑證**：檔案中的個人路徑已換成 `<HOME>`、`<WORKSPACE>`、`<ARCHIVE>`，並掃描過電子郵件與各類金鑰，命中處換成 `<REDACTED>`，清單見 [PRIVACY_CHECK.md](PRIVACY_CHECK.md)。超過 20 MB 的單一檔案略過，見 [runs/SKIPPED.md](runs/SKIPPED.md)。
6. **評分腳本已公開**：裡面含隱藏測試與標準答案。公開後這套題目可能被之後的模型學到，比較分數請以 2026-12 之前的結果為準。

## 授權

本儲存庫中為這份測驗所寫的檔案（題目說明、評分腳本、彙整表格）採 MIT 授權，見 [LICENSE](LICENSE)。題目中引用的原版節錄與模型作答內容的權利屬於各自的權利人。
