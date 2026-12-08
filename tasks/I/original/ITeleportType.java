package micdoodle8.mods.galacticraft.api.world;

import java.util.Random;
import micdoodle8.mods.galacticraft.api.vector.Vector3;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

// $VF: Compiled from ITeleportType.java
public interface ITeleportType {
   boolean useParachute();

   Vector3 getPlayerSpawnLocation(WorldServer var1, EntityPlayerMP var2);

   Vector3 getEntitySpawnLocation(WorldServer var1, Entity var2);

   Vector3 getParaChestSpawnLocation(WorldServer var1, EntityPlayerMP var2, Random var3);

   void onSpaceDimensionChanged(World var1, EntityPlayerMP var2, boolean var3);

   void setupAdventureSpawn(EntityPlayerMP var1);
}
