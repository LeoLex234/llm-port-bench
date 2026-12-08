package mcsim;

/**
 * Immutable block state.
 *
 * @param id       registry name
 * @param opacity  how much light is absorbed passing through (0 = clear, 15 = fully opaque)
 * @param emission block light level emitted (0..15)
 * @param solid    whether entities can stand on it
 * @param age      generic state property (crop age, 0 for most blocks)
 */
public record BlockState(String id, int opacity, int emission, boolean solid, int age) {
    public boolean isAir() {
        return id.equals("air");
    }

    public boolean is(String other) {
        return id.equals(other);
    }

    /** True if the block stops light completely. */
    public boolean blocksLight() {
        return opacity >= 15;
    }

    /** True if the block dims light at all; these are the blocks tracked by the top-block index. */
    public boolean absorbsLight() {
        return opacity > 0;
    }

    public BlockState withAge(int newAge) {
        return new BlockState(id, opacity, emission, solid, newAge);
    }
}
