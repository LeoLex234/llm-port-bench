# ANSWER: spaceWartNeverGrowsAndDropsNetherWart

## 1. Failing assertion

`FailingTest_excerpt.java:18-19`:

```java
h.assertTrue(!young.isRandomlyTicking() && Blocks.NETHER_WART.defaultBlockState().isRandomlyTicking(),
    "setTickRandomly(false) must stop growth");
```

`regression-console.txt:3` reports `GameTestAssertException: setTickRandomly(false) must stop growth`. The run is 11 passed / 1 failed out of 12.

## 2. Root cause

`SpaceWartBlock` extends `NetherWartBlock` and only calls `super(properties)`. It inherits `NetherWartBlock.isRandomlyTicking(BlockState)`, which returns `state.getValue(AGE) < 3` (per the task notes). The space wart's default state has AGE = 0, so the inherited method returns `true`. The wart is therefore randomly ticked and grows, and the test's `!young.isRandomlyTicking()` check fails.

The original 1.12.2 class disables random ticking in its constructor:

- `original_BlockSpaceWart.java:8`: `this.func_149675_a(false);` (`func_149675_a` = `setTickRandomly`)

The port dropped this line, so the randomly-ticking behaviour of nether wart leaked into the space wart.

## 3. Fix

`SpaceWartBlock.java` now overrides `isRandomlyTicking` to return `false` unconditionally:

```java
// BlockSpaceWart.java:8 setTickRandomly(false): the wart never grows, so it must never be randomly ticked.
@Override public boolean isRandomlyTicking(BlockState state) { return false; }
```

The override follows the same pattern as `example/LegacyTorchBlock.java:105`, which overrides `isRandomlyTicking(BlockState)` to match the original `setTickRandomly` behaviour.

Why this is correct:
- `young.isRandomlyTicking()` now returns `false`, so assertion line 18's first clause passes.
- Assertion line 18's second clause, `Blocks.NETHER_WART` still randomly ticks, is unaffected because the override is on `SpaceWartBlock` only.
- Growth is handled in `NetherWartBlock.randomTick`, which is only invoked for randomly-ticking blocks, so the wart no longer grows. The override does not change any other behaviour: placement (soul sand only, lines 22-25), no item, instant break, drops (lines 26-33), and `AGE` values are all inherited unchanged.
- The test file was not modified.

## 4. Uncertainties

- I could not compile or run the tests (the task forbids it), so this fix is verified by reading only.
- I assumed `BlockState.isRandomlyTicking()` delegates to `Block.isRandomlyTicking(BlockState)` in 1.20.1 Mojang mappings, which is the usual behaviour. If it did not, the override would not take effect; the test would show this.
- The `young.isRandomlyTicking()` call also would not be affected if `randomTick` were called directly by other code paths, but vanilla only calls `randomTick` for blocks that report `isRandomlyTicking`, so no further change is needed.
