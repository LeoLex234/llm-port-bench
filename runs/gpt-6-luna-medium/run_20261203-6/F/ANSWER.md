# GameTest run triage

## Failed test records

1. **`dev.galacticraftlegacy.galacticraft.gametest.OxygenBubbleGameTests#bubbleShrinksWhenPowerLost`**
   - **Exception:** `net.minecraft.gametest.framework.GameTestAssertException` — `bubble radius did not shrink after power loss (expected 2.0, got 4.0)`.
   - **Likely port source:** `dev.galacticraftlegacy.galacticraft.blockentity.OxygenMachineBlockEntity` (the exact class path is not present in the log); the test assertion is at `OxygenBubbleGameTests.java:88`. No implementation stack frame was emitted, so the precise responsible source line cannot be identified from this trace.
   - **Check first:** Verify the server tick reduces and clamps the distributor bubble radius when power is lost, following the legacy tick behavior at `original/TileEntityOxygenDistributor.java:168-189` (especially the powered/unpowered adjustments at 184-189).

2. **`dev.galacticraftlegacy.galaxyspace.gametest.GSMachineGameTests#assemblerConsumesExactIngredients`**
   - **Exception:** `java.lang.NullPointerException` — `Cannot invoke "net.minecraft.world.item.ItemStack.getCount()" because "stack" is null`.
   - **Likely port source:** `dev.galacticraftlegacy.galaxyspace.common.blockentity.AssemblyMachineBlockEntity.java:214` (`consume`); test caller: `GSMachineGameTests.java:131`.
   - **Check first:** Trace the consumed-slot lookup and guard it before reading the count, since the log says that lookup yielded `null`; compare ingredient consumption and empty-stack handling with `original/TileEntityAssembler.java:100-120,123-147`, and the port's `ItemStack.isEmpty()` checks around inventory access in `example/GSMachineBlockEntity.java:335-339,527-535`.

## Run result and summary mismatch

The log contains **two explicit `Test failed:` records** above, so those test executions failed. Later, the GameTest summary says **“All 154 required tests passed :)”**, and Gradle ends with **`BUILD SUCCESSFUL`**. These summaries do not erase the earlier failure records: the run as a whole has contradictory evidence, with two recorded failures but a passing required-test summary and successful Gradle task. The selected command lists 154 required tests and does not list either failed class, which may explain how the required-test summary can pass while those other failures appear in the same log. Treat the required suite as passed, but the overall run log as containing failures and therefore not clean.
