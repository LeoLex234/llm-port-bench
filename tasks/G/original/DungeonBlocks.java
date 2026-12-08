package galaxyspace.core.prefab.blocks;

import java.util.Random;
import micdoodle8.mods.galacticraft.core.blocks.ISortableBlock;
import micdoodle8.mods.galacticraft.core.util.EnumSortCategoryBlock;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

// $VF: Compiled from DungeonBlocks.java
public class DungeonBlocks extends Block implements ISortableBlock {
   public static final PropertyEnum<DungeonBlocks.EnumDungeonBlocks> BASIC_TYPE = PropertyEnum.func_177709_a("type", DungeonBlocks.EnumDungeonBlocks.class);

   public DungeonBlocks() {
      super(Material.field_151576_e);
      this.func_149663_c("dungeon_blocks");
      this.func_149672_a(SoundType.field_185851_d);
      this.setHarvestLevel("pickaxe", 3);
   }

   @SideOnly(Side.CLIENT)
   public void func_149666_a(CreativeTabs tab, NonNullList<ItemStack> list) {
      for (DungeonBlocks.EnumDungeonBlocks blockBasic : DungeonBlocks.EnumDungeonBlocks.values()) {
         list.add(new ItemStack(this, 1, blockBasic.getMeta()));
      }
   }

   public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world, BlockPos pos, EntityPlayer player) {
      return new ItemStack(Item.func_150898_a(this), 1, this.func_176201_c(state));
   }

   public Item func_180660_a(IBlockState state, Random rand, int fortune) {
      DungeonBlocks.EnumDungeonBlocks type = (DungeonBlocks.EnumDungeonBlocks)state.func_177229_b(BASIC_TYPE);
      switch (type) {
         default:
            return Item.func_150898_a(this);
      }
   }

   public int func_180651_a(IBlockState state) {
      DungeonBlocks.EnumDungeonBlocks type = (DungeonBlocks.EnumDungeonBlocks)state.func_177229_b(BASIC_TYPE);
      switch (type) {
         default:
            return this.func_176201_c(state);
      }
   }

   @Override
   public EnumSortCategoryBlock getCategory(int meta) {
      return EnumSortCategoryBlock.GENERAL;
   }

   public boolean isSideSolid(IBlockState base_state, IBlockAccess world, BlockPos pos, EnumFacing side) {
      return true;
   }

   public boolean func_149637_q(IBlockState state) {
      return true;
   }

   public boolean func_149662_c(IBlockState state) {
      return true;
   }

   public boolean func_149686_d(IBlockState state) {
      return false;
   }

   public boolean func_149730_j(IBlockState state) {
      return false;
   }

   public BlockRenderLayer func_180664_k() {
      return BlockRenderLayer.CUTOUT_MIPPED;
   }

   public BlockFaceShape func_193383_a(IBlockAccess worldIn, IBlockState state, BlockPos pos, EnumFacing face) {
      return BlockFaceShape.SOLID;
   }

   public IBlockState func_176203_a(int meta) {
      return this.func_176223_P().func_177226_a(BASIC_TYPE, DungeonBlocks.EnumDungeonBlocks.byMetadata(meta));
   }

   public int func_176201_c(IBlockState state) {
      return ((DungeonBlocks.EnumDungeonBlocks)state.func_177229_b(BASIC_TYPE)).getMeta();
   }

   protected BlockStateContainer func_180661_e() {
      return new BlockStateContainer(this, new IProperty[]{BASIC_TYPE});
   }

   // $VF: Compiled from DungeonBlocks.java
   public enum EnumDungeonBlocks implements IStringSerializable {
      CERES_BRICKS(0, "ceres_bricks"),
      IO_BRICKS(1, "io_bricks");

      private final int meta;
      private final String name;
      private static final DungeonBlocks.EnumDungeonBlocks[] values = values();

      EnumDungeonBlocks(int meta, String name) {
         this.meta = meta;
         this.name = name;
      }

      public int getMeta() {
         return this.meta;
      }

      public static DungeonBlocks.EnumDungeonBlocks byMetadata(int meta) {
         return values[meta % values.length];
      }

      public String func_176610_l() {
         return this.name;
      }
   }
}
