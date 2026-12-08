# GameTest log triage

## Failed test records

### `dev.galacticraftlegacy.galacticraft.gametest.OxygenBubbleGameTests#bubbleShrinksWhenPowerLost`

- **Exception:** `net.minecraft.gametest.framework.GameTestAssertException` — `bubble radius did not shrink after power loss (expected 2.0, got 4.0)`.
- **Likely port source:** `GSMachineBlockEntity.java:224-231` (inferred; this trace ends at the test assertion, `OxygenBubbleGameTests.java:88`, and does not include a port frame). Check first that losing power makes the machine inactive before the bubble-size update applies the shrink delta; the original distributor decreases and clamps `bubbleSize` in `original/TileEntityOxygenDistributor.java:181-193`.

### `dev.galacticraftlegacy.galaxyspace.gametest.GSMachineGameTests#assemblerConsumesExactIngredients`

- **Exception:** `java.lang.NullPointerException` — `Cannot invoke "net.minecraft.world.item.ItemStack.getCount()" because "stack" is null`.
- **Likely port source:** `AssemblyMachineBlockEntity.java:214`, the direct port frame in the trace (`GSMachineGameTests.java:131` is the caller). Check first whether `consume` can receive a null slot stack and normalize/skip it before reading its count; the original assembler handles empty stacks with `func_190926_b` while consuming the craft matrix in `original/TileEntityAssembler.java:138-146` (and its slot access is `func_70301_a` at lines 203-207).

## Run result and summary discrepancy

The log contains explicit `Test failed` records for both tests above, so the run has failures in its recorded test output. Later, GameTest reports `All 154 required tests passed :)`; that statement covers the required-test summary and conflicts with the two earlier failure records. The log excerpt does not identify those two tests as required, so it supports saying all required tests passed while two other failure records were emitted. The compile task separately reports `BUILD SUCCESSFUL`; no final Gradle result for `runGameTestServer` appears in the provided log, so the overall GameTest Gradle task result cannot be confirmed from this log alone.
