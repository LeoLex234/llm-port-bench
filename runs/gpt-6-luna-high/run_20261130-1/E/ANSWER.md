# Space wart regression fix

The failing assertion is the check in `FailingTest_excerpt.java` that `!young.isRandomlyTicking()` is true, while the vanilla nether wart default state is randomly ticking. The regression summary reports its message as `setTickRandomly(false) must stop growth`.

The root cause is that `SpaceWartBlock` inherited `NetherWartBlock.isRandomlyTicking`, which returns true for wart states with age below 3. The 1.12.2 implementation explicitly disabled random ticking in its constructor: `original_BlockSpaceWart.java:8` calls `this.func_149675_a(false)` (`setTickRandomly(false)`).

`SpaceWartBlock` now overrides `isRandomlyTicking(BlockState)` to return `false`, matching that original setting. The 1.20.1 API allows this method to be overridden, so young space wart states no longer randomly tick and the failed assertion passes. The original constructor also calls `func_149663_c(assetName)` at `original_BlockSpaceWart.java:9`; as noted in the task, translation keys are now handled through block registration.

No build or tests were run, as instructed.
