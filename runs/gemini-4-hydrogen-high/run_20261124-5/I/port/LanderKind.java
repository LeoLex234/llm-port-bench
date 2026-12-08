package dev.galacticraftlegacy.galacticraft.common.rocket;

import dev.galacticraftlegacy.galacticraft.world.GCDimensions;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Arrival vehicle chosen by each destination's ITeleportType.onSpaceDimensionChanged in the original:
 * Moon EntityLander, Mars EntityLandingBalloons, Asteroids EntityEntryPod, Venus EntityEntryPodVenus.
 */
public enum LanderKind {
    // TeleportTypeMoon/Mars/Venus spawn at 900; TeleportTypeAsteroids:94 above the asteroid at 310.
    MOON(900.0, 0.0F, 0.0F, 2.25),
    // EntityLandingBalloons: 2x2, getMountedYOffset = (EntityAdvancedMotion height - 1.0) - 0.9 = 0.1.
    MARS_BALLOONS(900.0, 2.0F, 2.0F, 0.1),
    // EntityEntryPod / EntityEntryPodVenus: 1.5x3, getMountedYOffset = height - 2.
    ENTRY_POD(310.0, 1.5F, 3.0F, 1.0),
    ENTRY_POD_VENUS(900.0, 1.5F, 3.0F, 1.0);

    private final double entryY;
    private final float width, height;
    private final double ridingOffset;
    LanderKind(double entryY, float width, float height, double ridingOffset) {
        this.entryY = entryY; this.width = width; this.height = height; this.ridingOffset = ridingOffset;
    }
    public double entryY() { return entryY; }
    /** Zero means the entity type's registered size (the Moon lander). */
    public float width() { return width; }
    public float height() { return height; }
    public double ridingOffset() { return ridingOffset; }
    /** Only the Moon lander answers to pilot keys; balloons and pods return false from pressKey. */
    public boolean controllable() { return this == MOON; }
    public static @Nullable LanderKind forDestination(ResourceKey<Level> dimension) {
        if (dimension.equals(GCDimensions.MOON)) return MOON;
        if (dimension.equals(GCDimensions.MARS)) return MARS_BALLOONS;
        if (dimension.equals(GCDimensions.ASTEROIDS)) return ENTRY_POD;
        if (dimension.equals(GCDimensions.VENUS)) return ENTRY_POD_VENUS;
        return null;
    }
    public static LanderKind byName(String name) {
        for (LanderKind kind : values()) if (kind.name().equals(name)) return kind;
        return MOON;
    }
}
