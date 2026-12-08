# 專案背景

本專案將 Minecraft 1.12.2 的 Galacticraft、GalaxySpace 模組移植到 1.20.1 Forge。
行為一律以原版程式碼為準，不能用「現代寫法比較合理」取代原版行為。
禁止放寬測試斷言。若題目允許修改測試，必須附上原版行號。

只能讀取、編輯或寫入本題的檔案。禁止執行指令、編譯或啟動遊戲。
請寫 `ANSWER.md`，包含原因與依據（原版檔名及行號）、修改內容、不確定之處。
原版副本、範例及測試供對照。標有 `原始行號 |` 的摘錄，請引用左欄行號。

# Task
`inventory.py` has bugs. `check.py` describes the required behaviour. Fix `inventory.py` (do not edit `check.py`)
until `python check.py` prints `ALL PASS`. (You cannot run commands; reason carefully about check.py.)


This synthetic warm-up uses `original_inventory_rules.txt` as the original behavior reference. `example_inventory.py` shows the port's `(name, count)` representation and Python sort-key convention. Cite the numbered rules in `ANSWER.md`.

Name/API mapping: the original contract's stack key is the Python dictionary key, the on-hand amount is its value, and the ranked rows use Python (name, count) pairs. This warm-up has no obfuscated symbols.
