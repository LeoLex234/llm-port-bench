package dev.galacticraftlegacy.galaxyspace.gametest;

import dev.galacticraftlegacy.galacticraft.common.entity.MoonLanderEntity;
import dev.galacticraftlegacy.galacticraft.common.entity.TieredRocketEntity;
import dev.galacticraftlegacy.galacticraft.common.rocket.LanderFlight;
import dev.galacticraftlegacy.galacticraft.common.rocket.LanderKind;
import dev.galacticraftlegacy.galacticraft.common.rocket.RocketTier;
import dev.galacticraftlegacy.galacticraft.common.rocket.RocketVariant;
import dev.galacticraftlegacy.galacticraft.registry.*;
import dev.galacticraftlegacy.galacticraft.world.GCDimensions;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.*;

/** M3b: the original Mars landing balloons and asteroid / Venus entry pods. */
@GameTestHolder("galaxyspace_survival")
@PrefixGameTestTemplate(false)
public final class M3bPlanetLanderGameTests {
    private M3bPlanetLanderGameTests() { }

    @GameTest(template="phase8_empty",templateNamespace="galaxyspace_survival")
    public static void destinationVehiclesAndDescentProfilesMatchOriginal(GameTestHelper h) {
        // ITeleportType.onSpaceDimensionChanged per destination; GS planets keep the rocket.
        h.assertTrue(LanderKind.forDestination(GCDimensions.MOON)==LanderKind.MOON && LanderKind.forDestination(GCDimensions.MARS)==LanderKind.MARS_BALLOONS
            && LanderKind.forDestination(GCDimensions.ASTEROIDS)==LanderKind.ENTRY_POD && LanderKind.forDestination(GCDimensions.VENUS)==LanderKind.ENTRY_POD_VENUS
            && LanderKind.forDestination(Level.OVERWORLD)==null,"Arrival vehicle mapping changed");
        h.assertTrue(LanderKind.MARS_BALLOONS.entryY()==900 && LanderKind.ENTRY_POD_VENUS.entryY()==900 && LanderKind.ENTRY_POD.entryY()==310
            && LanderKind.MOON.controllable() && !LanderKind.MARS_BALLOONS.controllable() && !LanderKind.ENTRY_POD.controllable(),"Entry height/control changed");
        // EntityEntryPod: ticks 40..44 hold -0.5, then -0.002 per tick.
        double v=0; for(int age=40;age<45;age++) v=LanderFlight.asteroidPod(age,v);
        h.assertTrue(v==-0.5 && Math.abs(LanderFlight.asteroidPod(45,v)-(-0.502))<1e-9,"Asteroid pod profile changed");
        // EntityEntryPodVenus: -2.5 start, -0.002, x0.994 below -0.7, then x0.995 / x0.9995 under y242.
        double venus=LanderFlight.venusPod(44,0,800,100);
        h.assertTrue(venus==-2.5,"Venus pod initial speed changed");
        double high=LanderFlight.venusPod(45,-2.5,800,100), low=LanderFlight.venusPod(45,-2.5,240,100), near=LanderFlight.venusPod(45,-2.5,104,100);
        double drag=(-2.5-0.002)*0.994F;
        h.assertTrue(Math.abs(high-drag)<1e-9 && Math.abs(low-drag*0.995F)<1e-9 && Math.abs(near-drag*0.9995F)<1e-9,"Venus pod damping changed");
        // EntityLandingBalloons: first fall -y/50, decay x0.95-0.08, bounce 4/n.
        h.assertTrue(LanderFlight.balloonsInAir(0,0,900)==-18 && Math.abs(LanderFlight.balloonsInAir(1,3,200)-(0.95-0.08))<1e-9
            && LanderFlight.balloonBounce(1)==4 && LanderFlight.balloonBounce(14)==4.0/14 && LanderFlight.BALLOON_BOUNCES==14,"Balloon profile changed");
        h.succeed();
    }

