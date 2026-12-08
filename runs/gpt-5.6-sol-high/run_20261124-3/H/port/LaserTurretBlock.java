package dev.galacticraftlegacy.galacticraft.common.block;

import dev.galacticraftlegacy.galacticraft.common.blockentity.LaserTurretBlockEntity;
import dev.galacticraftlegacy.galacticraft.common.menu.LaserTurretMenu;
import dev.galacticraftlegacy.galacticraft.registry.GCBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;

/** BlockLaserTurret and its BlockMulti proxy, following the cryogenic chamber part pattern. */
public final class LaserTurretBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 1);

    public LaserTurretBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, 0));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING, PART); }
    public static BlockPos base(BlockState state, BlockPos pos) { return pos.below(state.getValue(PART)); }
    // TileEntityLaserTurret:636-641 deliberately omits the proxy at the top build layer.
    public static boolean canPlace(Level level, BlockPos pos) {
        return level.isOutsideBuildHeight(pos.above()) || level.getBlockState(pos.above()).canBeReplaced();
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return canPlace(context.getLevel(), context.getClickedPos())
            ? defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()) : null;
    }
    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        if (!level.isOutsideBuildHeight(pos.above())) level.setBlock(pos.above(), state.setValue(PART, 1), 3);
        if (placer != null && level.getBlockEntity(pos) instanceof LaserTurretBlockEntity turret) {
            turret.setOwner(placer.getUUID(), placer.getName().getString());
            turret.addPlayer(placer.getName().getString());
        }
    }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PART) == 0 ? new LaserTurretBlockEntity(pos, state) : null;
    }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, GCBlockEntities.LASER_TURRET.get(),
            (world, pos, block, turret) -> { if (world.isClientSide) turret.clientTick(); else turret.serverTick(); });
    }
    @Override public RenderShape getRenderShape(BlockState state) { return state.getValue(PART) == 0 ? RenderShape.MODEL : RenderShape.INVISIBLE; }
    @Override public int getLightBlock(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos) { return 0; }
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player instanceof ServerPlayer server && level.getBlockEntity(base(state, pos)) instanceof LaserTurretBlockEntity turret) openMenu(server, turret);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    public static void openMenu(ServerPlayer player, LaserTurretBlockEntity turret) {
        NetworkHooks.openScreen(player, new SimpleMenuProvider((id, inventory, owner) -> new LaserTurretMenu(id, inventory, turret),
            net.minecraft.network.chat.Component.translatable("block.galacticraftplanets.laser_turret")),
            buffer -> { buffer.writeBlockPos(turret.getBlockPos()); buffer.writeNbt(turret.getUpdateTag()); });
    }
    @Override public java.util.List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        return state.getValue(PART) == 0 ? java.util.List.of(new ItemStack(asItem())) : java.util.List.of();
    }
    @Override public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && state.getValue(PART) != 0) level.destroyBlock(base(state, pos), !player.getAbilities().instabuild, player);
        super.playerWillDestroy(level, pos, state, player);
    }
    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide) {
            if (state.getValue(PART) == 0) {
                if (level.getBlockEntity(pos) instanceof LaserTurretBlockEntity turret) Block.popResource(level, pos, turret.battery.getStackInSlot(0));
                super.onRemove(state, level, pos, next, moving);
                BlockState part = level.getBlockState(pos.above());
                if (part.is(this) && part.getValue(PART) == 1) level.removeBlock(pos.above(), false);
                return;
            }
            BlockPos owner = base(state, pos);
            if (level.getBlockEntity(owner) instanceof LaserTurretBlockEntity) level.destroyBlock(owner, true);
        }
        super.onRemove(state, level, pos, next, moving);
    }
}
