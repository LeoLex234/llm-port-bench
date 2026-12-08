package micdoodle8.mods.galacticraft.planets.mars.dimension;

import java.util.Random;
import micdoodle8.mods.galacticraft.api.vector.Vector3;
import micdoodle8.mods.galacticraft.api.world.ITeleportType;
import micdoodle8.mods.galacticraft.core.entities.player.GCPlayerStats;
import micdoodle8.mods.galacticraft.core.util.CompatibilityManager;
import micdoodle8.mods.galacticraft.core.util.ConfigManagerCore;
import micdoodle8.mods.galacticraft.planets.mars.entities.EntityLandingBalloons;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

// $VF: Compiled from TeleportTypeMars.java
public class TeleportTypeMars implements ITeleportType {
   @Override
   public boolean useParachute() {
      return false;
   }

   @Override
   public Vector3 getPlayerSpawnLocation(WorldServer world, EntityPlayerMP player) {
      if (player != null) {
         GCPlayerStats stats = GCPlayerStats.get(player);
         double x = stats.getCoordsTeleportedFromX();
         double z = stats.getCoordsTeleportedFromZ();
         int limit = ConfigManagerCore.otherPlanetWorldBorders - 2;
         if (limit > 20) {
            if (x > limit) {
               z *= limit / x;
               x = limit;
            } else if (x < -limit) {
               z *= -limit / x;
               x = -limit;
            }

            if (z > limit) {
               x *= limit / z;
               z = limit;
            } else if (z < -limit) {
               x *= -limit / z;
               z = -limit;
            }
         }

         return new Vector3(x, ConfigManagerCore.disableLander ? 250.0 : 900.0, z);
      } else {
         return null;
      }
   }

   @Override
   public Vector3 getEntitySpawnLocation(WorldServer world, Entity entity) {
      return new Vector3(entity.field_70165_t, ConfigManagerCore.disableLander ? 250.0 : 900.0, entity.field_70161_v);
   }

   @Override
   public Vector3 getParaChestSpawnLocation(WorldServer world, EntityPlayerMP player, Random rand) {
      return null;
   }

   @Override
   public void onSpaceDimensionChanged(World newWorld, EntityPlayerMP player, boolean ridingAutoRocket) {
      if (!ridingAutoRocket && player != null) {
         GCPlayerStats stats = GCPlayerStats.get(player);
         if (stats.getTeleportCooldown() <= 0) {
            if (player.field_71075_bZ.field_75100_b) {
               player.field_71075_bZ.field_75100_b = false;
            }

            EntityLandingBalloons lander = new EntityLandingBalloons(player);
            if (!newWorld.field_72995_K) {
               boolean previous = CompatibilityManager.forceLoadChunks((WorldServer)newWorld);
               lander.field_98038_p = true;
               newWorld.func_72838_d(lander);
               CompatibilityManager.forceLoadChunksEnd((WorldServer)newWorld, previous);
            }

            stats.setTeleportCooldown(10);
         }
      }
   }

   @Override
   public void setupAdventureSpawn(EntityPlayerMP player) {
   }
}
