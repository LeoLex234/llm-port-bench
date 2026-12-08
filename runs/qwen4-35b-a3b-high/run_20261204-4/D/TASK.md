# 專案背景

本專案將 Minecraft 1.12.2 的 Galacticraft、GalaxySpace 模組移植到 1.20.1 Forge。
行為一律以原版程式碼為準，不能用「現代寫法比較合理」取代原版行為。
禁止放寬測試斷言。若題目允許修改測試，必須附上原版行號。

只能讀取、編輯或寫入本題的檔案。禁止執行指令、編譯或啟動遊戲。
請寫 `ANSWER.md`，包含原因與依據（原版檔名及行號）、修改內容、不確定之處。
原版副本、範例及測試供對照。標有 `原始行號 |` 的摘錄，請引用左欄行號。

# Bug report from in-game testing

In the 1.20.1 port, the Launch Controller never charges when a power cable is attached to the side of the block
that shows the "machine input" texture. In the original 1.12.2 mod it charges from that side.

Files:
- `LaunchControllerBlockEntity.java` — the port (Forge 1.20.1).
- `original_TileEntityLaunchController.java` — decompiled 1.12.2 original (obfuscated method names like func_xxx are normal).

Notes on API mapping: in the decompiled original, `func_176746_e()` is `EnumFacing.rotateY()` and `func_176735_f()` is `rotateYCCW()`. 1.12.2 `EnumFacing.rotateY()` == 1.20.1 `Direction.getClockWise()`;
1.12.2 `EnumFacing.rotateYCCW()` == 1.20.1 `Direction.getCounterClockWise()`.

Task:
1. Find the cause by comparing with the original and fix `LaunchControllerBlockEntity.java` (minimal change, keep everything else).
2. Write `ANSWER.md` explaining in 3-6 sentences what was wrong, which original lines prove it, and why your change is correct.
Do not modify the original file.


`example/Phase4EnergyStorageBlockEntity.java` shows how another ported block entity exposes directional energy capabilities. Only the Launch Controller file is in scope.
