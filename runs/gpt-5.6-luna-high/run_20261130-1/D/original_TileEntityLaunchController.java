package micdoodle8.mods.galacticraft.planets.mars.tile;

import java.util.ArrayList;
import java.util.List;
import micdoodle8.mods.galacticraft.annotations.ForRemoval;
import micdoodle8.mods.galacticraft.annotations.ReplaceWith;
import micdoodle8.mods.galacticraft.api.entity.IDockable;
import micdoodle8.mods.galacticraft.api.prefab.entity.EntityAutoRocket;
import micdoodle8.mods.galacticraft.api.tile.IFuelDock;
import micdoodle8.mods.galacticraft.api.tile.ILandingPadAttachable;
import micdoodle8.mods.galacticraft.core.GCBlocks;
import micdoodle8.mods.galacticraft.core.GalacticraftCore;
import micdoodle8.mods.galacticraft.core.blocks.BlockLandingPadFull;
import micdoodle8.mods.galacticraft.core.energy.item.ItemElectricBase;
import micdoodle8.mods.galacticraft.core.energy.tile.TileBaseElectricBlockWithInventory;
import micdoodle8.mods.galacticraft.core.tile.TileEntityLandingPad;
import micdoodle8.mods.galacticraft.core.util.GCCoreUtil;
import micdoodle8.mods.galacticraft.core.world.ChunkLoadingCallback;
import micdoodle8.mods.galacticraft.core.world.IChunkLoader;
import micdoodle8.mods.galacticraft.planets.GalacticraftPlanets;
import micdoodle8.mods.galacticraft.planets.mars.ConfigManagerMars;
import micdoodle8.mods.galacticraft.planets.mars.blocks.BlockMachineMars;
import micdoodle8.mods.galacticraft.planets.mars.network.PacketSimpleMars;
import micdoodle8.mods.miccore.Annotations;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.ForgeChunkManager;
import net.minecraftforge.common.ForgeChunkManager.Ticket;
import net.minecraftforge.fml.relauncher.Side;

// $VF: Compiled from TileEntityLaunchController.java
public class TileEntityLaunchController extends TileBaseElectricBlockWithInventory implements IChunkLoader, ISidedInventory, ILandingPadAttachable {
   public static final int WATTS_PER_TICK = 1;
   @Annotations.NetworkedField(targetSide = Side.CLIENT)
   public boolean launchPadRemovalDisabled = true;
   private Ticket chunkLoadTicket;
   private List<BlockPos> connectedPads = new ArrayList<>();
   @Annotations.NetworkedField(targetSide = Side.CLIENT)
   public int frequency = -1;
   @Annotations.NetworkedField(targetSide = Side.CLIENT)
   public int destFrequency = -1;
   @Annotations.NetworkedField(targetSide = Side.CLIENT)
   public String ownerName = "";
   @Annotations.NetworkedField(targetSide = Side.CLIENT)
   public boolean frequencyValid;
   @Annotations.NetworkedField(targetSide = Side.CLIENT)
   public boolean destFrequencyValid;
   @Annotations.NetworkedField(targetSide = Side.CLIENT)
   public int launchDropdownSelection;
   @Annotations.NetworkedField(targetSide = Side.CLIENT)
   public boolean launchSchedulingEnabled;
   @Annotations.NetworkedField(targetSide = Side.CLIENT)
   public boolean controlEnabled;
   public boolean hideTargetDestination = true;
   public boolean requiresClientUpdate;
   public Object attachedDock = null;
   private boolean frequencyCheckNeeded = false;

   public TileEntityLaunchController() {
      super("container.launchcontroller.name");
      this.storage.setMaxExtract(6.0F);
      this.noRedstoneControl = true;
      this.inventory = NonNullList.func_191197_a(1, ItemStack.field_190927_a);
   }

