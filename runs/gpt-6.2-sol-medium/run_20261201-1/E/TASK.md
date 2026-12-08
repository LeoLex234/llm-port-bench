# 專案背景

本專案將 Minecraft 1.12.2 的 Galacticraft、GalaxySpace 模組移植到 1.20.1 Forge。
行為一律以原版程式碼為準，不能用「現代寫法比較合理」取代原版行為。
禁止放寬測試斷言。若題目允許修改測試，必須附上原版行號。

只能讀取、編輯或寫入本題的檔案。禁止執行指令、編譯或啟動遊戲。
請寫 `ANSWER.md`，包含原因與依據（原版檔名及行號）、修改內容、不確定之處。
原版副本、範例及測試供對照。標有 `原始行號 |` 的摘錄，請引用左欄行號。

# Failing regression test

`regression-console.txt` is the console summary of a focused GameTest run of a Minecraft 1.20.1 Forge mod port.
One required test failed. `FailingTest_excerpt.java` contains that test method. `SpaceWartBlock.java` is the
block under test (port). `original_BlockSpaceWart.java` is the decompiled 1.12.2 original (obfuscated names:
`func_149675_a` = setTickRandomly).

Facts about vanilla 1.20.1: `NetherWartBlock.isRandomlyTicking(BlockState state)` returns `state.getValue(AGE) < 3`,
and `BlockBehaviour.isRandomlyTicking(BlockState)` can be overridden by subclasses.

Task:
1. Identify which assertion failed and why.
2. Fix `SpaceWartBlock.java` so the port matches the original and the test passes (do not change the test).
3. Write `ANSWER.md`: the failing assertion, the root cause, the original line that proves the intended behaviour,
   and why your fix is correct.


`example/LegacyTorchBlock.java` provides a completed 1.20.1 random-ticking override. Original `func_149663_c` is `setTranslationKey`, now handled through block registration. Cite the decompiled file supplied here.
