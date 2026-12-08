# GameTest log triage

## Failed tests

### `dev.galacticraftlegacy.galacticraft.gametest.OxygenBubbleGameTests#bubbleShrinksWhenPowerLost`

- **Exception:** `net.minecraft.gametest.framework.GameTestAssertException: bubble radius did not shrink after power loss (expected 2.0, got 4.0)`
- **Most relevant port location from the stack trace:** `OxygenBubbleGameTests.java:88`. This is the assertion site; the recorded stack trace contains no production-code frame, so it does not support naming a production file/line more precisely.
- **Check first:** Trace the oxygen distributor block entity's server-tick power-loss branch and verify that it decreases and clamps the authoritative/synchronised bubble radius every tick; the original increases by `0.01F` only while powered with sufficient oxygen, otherwise decreases by `0.1F`, then clamps to `0.0F..10.0F` (`original/TileEntityOxygenDistributor.java:183-189`).

### `dev.galacticraftlegacy.galaxyspace.gametest.GSMachineGameTests#assemblerConsumesExactIngredients`

- **Exception:** `java.lang.NullPointerException: Cannot invoke "net.minecraft.world.item.ItemStack.getCount()" because "stack" is null`
- **Most likely responsible port location from the stack trace:** `dev/galacticraftlegacy/galaxyspace/common/blockentity/AssemblyMachineBlockEntity.java:214`, in `consume`; the following frame is the test at `GSMachineGameTests.java:131`.
- **Check first:** Check that every empty assembler/crafting slot is represented and returned as `ItemStack.EMPTY`, never `null`, before `consume` calls `getCount()`; the original consumes one item from each non-bucket matrix slot (`original/TileEntityAssembler.java:139-142`) and its removal path returns the empty-stack sentinel for an empty normal slot (`original/TileEntityAssembler.java:211-234`).

## Overall verdict and summary mismatch

Treat the test result as **failed/internally inconsistent**, not as a clean pass: the log contains two explicit `GameTestHelper` `Test failed:` records (log lines 148-151 and 300-303). In contrast, the later GameTest summary says all 154 required tests passed (lines 379-381), and Gradle reports `BUILD SUCCESSFUL` (line 450). Gradle therefore successfully completed the run task, but that process-level status does not erase the two failure records.

There is an additional provenance mismatch: the `-PgameTestClasses` command at line 72 does not list either `OxygenBubbleGameTests` or `GSMachineGameTests`, and both failure blocks are embedded out of chronological order relative to their surrounding log lines. The log supports the exception details above, but it does not support reconciling those two records with the selected 154-test summary. The run/report should be regenerated or checked for merged/stale log content before using the 154/154 claim as release evidence.