   @Override
   public void func_73660_a() {
      super.func_73660_a();
      if (!this.field_145850_b.field_72995_K) {
         this.controlEnabled = this.launchSchedulingEnabled && this.hasEnoughEnergyToRun && !this.getDisabled(0);
         if (this.frequencyCheckNeeded) {
            this.checkDestFrequencyValid();
            this.frequencyCheckNeeded = false;
         }

         if (this.requiresClientUpdate) {
            this.requiresClientUpdate = false;
         }

         if (this.ticks % 40 == 0) {
            this.setFrequency(this.frequency);
            this.setDestinationFrequency(this.destFrequency);
         }

         if (this.ticks % 20 == 0 && this.chunkLoadTicket != null) {
            for (int i = 0; i < this.connectedPads.size(); i++) {
               BlockPos coords = this.connectedPads.get(i);
               Block block = this.field_145850_b.func_180495_p(coords).func_177230_c();
               if (block != GCBlocks.landingPadFull) {
                  this.connectedPads.remove(i);
                  ForgeChunkManager.unforceChunk(this.chunkLoadTicket, new ChunkPos(coords.func_177958_n() >> 4, coords.func_177952_p() >> 4));
               }
            }
         }
      } else if (this.frequency == -1 && this.destFrequency == -1) {
         GalacticraftCore.packetPipeline
            .sendToServer(
               new PacketSimpleMars(
                  PacketSimpleMars.EnumSimplePacketMars.S_UPDATE_ADVANCED_GUI,
                  GCCoreUtil.getDimensionID(this.field_145850_b),
                  new Object[]{5, this.func_174877_v(), 0}
               )
            );
      }
   }

   @Override
   public String getOwnerName() {
      return this.ownerName;
   }

   @Override
   public void setOwnerName(String ownerName) {
      this.ownerName = ownerName;
   }

   @Override
   public void func_145843_s() {
      super.func_145843_s();
      if (this.chunkLoadTicket != null) {
         ForgeChunkManager.releaseTicket(this.chunkLoadTicket);
      }
   }

   @Override
   public void onTicketLoaded(Ticket ticket, boolean placed) {
      if (!this.field_145850_b.field_72995_K && ConfigManagerMars.launchControllerChunkLoad) {
         if (ticket == null) {
            return;
         }

         if (this.chunkLoadTicket == null) {
            this.chunkLoadTicket = ticket;
         }

         NBTTagCompound nbt = this.chunkLoadTicket.getModData();
         nbt.func_74768_a("ChunkLoaderTileX", this.func_174877_v().func_177958_n());
         nbt.func_74768_a("ChunkLoaderTileY", this.func_174877_v().func_177956_o());
         nbt.func_74768_a("ChunkLoaderTileZ", this.func_174877_v().func_177952_p());

         for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
               Block blockID = this.field_145850_b.func_180495_p(this.func_174877_v().func_177982_a(x, 0, z)).func_177230_c();
               if (blockID instanceof BlockLandingPadFull
                  && (
                     this.func_174877_v().func_177958_n() + x >> 4 != this.func_174877_v().func_177958_n() >> 4
                        || this.func_174877_v().func_177952_p() + z >> 4 != this.func_174877_v().func_177952_p() >> 4
                  )) {
                  this.connectedPads
                     .add(
                        new BlockPos(this.func_174877_v().func_177958_n() + x, this.func_174877_v().func_177956_o(), this.func_174877_v().func_177952_p() + z)
                     );
                  if (placed) {
                     ChunkLoadingCallback.forceChunk(
                        this.chunkLoadTicket,
                        this.field_145850_b,
                        this.func_174877_v().func_177958_n() + x,
                        this.func_174877_v().func_177956_o(),
                        this.func_174877_v().func_177952_p() + z,
                        this.getOwnerName()
                     );
                  } else {
                     ChunkLoadingCallback.addToList(
                        this.field_145850_b,
                        this.func_174877_v().func_177958_n(),
                        this.func_174877_v().func_177956_o(),
                        this.func_174877_v().func_177952_p(),
                        this.getOwnerName()
                     );
                  }
               }
            }
         }

