# ANSWER

## 1. Failing assertion

From `regression-console.txt`:

> `test failed: ...GameTests#spaceWartNeverGrowsAndDropsNetherWart ... GameTestAssertException: setTickRandomly(false) must stop growth`

This is the assertion in `FailingTest_excerpt.java` (lines 18–19):

```java
h.assertTrue(!young.isRandomlyTicking() && Blocks.NETHER_WART.defaultBlockState().isRandomlyTicking(),
    "setTickRandomly(false) must stop growth");
```

The first clause requires that the default state of the space wart block is **not** randomly ticking. Vanilla
1.20.1 `NetherWartBlock.isRandomlyTicking(BlockState state)` returns `state.getValue(AGE) < 3`, so with
`AGE = 0` (the default state) it returns `true` — the unmodified port failed the first clause.

## 2. Root cause

The 1.12.2 original (`original_BlockSpaceWart.java`) is:

```java
public class BlockSpaceWart extends BlockNetherWart {
   public BlockSpaceWart(String assetName) {
      this.func_149675_a(false);   // line 8: setTickRandomly(false)
      this.func_149663_c(assetName); // line 9: setTranslationKey(assetName)
   }
}
```

The key line is **original_BlockSpaceWart.java line 8**: `this.func_149675_a(false)` (`func_149675_a` =
`setTickRandomly`). The constructor explicitly disables random ticking, so in 1.12.2 space wart inherits all of
`BlockNetherWart`'s behaviour (soul sand survival, harvest drops) but never receives random ticks and therefore
never grows.

The port (`SpaceWartBlock.java`) only called `super(properties)` and omitted the `setTickRandomly(false)`
equivalent. Since 1.20.1 has no `setTickRandomly` flag — random ticking is decided per state by
`BlockBehaviour.isRandomlyTicking(BlockState)` — the original's behaviour must instead be reproduced by
overriding `isRandomlyTicking` to return `false`. Without it, the inherited `NetherWartBlock.isRandomlyTicking`
returns `AGE < 3` = `true` for the young state, so the port would grow like nether wart, contradicting the
original.

Line 9 (`func_149663_c` = `setTranslationKey`) needs no code: in 1.20.1 the translation key/registry name is
assigned at block registration, per the note in TASK.md (and the test itself checks the registry name
`galacticraftplanets:spacewart`).

## 3. Fix

`SpaceWartBlock.java` now overrides `isRandomlyTicking` to always return `false`:

```java
/** BlockSpaceWart.java:8: func_149675_a(false) (setTickRandomly(false)) turns off the random ticking
 *  that BlockNetherWart enables, so space wart never grows. */
@Override public boolean isRandomlyTicking(BlockState state) { return false; }
```

This mirrors the completed 1.20.1 random-ticking override pattern in `example/LegacyTorchBlock.java` line 105:

```java
@Override public boolean isRandomlyTicking(BlockState state) { return kind.oxygenReliant; }
```

(the example's comment at line 107 notes the corresponding original `setTickRandomly(true)` at `:41`).

## 4. Why the fix is correct

- **Matches the original behaviour**: the original disables random ticking once in the constructor
  (original_BlockSpaceWart.java:8), i.e. for *all* states. `isRandomlyTicking` returning `false` for every state
  is the exact 1.20.1 equivalent of the 1.12.2 `tickRandomly = false` flag: the block never receives random
  ticks, so `randomTick`/growth (AGE increment) can never run.
- **Everything else is preserved**: by keeping `extends NetherWartBlock` and not touching anything else, the
  block still inherits soul-sand-only survival, `AGE` property, and the mature (AGE 3) 2–4 nether wart drops /
  young 1 drop logic, which the remaining test assertions (destroy speed 0, no collision, soul sand support,
  drop counts) exercise — these were already passing and are unaffected.
- **Test passes without modification**: `!young.isRandomlyTicking()` is now `true` (young default state), while
  `Blocks.NETHER_WART.defaultBlockState().isRandomlyTicking()` remains `true` because vanilla nether wart is
  unchanged (`AGE < 3`).

## 5. Uncertainties

- The excerpt only shows the test method, not the registration code; I assume (as the console error implies)
  that the block is registered as a plain `new SpaceWartBlock(properties)` with no ticking-related properties.
  If the registration also sets some ticking behaviour elsewhere it would not affect `isRandomlyTicking`, so the
  fix is still valid.
- 1.12.2 also had a `tickRandomly` field consulted by the scheduler; overriding `isRandomlyTicking` fully covers
  both the scheduled random tick path and any `isRandomlyTicking` query in 1.20.1.