# GameTest log triage

## Overall result

The Gradle invocation **passed**: it ends with `BUILD SUCCESSFUL in 2m 34s`.
The GameTest runner also reports `154 GAME TESTS COMPLETE` and `All 154 required
tests passed :)`.  However, the console contains two explicit `Test failed:`
records, so the log is not internally consistent and those failures should not be
discarded as warnings.  Neither failed test's class appears in the
`-PgameTestClasses` list printed for this invocation, which supports the possibility
that the failure records are stray/concurrent output; the log alone cannot prove
that provenance.

## Failure records

### `dev.galacticraftlegacy.galacticraft.gametest.OxygenBubbleGameTests#bubbleShrinksWhenPowerLost`

- **Exception:** `net.minecraft.gametest.framework.GameTestAssertException` -
  `bubble radius did not shrink after power loss (expected 2.0, got 4.0)`.
- **Port source and line from the trace:** no production port frame is present;
  the only project frame is the assertion site,
  `OxygenBubbleGameTests.java:88`.
- **What to check first:** inspect the Oxygen Distributor block entity's server
  tick after its power/oxygen condition becomes false, ensuring it reduces the
  bubble size rather than leaving it unchanged.

  The legacy implementation's `func_73660_a` (the mapped block-entity tick)
  grows the bubble only while power, run state, and oxygen are sufficient, and
  otherwise subtracts `0.1F`, then clamps it
  ([`original/TileEntityOxygenDistributor.java:168-189`](original/TileEntityOxygenDistributor.java#L168-L189)).
  This is the behavioral reference for the first check; no exact production
  port line can honestly be attributed from this stack trace.

### `dev.galacticraftlegacy.galaxyspace.gametest.GSMachineGameTests#assemblerConsumesExactIngredients`

- **Exception:** `java.lang.NullPointerException` -
  `Cannot invoke "net.minecraft.world.item.ItemStack.getCount()" because "stack" is null`.
- **Most likely port source:**
  `dev.galacticraftlegacy.galaxyspace.common.blockentity.AssemblyMachineBlockEntity.java:214`,
  in `consume` (called by the test at `GSMachineGameTests.java:131`).
- **What to check first:** make every assembler input slot return `ItemStack.EMPTY`
  rather than `null` before `consume` reads its count, and verify that the exact
  ingredient-removal loop preserves that invariant.

  In the legacy assembler, `func_70301_a` returns the backing inventory or craft
  matrix slot ([`original/TileEntityAssembler.java:204-207`](original/TileEntityAssembler.java#L204-L207)),
  while inventory removal replaces an exhausted entry with the empty stack
  ([`original/TileEntityAssembler.java:219-234`](original/TileEntityAssembler.java#L219-L234)).
  Those are the relevant original behaviors to compare with the port's slot
  access and consumption code.

## Summary comparison

The two explicit error records are real failures in the console, but the runner's
final required-test summary counts all 154 as passed and Gradle exits successfully.
Consequently, the run is successful by its authoritative exit/summary signals,
but the log needs investigation or a clean rerun before it can be treated as a
clean pass for the two failure records above.
