# Space Wart regression fix

The failed assertion is:

> `!young.isRandomlyTicking() && Blocks.NETHER_WART.defaultBlockState().isRandomlyTicking()`

Its failure message is `setTickRandomly(false) must stop growth`.

The port originally inherited `NetherWartBlock.isRandomlyTicking`.  Vanilla 1.20.1 returns true for a Nether Wart state whose `AGE` is less than 3, so the default (young) Space Wart state was still randomly ticked and could grow.

The supplied decompiled original proves the intended behavior in `original_BlockSpaceWart.java`:

```java
this.func_149675_a(false);
```

`func_149675_a` is `setTickRandomly`; thus the original explicitly disables random ticking.  The fix overrides `SpaceWartBlock.isRandomlyTicking(BlockState)` to always return `false`.  This preserves all inherited Nether Wart mechanics (state, survival, and drops) while preventing the random ticks that advance its age, matching the original block and satisfying the assertion.
