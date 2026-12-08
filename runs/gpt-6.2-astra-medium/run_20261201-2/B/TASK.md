# 專案背景

本專案將 Minecraft 1.12.2 的 Galacticraft、GalaxySpace 模組移植到 1.20.1 Forge。
行為一律以原版程式碼為準，不能用「現代寫法比較合理」取代原版行為。
禁止放寬測試斷言。若題目允許修改測試，必須附上原版行號。

只能讀取、編輯或寫入本題的檔案。禁止執行指令、編譯或啟動遊戲。
請寫 `ANSWER.md`，包含原因與依據（原版檔名及行號）、修改內容、不確定之處。
原版副本、範例及測試供對照。標有 `原始行號 |` 的摘錄，請引用左欄行號。

# Task
`zh_tw.json` is a Traditional Chinese language file for a Minecraft mod. Compared with `en_us.json` (which has the
complete key set), some keys are missing from `zh_tw.json` and some values were corrupted into `????`.
`original_zh_tw.lang` is the original mod's Traditional Chinese file (format `key=value`); use its exact text.
Fix `zh_tw.json` so it has exactly the same keys as `en_us.json`, with every value taken from the original file.
Keep valid JSON (UTF-8). Then list in `ANSWER.md` which keys you added and which you repaired.


Name/API mapping: original `key=value` maps to JSON `"key": "value"` with the identical key in this exercise. `en_us.json` supplies the key set, and intact entries in `zh_tw.json` show how to carry text across.
