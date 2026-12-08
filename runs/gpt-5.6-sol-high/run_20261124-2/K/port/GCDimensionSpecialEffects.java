package dev.galacticraftlegacy.galacticraft.client.render;

import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.world.phys.Vec3;

/** Legacy provider sky/fog colors expressed through the 1.20.1 effects API. */
public final class GCDimensionSpecialEffects extends DimensionSpecialEffects {
    public enum Body { MOON, MARS, ASTEROIDS, VENUS }

    private final Body body;

    public GCDimensionSpecialEffects(Body body) {
        super(Float.NaN, true, SkyType.NORMAL, false, body == Body.ASTEROIDS);
        this.body = body;
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 ignored, float brightness) {
        double day = Math.max(0.0D, Math.min(1.0D, brightness));
        return switch (body) {
            case MOON, ASTEROIDS -> Vec3.ZERO;
            case MARS -> new Vec3(0.8235294D * day, 0.47058824D * day, 0.23137255D * day);
            case VENUS -> new Vec3(
                0.5137255D + (0.79607844D - 0.5137255D) * day,
                0.42352942D + (0.5764706D - 0.42352942D) * day,
                0.18039216D + (0.0D - 0.18039216D) * day);
        };
    }

    @Override
    public boolean isFoggyAt(int x, int z) {
        return body == Body.VENUS;
    }
}
