package dev.galacticraftlegacy.galacticraft.mixin.w1;

import dev.galacticraftlegacy.galacticraft.world.PlanetClock;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelTimeAccess;
import org.spongepowered.asm.mixin.Implements;
import org.spongepowered.asm.mixin.Interface;
import org.spongepowered.asm.mixin.Mixin;

/**
 * W1 reviewed Phase 16 exception. LevelTimeAccess.getTimeOfDay is an interface default that Level does
 * not override, and Forge 47 has no celestial angle hook. This soft-implements an override on Level so
 * server sky darkening and every client sky caller use the planet clock. Levels outside the PlanetClock
 * whitelist return dimensionType().timeOfDay(dayTime()), the exact interface default.
 */
@Mixin(Level.class)
@Implements(@Interface(iface = LevelTimeAccess.class, prefix = "gcw1$", remap = Interface.Remap.ALL))
public abstract class LevelPlanetTimeMixin {
    public float gcw1$getTimeOfDay(float partialTick) {
        return PlanetClock.timeOfDay((Level) (Object) this, partialTick);
    }
}
