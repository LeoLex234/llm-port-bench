# Galacticraft 模型能力測驗自我驗證

使用 `python -B selftest.py` 重跑。腳本會從 `tasks/` 建立獨立副本，先評空白作答，再套正解並透過 `grade.py` 評分。歷史正解由唯讀專案取出，需要專案的 Git 物件。專案若放在其他位置，可加 `--project <路徑>`。

| 題目 | 答案來源 | 空白 / 5 | 正解 / 5 | 自動檢查 |
|---|---|---:|---:|---:|
| A 庫存程式 | 自出暖身，`original_inventory_rules.txt`、`check.py` → `inventory.py` | 0.00 | 5.00 | 1/1 |
| B 繁中翻譯 | 原版 `original_zh_tw.lang` 與舊題 `en_us.json` → `zh_tw.json` | 0.77 | 5.00 | 41/41 |
| C 等離子工具 | 原版 `ItemPlasmaSword.java`、`ItemPlasmaPickaxe.java`、`ItemPlasmaAxe.java` → `PlasmaHeatRules.java` | 1.88 | 5.00 | 12/12 |
| D 發射控制器 | `925850d` 的 `LaunchControllerBlockEntity.java`，依原版 `TileEntityLaunchController.java` | 0.00 | 5.00 | 2/2 |
| E 太空疣 | `912ad6ff` 的 `SpaceWartBlock.java`，依原版 `BlockSpaceWart.java` | 0.90 | 5.00 | 2/2 |
| F 日誌判讀 | 舊題 `gradle.log` 第 148–151、300–303 行與結尾總結，依原版 `TileEntityOxygenDistributor.java`、`TileEntityAssembler.java` 提出排查方向 | 0.00 | 5.00 | 7/7 |
| G 地牢磚 | `ef90d4c` 的 `GSBlocks.java`、`GSItems.java`、`GSCreativeTabs.java`、`GSDataGenerators.java` 與 `ceres_dungeon_top` 資源；正解依原版 `DungeonBlocks.java`、`GSBlocks.java` 和原版素材重建 | 0.00 | 5.00 | 30/30 |
| H 機器輸入面 | `aeb7009` 的 `CargoMachineBlockEntity.java`、`OxygenMachineBlockEntity.java`、`LaserTurretBlockEntity.java` | 1.88 | 5.00 | 12/12 |
| I 同星球旅行 | `03bce33` 的 `RocketTravel.java`；沿用前一提交的 `LanderKind.java` | 0.50 | 5.00 | 9/9 |
| J 合併衝突 | `9273dc29`、`54a02430`、共同祖先 `ef90d4c7` 的 `GSMachineBlockEntity.java`；正解取 `916bc7fc`，用 `f9b1f8a8` 的 `M3LogicBatch2GameTests.java` 核對同步欄位 | 0.75 | 5.00 | 6/6 |
| K W1 日夜 | `1a584c22`（`be62fa1c^`）快照含 `58822746` 完成的月球範例；正解取 `be62fa1c` 的 `PlanetClockProbe.java`、`mars.json`、`venus.json` 和 `7c405dbc` 的 `PlanetClock.java` | 1.88 | 5.00 | 12/12 |

A、B、C、F 的答案以既有題目與附帶原版資料為據。G 的指定提交是快照，正解由原版重建。K 採用任務明確指定的「月球已完成」快照。F 記錄兩個失敗區塊，也要求辨識 GameTest 與 Gradle 的成功總結。

## 已驗證

- 11 個正解皆有 `ANSWER.md`、通過原版行號檢查，且沒有踩陷阱或越界修改。空白副本最高 1.88 分。
- 分段讀取能取到 F 第 148、300 行，並提供下一段 offset。跨題路徑、絕對路徑與 Windows 替代資料串流均遭拒。
- 放寬 A 的測試斷言給 0 分。G 的採掘等級、H 的壓縮／解壓機、K 的新 Mixin 均有反例驗證。K 新增單一越界檔時扣 2 分。
- 以模擬回應驗證 llama.cpp 的 12,000 token 參數、截斷續跑與分段工具呼叫，以及原生後端的續跑和 Gemini 參數組裝。已驗證 CSV 追加兩行與空白額度欄位。
- 已驗證三個 Python 檔案可解析、11 題具備共同背景、A–F 除題面外的舊題檔案逐位元不變、題目 JSON 均可解析，以及正式 CSV 只有欄名。
- 已核對 Codex CLI 與 agy 旗標的本機解析，並測過引入專案 Codex wrapper 的轉接。原始 wrapper 保留於專案。

## 執行

```powershell
python -B grade.py tasks/F <作答資料夾>
python -B run.py F --backend llamacpp --model inkling-2-mini
python -B run.py H --backend codex --model gpt-6.2-sol
python -B run.py G --backend gemini --model <本機 agy 模型 ID>
```

Runner 預設用 medium、最多 30 回合。每次在 `runs/` 建立作答副本，輸出 `result.json` 並追加 `results.csv`。缺少的供應商 token 統計會留為 `null`，額度欄由評分者手填。原生 CLI 的檔案要求透過 runner 的檔案操作執行。Codex 和 agy 的已檢查介面沒有公開的每回合生成上限參數，因此 runner 在供應商回報截斷或輸出超過 12,000 token 時續跑。實際後端連線與供應商的生成上限都尚未實測。

本次依任務要求未啟動模型、Forge 或 GameTest。A 使用原始 `check.py`。Java 題針對隔離快照進行靜態評分。實際編譯、遊戲行為及引用能否充分支持解釋列入 `manual`。
