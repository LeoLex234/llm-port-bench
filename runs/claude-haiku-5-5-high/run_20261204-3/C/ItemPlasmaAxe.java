package galaxyspace.systems.SolarSystem.planets.overworld.items.tools;

import galaxyspace.api.item.IModificationItem;
import galaxyspace.core.GSItems;
import galaxyspace.core.prefab.items.ItemAxeGS;
import galaxyspace.core.prefab.items.modules.ItemModule;
import galaxyspace.core.util.GSUtils;
import galaxyspace.systems.SolarSystem.planets.overworld.items.ItemBasicGS;
import java.util.List;
import javax.annotation.Nullable;
import micdoodle8.mods.galacticraft.core.util.EnumColor;
import micdoodle8.mods.galacticraft.core.util.GCCoreUtil;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.IItemPropertyGetter;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.client.FMLClientHandler;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

// $VF: Compiled from ItemPlasmaAxe.java
public class ItemPlasmaAxe extends ItemAxeGS implements IModificationItem {
   public static String heat = "plasma_heat";
   private static float max_heat = 50.0F;

   public ItemPlasmaAxe() {
      super("plasma_axe", GSItems.PLASMA_TOOLS);
      this.func_185043_a(
         new ResourceLocation("heat"),
         new IItemPropertyGetter()      // $VF: Compiled from ItemPlasmaAxe.java
    {
            @SideOnly(Side.CLIENT)
            public float func_185085_a(ItemStack stack, @Nullable World worldIn, @Nullable EntityLivingBase entityIn) {
               if (entityIn == null) {
                  return 0.0F;
               } else {
                  boolean flag = entityIn.func_184614_ca() == stack;
                  boolean flag1 = entityIn.func_184592_cb() == stack;
                  if ((flag || flag1)
                     && stack.func_77942_o()
                     && stack.func_77978_p().func_74764_b(ItemPlasmaAxe.heat)
                     && stack.func_77978_p().func_74760_g(ItemPlasmaAxe.heat) >= ItemPlasmaAxe.max_heat) {
                     return entityIn instanceof EntityPlayer ? 1.0F : 0.0F;
                  } else {
                     return 0.0F;
                  }
               }
            }
         }
      );
   }

   public void func_77663_a(ItemStack stack, World world, Entity entity, int itemSlot, boolean isSelected) {
      super.func_77663_a(stack, world, entity, itemSlot, isSelected);
      if (!world.field_72995_K && entity instanceof EntityPlayer) {
         if (!stack.func_77942_o()) {
            stack.func_77982_d(new NBTTagCompound());
         }

         if (!stack.func_77978_p().func_74764_b(heat)) {
            stack.func_77978_p().func_74776_a(heat, 0.0F);
         }

         if (entity.field_70173_aa % 20 == 0 && stack.func_77978_p() != null && stack.func_77978_p().func_74764_b(heat)) {
            if (stack.func_77978_p().func_74760_g(heat) > 0.0F) {
               stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) - 0.2F);
            }

            if (stack.func_77978_p().func_74760_g(heat) < 0.0F) {
               stack.func_77978_p().func_74776_a(heat, 0.0F);
            }
         }

         if (stack.func_77952_i() >= stack.func_77958_k() - 10) {
            this.tryConsumePlasmaCell(stack, (EntityPlayer)entity);
         }
      }
   }

   @SideOnly(Side.CLIENT)
   public void func_77624_a(ItemStack stack, @Nullable World worldIn, List<String> list, ITooltipFlag flagIn) {
      list.addAll(FMLClientHandler.instance().getClient().field_71466_p.func_78271_c(GCCoreUtil.translate("gui.plasma_tools.desc"), 250));
      if (stack.func_77978_p() != null && stack.func_77978_p().func_74764_b(heat)) {
         list.add(GCCoreUtil.translate("gui.status.heat.name") + ": " + String.format("%.1f", stack.func_77978_p().func_74760_g(heat)));
      }

      list.add("");
      list.add(EnumColor.DARK_RED + "[WIP] Content");
   }

   public boolean func_77644_a(ItemStack stack, EntityLivingBase target, EntityLivingBase attacker) {
      if (stack.func_77952_i() == stack.func_77958_k()) {
         return false;
      }

      stack.func_77972_a(2, attacker);
      if (stack.func_77942_o() && stack.func_77978_p().func_74764_b(heat) && stack.func_77978_p().func_74760_g(heat) < max_heat) {
         stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) + 0.5F);
      }

      return true;
   }

   public boolean func_179218_a(ItemStack stack, World worldIn, IBlockState state, BlockPos pos, EntityLivingBase entityLiving) {
      if (!worldIn.field_72995_K && state.func_185887_b(worldIn, pos) != 0.0) {
         if (stack.func_77942_o() && stack.func_77978_p().func_74764_b(heat) && stack.func_77978_p().func_74760_g(heat) < max_heat) {
            stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) + 0.5F);
         }

         stack.func_77972_a(1, entityLiving);
      }

      return true;
   }

   @Override
   public float func_150893_a(ItemStack stack, IBlockState state) {
      Material material = state.func_185904_a();
      if (stack.func_77952_i() == stack.func_77958_k()) {
         return 0.0F;
      } else if (stack.func_77978_p() != null && stack.func_77978_p().func_74764_b(heat) && stack.func_77978_p().func_74760_g(heat) >= max_heat) {
         return 0.0F;
      } else {
         return material != Material.field_151575_d && material != Material.field_151585_k && material != Material.field_151582_l
            ? super.func_150893_a(stack, state)
            : 30.0F;
      }
   }

   private void tryConsumePlasmaCell(ItemStack stack, EntityLivingBase entityLiving) {
      if (entityLiving instanceof EntityPlayer) {
         EntityPlayer player = (EntityPlayer)entityLiving;

         for (ItemStack cell : player.field_71071_by.field_70462_a) {
            if (cell.func_77969_a(ItemBasicGS.BasicItems.FILLED_PLASMA_CELL.getItemStack())) {
               if (cell.func_190916_E() > 1) {
                  player.func_191521_c(ItemBasicGS.BasicItems.EMPTY_PLASMA_CELL.getItemStack());
                  cell.func_190918_g(1);
               } else {
                  cell.func_77964_b(ItemBasicGS.BasicItems.EMPTY_PLASMA_CELL.getMeta());
               }

               stack.func_77964_b(0);
               break;
            }
         }
      }
   }

   @Override
   public GSUtils.Module_Type getType(ItemStack stack) {
      return GSUtils.Module_Type.TOOLS;
   }

   @Override
   public ItemModule[] getAvailableModules() {
      return null;
   }

   @Override
   public int getModificationCount(ItemStack stack) {
      return 3;
   }
}