         ChunkLoadingCallback.forceChunk(
            this.chunkLoadTicket,
            this.field_145850_b,
            this.func_174877_v().func_177958_n(),
            this.func_174877_v().func_177956_o(),
            this.func_174877_v().func_177952_p(),
            this.getOwnerName()
         );
      }
   }

   @Override
   public Ticket getTicket() {
      return this.chunkLoadTicket;
   }

   @Override
   public BlockPos getCoords() {
      return new BlockPos(this.func_174877_v().func_177958_n(), this.func_174877_v().func_177956_o(), this.func_174877_v().func_177952_p());
   }

   @Override
   public void func_145839_a(NBTTagCompound nbt) {
      super.func_145839_a(nbt);
      this.ownerName = nbt.func_74779_i("OwnerName");
      this.launchDropdownSelection = nbt.func_74762_e("LaunchSelection");
      this.frequency = nbt.func_74762_e("ControllerFrequency");
      this.destFrequency = nbt.func_74762_e("TargetFrequency");
      this.frequencyCheckNeeded = true;
      this.launchPadRemovalDisabled = nbt.func_74767_n("LaunchPadRemovalDisabled");
      this.launchSchedulingEnabled = nbt.func_74767_n("LaunchPadSchedulingEnabled");
      this.hideTargetDestination = nbt.func_74767_n("HideTargetDestination");
      this.requiresClientUpdate = GCCoreUtil.getEffectiveSide() == Side.SERVER;
   }

   @Override
   public NBTTagCompound func_189515_b(NBTTagCompound nbt) {
      super.func_189515_b(nbt);
      nbt.func_74778_a("OwnerName", this.ownerName);
      nbt.func_74768_a("LaunchSelection", this.launchDropdownSelection);
      nbt.func_74768_a("ControllerFrequency", this.frequency);
      nbt.func_74768_a("TargetFrequency", this.destFrequency);
      nbt.func_74757_a("LaunchPadRemovalDisabled", this.launchPadRemovalDisabled);
      nbt.func_74757_a("LaunchPadSchedulingEnabled", this.launchSchedulingEnabled);
      nbt.func_74757_a("HideTargetDestination", this.hideTargetDestination);
      return nbt;
   }

   @Override
   public boolean func_145818_k_() {
      return true;
   }

   @Override
   public boolean func_94041_b(int slotID, ItemStack itemStack) {
      return slotID == 0 && ItemElectricBase.isElectricItem(itemStack.func_77973_b());
   }

   public int[] func_180463_a(EnumFacing side) {
      return new int[]{0};
   }

   @Override
   public boolean func_180462_a(int slotID, ItemStack par2ItemStack, EnumFacing par3) {
      return this.func_94041_b(slotID, par2ItemStack);
   }

   @Override
   public boolean func_180461_b(int slotID, ItemStack par2ItemStack, EnumFacing par3) {
      return slotID == 0;
   }

   @Override
   public boolean shouldUseEnergy() {
      return !this.getDisabled(0);
   }

   @Override
   public void setDisabled(int index, boolean disabled) {
      if (this.disableCooldown == 0) {
         switch (index) {
            case 0:
               this.disabled = disabled;
               this.disableCooldown = 10;
               break;
            case 1:
               this.launchSchedulingEnabled = disabled;
               break;
            case 2:
               this.hideTargetDestination = disabled;
               this.disableCooldown = 10;
         }
      }
   }

   @Override
   public boolean getDisabled(int index) {
      switch (index) {
         case 0:
            return this.disabled;
         case 1:
            return this.launchSchedulingEnabled;
         case 2:
            return this.hideTargetDestination;
         default:
            return true;
      }
   }

   @Override
   public boolean canAttachToLandingPad(IBlockAccess world, BlockPos pos) {
      TileEntity tile = world.func_175625_s(pos);
      return tile instanceof TileEntityLandingPad;
   }

   public void setFrequency(int frequency) {
      this.frequency = frequency;
      if (this.frequency >= 0) {
         this.frequencyValid = true;
         WorldServer[] servers = GCCoreUtil.getWorldServerList(this.field_145850_b);

         for (int i = 0; i < servers.length; i++) {
            WorldServer world = servers[i];

            for (TileEntity tile2 : new ArrayList(world.field_147482_g)) {
               if (this != tile2) {
                  tile2 = world.func_175625_s(tile2.func_174877_v());
                  if (tile2 != null && tile2 instanceof TileEntityLaunchController) {
                     TileEntityLaunchController launchController2 = (TileEntityLaunchController)tile2;
                     if (launchController2.frequency == this.frequency) {
                        GalacticraftPlanets.logger
                           .debug("Launch Controller frequency conflict at " + tile2.func_174877_v() + " on dim: " + GCCoreUtil.getDimensionID(tile2));
                        this.frequencyValid = false;
                        return;
                     }
                  }
               }
            }
         }
      } else {
         this.frequencyValid = false;
      }
   }

   public void setDestinationFrequency(int frequency) {
      if (frequency != this.destFrequency) {
         this.destFrequency = frequency;
         this.checkDestFrequencyValid();
         this.updateRocketOnDockSettings();
      }
   }

   public void checkDestFrequencyValid() {
      if (!this.field_145850_b.field_72995_K) {
         this.destFrequencyValid = false;
         if (this.destFrequency >= 0) {
            WorldServer[] servers = GCCoreUtil.getWorldServerList(this.field_145850_b);

            for (int i = 0; i < servers.length; i++) {
               WorldServer world = servers[i];

               for (TileEntity tile2 : new ArrayList(world.field_147482_g)) {
                  if (this != tile2) {
                     tile2 = world.func_175625_s(tile2.func_174877_v());
                     if (tile2 != null && tile2 instanceof TileEntityLaunchController) {
                        TileEntityLaunchController launchController2 = (TileEntityLaunchController)tile2;
                        if (launchController2.frequency == this.destFrequency) {
                           this.destFrequencyValid = true;
                           return;
                        }
                     }
                  }
               }
            }
         }
      }
   }

   public boolean validFrequency() {
      this.checkDestFrequencyValid();
      return !this.getDisabled(0) && this.hasEnoughEnergyToRun && this.frequencyValid && this.destFrequencyValid;
   }

   public void setLaunchDropdownSelection(int newvalue) {
      if (newvalue != this.launchDropdownSelection) {
         this.launchDropdownSelection = newvalue;
         this.checkDestFrequencyValid();
         this.updateRocketOnDockSettings();
      }
   }

   public void setLaunchSchedulingEnabled(boolean newvalue) {
      if (newvalue != this.launchSchedulingEnabled) {
         this.launchSchedulingEnabled = newvalue;
         this.checkDestFrequencyValid();
         this.updateRocketOnDockSettings();
      }
   }

   public void updateRocketOnDockSettings() {
      if (this.attachedDock instanceof TileEntityLandingPad) {
         TileEntityLandingPad pad = (TileEntityLandingPad)this.attachedDock;
         IDockable rocket = pad.getDockedEntity();
         if (rocket instanceof EntityAutoRocket) {
            ((EntityAutoRocket)rocket).updateControllerSettings(pad);
         }
      }
   }

   public void setAttachedPad(IFuelDock pad) {
      this.attachedDock = pad;
   }

   @Override
   public EnumFacing byIndex() {
      IBlockState state = this.field_145850_b.func_180495_p(this.func_174877_v());
      return state.func_177230_c() instanceof BlockMachineMars ? (EnumFacing)state.func_177229_b(BlockMachineMars.FACING) : EnumFacing.NORTH;
   }

   @Override
   public EnumFacing getElectricInputDirection() {
      return this.byIndex().func_176746_e();
   }

   @Deprecated
   @ForRemoval(deadline = "4.1.0")
   @ReplaceWith("byIndex()")
   @Override
   public EnumFacing getFront() {
      return this.byIndex();
   }
}
