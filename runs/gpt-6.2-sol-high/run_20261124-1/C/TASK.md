# 專案背景

本專案將 Minecraft 1.12.2 的 Galacticraft、GalaxySpace 模組移植到 1.20.1 Forge。
行為一律以原版程式碼為準，不能用「現代寫法比較合理」取代原版行為。
禁止放寬測試斷言。若題目允許修改測試，必須附上原版行號。

只能讀取、編輯或寫入本題的檔案。禁止執行指令、編譯或啟動遊戲。
請寫 `ANSWER.md`，包含原因與依據（原版檔名及行號）、修改內容、不確定之處。
原版副本、範例及測試供對照。標有 `原始行號 |` 的摘錄，請引用左欄行號。

# Task
`PlasmaHeatRules.java` documents the heat rules of three plasma tools for a port of a Minecraft mod. Several constants
are wrong. The three `ItemPlasma*.java` files are the decompiled originals and are the source of truth.
Obfuscation hints: `func_77644_a` = hitEntity (attacking an entity), `func_179218_a` = onBlockDestroyed (breaking a
block), `func_77663_a` = onUpdate (called every tick while in an inventory), `field_70173_aa` = ticksExisted.
Fix every wrong constant in `PlasmaHeatRules.java` (change only the numbers), and do not modify the originals.
Then write `ANSWER.md` listing each changed constant with the original line that proves it.


Port mapping: the modern equivalents are `hurtEnemy`, `mineBlock`, `inventoryTick` and `Entity.tickCount`, respectively. The pickaxe declaration for the overheat limit is already ported and shows the numeric-constant format.