    private static MoonLanderEntity lander(GameTestHelper h,ServerPlayer pilot,LanderKind kind,BlockPos start) {
        TieredRocketEntity rocket=GCEntities.forTier(RocketTier.TIER_2).get().create(h.getLevel());
        rocket.setVariant(RocketVariant.INVENTORY_18);
        CompoundTag saved=rocket.saveWithoutId(new CompoundTag()); saved.putInt("RocketFuel",500); saved.remove("fuelTank"); rocket.load(saved);
        rocket.cargo().setStackInSlot(0,new ItemStack(Items.IRON_INGOT,4));
        var lander=GCEntities.MOON_LANDER.get().create(h.getLevel());
        lander.setKind(kind); lander.prepare(rocket,pilot); rocket.discard();
        lander.setPos(start.getX()+0.5,start.getY(),start.getZ()+0.5);
        h.getLevel().addFreshEntity(lander);
        pilot.setPos(lander.position());
        h.assertTrue(lander.resume(pilot) && pilot.getVehicle()==lander,"Pilot could not board the "+kind);
        return lander;
    }

    @GameTest(template="phase8_empty",templateNamespace="galaxyspace_survival",timeoutTicks=200)
    public static void unsteerableVehiclesLandPerOriginalRules(GameTestHelper h) {
        try {
            for(LanderKind kind:new LanderKind[]{LanderKind.MARS_BALLOONS,LanderKind.ENTRY_POD,LanderKind.ENTRY_POD_VENUS}) {
                var pilot=NasaTestPlayers.create(h);
                // The original worlds start at y0, so the balloons' first fall (-y/50) assumes a positive height.
                BlockPos base=h.absolutePos(new BlockPos(4,1,4)).offset(kind.ordinal()*12,0,0);
                BlockPos floor=new BlockPos(base.getX(),100,base.getZ());
                for(BlockPos cell:BlockPos.betweenClosed(floor.offset(-4,0,-4),floor.offset(4,0,4))) h.getLevel().setBlockAndUpdate(cell,Blocks.STONE.defaultBlockState());
                for(BlockPos cell:BlockPos.betweenClosed(floor.offset(-4,1,-4),floor.offset(4,24,4))) h.getLevel().setBlockAndUpdate(cell,Blocks.AIR.defaultBlockState());
                var lander=lander(h,pilot,kind,floor.above(8));
                h.assertTrue(lander.kind()==kind && !lander.acceptInput(pilot,1,1,true,false),"Unsteerable "+kind+" accepted pilot keys");
                for(int i=0;i<39;i++) lander.tick();
                h.assertTrue(lander.getY()==floor.above(8).getY(),"Vehicle moved before the original 40-tick wait: "+kind);
                int maxBounces=0;
                for(int i=0;i<4000 && !lander.landed();i++) { lander.tick(); maxBounces=Math.max(maxBounces,lander.groundHits()); }
                h.assertTrue(lander.landed() && lander.isAlive() && pilot.getVehicle()==lander,"Vehicle did not land intact: "+kind+" y="+lander.getY());
                if(kind==LanderKind.MARS_BALLOONS) h.assertTrue(maxBounces==LanderFlight.BALLOON_BOUNCES && lander.groundHits()==14,"Balloons did not bounce exactly fourteen times");
                else h.assertTrue(lander.groundHits()==0,"Pod recorded balloon bounces");
                boolean light=h.getLevel().getBlockState(lander.blockPosition().above(2)).is(GCBlocks.BRIGHT_AIR.get());
                h.assertTrue(light==(kind==LanderKind.ENTRY_POD),"Bright air placement wrong for "+kind);
                h.assertTrue(lander.inventory().getStackInSlot(0).getItem() instanceof dev.galacticraftlegacy.galacticraft.common.item.RocketItem
                    && lander.inventory().getStackInSlot(1).is(Items.IRON_INGOT) && lander.fuelAmount()==500,"Vehicle lost the packed rocket, cargo or fuel");
                var saved=lander.saveWithoutId(new CompoundTag());
                var copy=GCEntities.MOON_LANDER.get().create(h.getLevel()); copy.load(saved);
                h.assertTrue(copy.kind()==kind && copy.groundHits()==lander.groundHits() && copy.landed(),"Vehicle kind or bounce count did not persist");
                copy.discard(); lander.ejectPassengers(); lander.discard(); NasaTestPlayers.cleanup(h);
            }
            // Saves written before M3b have no LanderKind and stay Moon landers.
            var legacy=GCEntities.MOON_LANDER.get().create(h.getLevel()); legacy.load(new CompoundTag());
            h.assertTrue(legacy.kind()==LanderKind.MOON,"Legacy lander save changed vehicle kind"); legacy.discard();
        } finally { NasaTestPlayers.cleanup(h); }
        h.succeed();
    }
}
