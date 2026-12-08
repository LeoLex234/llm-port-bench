# Regression failure: Space Wart random ticking

## Failing assertion

The failed assertion is the `h.assertTrue` check in `FailingTest_excerpt.java` that requires `!young.isRandomlyTicking()` while the vanilla Nether Wart default state is randomly ticking. The console names its failure message as `setTickRandomly(false) must stop growth`.

## Root cause

`SpaceWartBlock` extended `NetherWartBlock` without overriding random-ticking behavior. In Minecraft 1.20.1, Nether Wart returns true from `isRandomlyTicking` whenever AGE is less than 3, which includes the default young state. The original Space Wart explicitly disabled random ticking, so the inherited 1.20.1 behavior did not preserve the old block's behavior.

## Original behavior evidence

`original_BlockSpaceWart.java:8` calls `this.func_149675_a(false);`. As noted in the task, `func_149675_a` is the decompiled name for `setTickRandomly`; this proves the original block disables random ticking.

## Fix

`SpaceWartBlock` now overrides `isRandomlyTicking(BlockState state)` to return `false` for every age. This matches the original `setTickRandomly(false)` setting and ensures a young Space Wart does not grow from random ticks. The vanilla `Blocks.NETHER_WART` remains unchanged and retains its normal age-based random ticking, so the test's comparison still holds.

## Checks

Reviewed the focused failure summary, test excerpt, port, legacy override example, and the relevant decompiled original line. Per task instructions, no Gradle, compilation, or tests were run.
