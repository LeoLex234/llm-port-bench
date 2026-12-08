# GameTest failure triage

The Gradle GameTest task succeeded and Forge reported that all 154 required tests passed. The log also contains two explicit test failures. The overall validation verdict is inconclusive because the log does not reconcile those failures with the reported suite result.

## `dev.galacticraftlegacy.galacticraft.gametest.OxygenBubbleGameTests#bubbleShrinksWhenPowerLost`

- **Exception** `net.minecraft.gametest.framework.GameTestAssertException: bubble radius did not shrink after power loss (expected 2.0, got 4.0)`
- **Port location** `OxygenBubbleGameTests.java:88` is the assertion and the only port frame in the trace. The production code to inspect is the distributor branch of `OxygenMachineBlockEntity.serverTick`. The trace gives no production line number. [Failure record](gradle.log#L148) · [Example server tick call](example/OxygenSurvivalFixGameTests.java#L110)
- **First check** Verify that the fixture actually exhausts the distributor's stored energy, runs enough server ticks before sampling, and exercises the original post-update shrink branch, which subtracts `0.1F` per tick and clamps the radius to `0.0F`–`10.0F`. [Original `TileEntityOxygenDistributor.java`, lines 181–189](original/TileEntityOxygenDistributor.java#L23)

## `dev.galacticraftlegacy.galaxyspace.gametest.GSMachineGameTests#assemblerConsumesExactIngredients`

- **Exception** `java.lang.NullPointerException: Cannot invoke "net.minecraft.world.item.ItemStack.getCount()" because "stack" is null`
- **Port location** `AssemblyMachineBlockEntity.java:214` in `consume` dereferences the null stack. The test calls it from `GSMachineGameTests.java:131`. The trace does not identify the slot or where the null originated. [Failure record](gradle.log#L300)
- **First check** Trace the slot lookup that supplies `stack` to `consume` and verify the crafting-matrix offset, the `ItemStack.EMPTY` representation and `isEmpty()` check, and the original one-item decrement per ordinary matrix slot with the special container replacement preserved. [Original `TileEntityAssembler.java`, lines 138–143](original/TileEntityAssembler.java#L60) · [Original lines 154, 204–207 and 219–234](original/TileEntityAssembler.java#L126) · [Example inventory initialization](example/GSMachineBlockEntity.java#L76)

## How the records and summaries line up

- The oxygen test logged an assertion failure with a radius of `4.0`, and the assembler test logged an exception before its consumption check could finish. The log gives no later result or retry for either test. Both failure records appear before the server startup line in file order even though their timestamps follow startup. Neither class appears in the `-PgameTestClasses` argument, and the log does not establish whether either test was counted among the 154 required tests. [Launch arguments](gradle.log#L72) · [Oxygen failure](gradle.log#L148) · [Assembler failure and server startup](gradle.log#L300)
- Forge reports `154 GAME TESTS COMPLETE` and `All 154 required tests passed :)` at lines 379–380. Gradle reports `BUILD SUCCESSFUL in 2m 34s` at line 450 for `runGameTestServer`. The earlier `BUILD SUCCESSFUL in 42s` at line 70 belongs to `:galaxyspace:classes`. The totals support a successful task and a reported required-suite pass. They leave both named failures unresolved. [Classes result](gradle.log#L70) · [Forge summary](gradle.log#L379) · [GameTest Gradle result](gradle.log#L450)
- The `server.properties` load error occurred during startup and the server continued into GameTest. It has no associated test ID. [Startup error](gradle.log#L212) · [Test run begins](gradle.log#L310)

## Files and checks

`ANSWER.md` is the sole change. I reviewed the supplied console log in sections, cross-checked the failure records against the launch arguments and both summaries, and compared the first checks with the original excerpts and port examples. No Gradle task, compilation, or test was run. The cause of the oxygen assertion and the source of the assembler's null stack remain unverified.
