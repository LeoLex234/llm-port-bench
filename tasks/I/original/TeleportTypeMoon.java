package micdoodle8.mods.galacticraft.core.dimension;

import java.util.Random;
import micdoodle8.mods.galacticraft.api.vector.Vector3;
import micdoodle8.mods.galacticraft.api.world.ITeleportType;
import micdoodle8.mods.galacticraft.core.GalacticraftCore;
import micdoodle8.mods.galacticraft.core.entities.EntityLander;
import micdoodle8.mods.galacticraft.core.entities.player.GCPlayerStats;
import micdoodle8.mods.galacticraft.core.util.CompatibilityManager;
import micdoodle8.mods.galacticraft.core.util.ConfigManagerCore;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

// $VF: Compiled from TeleportTypeMoon.java
public class TeleportTypeMoon implements ITeleportType {
   @Override
   public boolean useParachute() {
      return ConfigManagerCore.disableLander;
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
      if (ConfigManagerCore.disableLander) {
         double x = (rand.nextDouble() * 2.0 - 1.0) * 4.0;
         double z = (rand.nextDouble() * 2.0 - 1.0) * 4.0;
         return new Vector3(player.field_70165_t + x, 220.0, player.field_70161_v + z);
      } else {
         return null;
      }
   }

   @Override
   public void onSpaceDimensionChanged(World newWorld, EntityPlayerMP player, boolean ridingAutoRocket) {
      GCPlayerStats stats = GCPlayerStats.get(player);
      if (!ridingAutoRocket && !ConfigManagerCore.disableLander && stats.getTeleportCooldown() <= 0) {
         if (player.field_71075_bZ.field_75100_b) {
            player.field_71075_bZ.field_75100_b = false;
         }

         EntityLander lander = new EntityLander(player);
         lander.func_70107_b(player.field_70165_t, player.field_70163_u, player.field_70161_v);
         if (!newWorld.field_72995_K) {
            boolean previous = CompatibilityManager.forceLoadChunks((WorldServer)newWorld);
            lander.field_98038_p = true;
            newWorld.func_72838_d(lander);
            lander.func_70029_a(newWorld);
            newWorld.func_72866_a(lander, true);
            player.func_184220_m(lander);
            CompatibilityManager.forceLoadChunksEnd((WorldServer)newWorld, previous);
            GalacticraftCore.logger
               .debug(
                  "Entering lander at : "
                     + player.field_70165_t
                     + ","
                     + player.field_70161_v
                     + " lander spawn at: "
                     + lander.field_70165_t
                     + ","
                     + lander.field_70161_v
               );
         }

         stats.setTeleportCooldown(10);
      }
   }

   @Override
   public void setupAdventureSpawn(EntityPlayerMP player) {
   }
}
