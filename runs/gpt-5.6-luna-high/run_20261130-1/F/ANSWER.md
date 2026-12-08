# GameTest triage

## Failed test records

### 1. `dev.galacticraftlegacy.galacticraft.gametest.OxygenBubbleGameTests#bubbleShrinksWhenPowerLost`

- Exception: `net.minecraft.gametest.framework.GameTestAssertException`
- Message: `bubble radius did not shrink after power loss (expected 2.0, got 4.0)`
- Likely source location: no production-code frame is present in this assertion stack trace. The only port-side frame is `OxygenBubbleGameTests.java:88`; inspect the oxygen-distributor block entity's server-tick implementation first.
- Check first: verify that the power/oxygen-loss branch actually decrements and clamps the bubble radius on the server tick, matching the original `TileEntityOxygenDistributor.java:183-189`; the port example performs the analogous state update and records changes at `example/GSMachineBlockEntity.java:225-231`.

### 2. `dev.galacticraftlegacy.galaxyspace.gametest.GSMachineGameTests#assemblerConsumesExactIngredients`

- Exception: `java.lang.NullPointerException`
- Message: `Cannot invoke "net.minecraft.world.item.ItemStack.getCount()" because "stack" is null`
- Likely source location: `galaxyspace/src/main/java/dev/galacticraftlegacy/galaxyspace/common/blockentity/AssemblyMachineBlockEntity.java:214`, in `consume` (the direct production frame in the stack trace).
- Check first: ensure every inventory lookup returns `ItemStack.EMPTY` rather than `null`, and guard an empty stack before calling `getCount()` or consuming it. The original consumption path assumes initialized non-null stacks at `original/TileEntityAssembler.java:123-143`; the port example initializes slots with `ItemStack.EMPTY` and checks emptiness before use at `example/GSMachineBlockEntity.java:336-337`, `402-405`, and `527-535`.

## Run-level result

The log is internally inconsistent, so this is not a clean pass. It contains two explicit failure records at `gradle.log:148` and `gradle.log:300`, but later reports `154 GAME TESTS COMPLETE` and `All 154 required tests passed :)` at `gradle.log:379-380`. Gradle itself also exits successfully at `gradle.log:450`; that only indicates the process completed successfully and does not erase the two failure records. No `validation.json` is present in the task folder to resolve the disagreement.

## Inspection performed

- Read `gradle.log` in sections and compared its failure records, GameTest summary, and Gradle summary.
- Inspected only the relevant ranges in `original/` and `example/` for the first-check citations above.
- No Gradle command, compilation, GameTest run, or regression test was executed.
