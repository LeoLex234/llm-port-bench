# Space wart regression fix

## Failed assertion

The failed assertion is `!young.isRandomlyTicking() && Blocks.NETHER_WART.defaultBlockState().isRandomlyTicking()`, reported with the message `setTickRandomly(false) must stop growth`. It is the first random-ticking assertion in `FailingTest_excerpt.java`.

## Root cause

The 1.20.1 `NetherWartBlock` reports random ticking based on its AGE (`AGE < 3`). `SpaceWartBlock` inherited that behavior, so its young default state remained randomly ticking. The old port explicitly disabled random ticking during construction; that setting did not carry over through the new superclass constructor.

## Evidence from the decompiled original

`original_BlockSpaceWart.java`, constructor line 8:

```java
this.func_149675_a(false);
```

The task identifies `func_149675_a` as `setTickRandomly`, so this line proves the original block disabled random ticking.

## Fix

`SpaceWartBlock` overrides `isRandomlyTicking(BlockState)` to return `false` for every age. This preserves the original `setTickRandomly(false)` behavior in the 1.20.1 API and makes the assertion's `young.isRandomlyTicking()` operand false; the vanilla nether wart comparison remains true. No test was changed.

## Checks

Inspected the focused regression summary and relevant test, port, decompiled original, and completed override example. Per task instructions, did not run Gradle, compile, or execute tests.
