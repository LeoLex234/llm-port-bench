package dev.galacticraftlegacy.galacticraft.common.block;

import dev.galacticraftlegacy.galacticraft.registry.GCBlocks;
import dev.galacticraftlegacy.galacticraft.survival.OxygenSealManager;
import dev.galacticraftlegacy.galacticraft.survival.SpaceEnvironmentRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Collection;

/**
 * 4.0.7 core/blocks/BlockTorchBase.java, BlockUnlitTorch.java and BlockGlowstoneTorch.java.
 * One FACING property (UP or a horizontal side, no DOWN: BlockUnlitTorch:32). The unlit and lit variants rely on
 * oxygen (IOxygenReliantBlock): in a Galacticraft dimension they flip between lit and unlit (:119-130,158-172),
 * elsewhere they fall back to the vanilla torch. The glowstone torch never changes.
 */
public final class LegacyTorchBlock extends Block {
    public static final DirectionProperty FACING = DirectionProperty.create("facing", d -> d != Direction.DOWN);
    // BlockTorchBase.java:20-24 (1.12.2 EAST/WEST wall boxes are named after the torch facing).
    private static final VoxelShape STANDING = Block.box(6.4D, 0.0D, 6.4D, 9.6D, 9.6D, 9.6D);
    private static final VoxelShape WALL_NORTH = Block.box(5.6D, 3.2D, 11.2D, 10.4D, 12.8D, 16.0D);
    private static final VoxelShape WALL_SOUTH = Block.box(5.6D, 3.2D, 0.0D, 10.4D, 12.8D, 4.8D);
    private static final VoxelShape WALL_WEST = Block.box(11.2D, 3.2D, 5.6D, 16.0D, 12.8D, 10.4D);
    private static final VoxelShape WALL_EAST = Block.box(0.0D, 3.2D, 5.6D, 4.8D, 12.8D, 10.4D);

    /** Light = (int) (original float * 15): unlit 0.2F, lit 0.9375F (BlockUnlitTorch:43), glowstone 0.85F (BlockGlowstoneTorch:30). */
    public enum Kind {
        UNLIT(3, true), LIT(14, true), GLOWSTONE(12, false);

        public final int light;
        public final boolean oxygenReliant;

        Kind(int light, boolean oxygenReliant) {
            this.light = light;
            this.oxygenReliant = oxygenReliant;
        }
    }

    private final Kind kind;

    public LegacyTorchBlock(Properties properties, Kind kind) {
        super(properties);
        this.kind = kind;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP));
    }

    public Kind kind() { return kind; }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }

    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case EAST -> WALL_EAST;
            case WEST -> WALL_WEST;
            case SOUTH -> WALL_SOUTH;
            case NORTH -> WALL_NORTH;
            default -> STANDING;
        };
    }

    /** BlockTorchBase.canPlaceAt (:76-79) / canPlaceOn (:81-84). */
    private static boolean canPlaceAt(LevelReader level, BlockPos pos, Direction facing) {
        BlockPos support = pos.relative(facing.getOpposite());
        if (facing.getAxis().isHorizontal()) return level.getBlockState(support).isFaceSturdy(level, support, facing);
        return facing == Direction.UP && Block.canSupportCenter(level, support, Direction.UP);
    }

    @Override public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return canPlaceAt(level, pos, state.getValue(FACING));
    }

    /** BlockTorchBase.getStateForPlacement (:56-66): the clicked face first, then any solid horizontal side. */
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction clicked = context.getClickedFace();
        if (clicked != Direction.DOWN && canPlaceAt(level, pos, clicked)) return defaultBlockState().setValue(FACING, clicked);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (canPlaceAt(level, pos, side)) return defaultBlockState().setValue(FACING, side);
        }
        return null;
    }

    /** neighborChanged -> checkForDrop (:98-117): drops the torch when its support is gone. */
    @Override public BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level,
                                            BlockPos pos, BlockPos neighborPos) {
        return canSurvive(state, level, pos) ? state : Blocks.AIR.defaultBlockState();
    }

    @Override public boolean isRandomlyTicking(BlockState state) { return kind.oxygenReliant; }

    /** updateTick -> checkOxygen (:84-90); setTickRandomly(true) at :41. */
    @Override public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        checkOxygen(level, pos, state);
    }

    @Override public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (kind.oxygenReliant) checkOxygen(level, pos, state);
    }

    @Override public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (!level.isClientSide && kind.oxygenReliant && !old.is(this)) level.scheduleTick(pos, this, 1);
    }

    @Override public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moved) {
        if (!level.isClientSide && kind.oxygenReliant && !level.getBlockTicks().hasScheduledTick(pos, this)) level.scheduleTick(pos, this, 1);
    }

    /** BlockUnlitTorch.checkOxygen (:119-130). */
    private void checkOxygen(ServerLevel level, BlockPos pos, BlockState state) {
        boolean galactic = SpaceEnvironmentRegistry.isRegistered(level.dimension());
        BlockState result = evaluate(state, galactic, galactic && torchHasOxygen(level, pos));
        if (result != state) level.setBlock(pos, result, 2);
    }

    /**
     * The state an oxygen-reliant torch should take. Galactic dimension: lit with oxygen, unlit without
     * (onOxygenAdded/onOxygenRemoved :158-172). Any other dimension: the vanilla torch (:127-128).
     */
    public static BlockState evaluate(BlockState state, boolean galacticDimension, boolean hasOxygen) {
        if (!(state.getBlock() instanceof LegacyTorchBlock torch) || !torch.kind.oxygenReliant) return state;
        Direction facing = state.getValue(FACING);
        if (!galacticDimension) {
            return facing == Direction.UP ? Blocks.TORCH.defaultBlockState()
                : Blocks.WALL_TORCH.defaultBlockState().setValue(net.minecraft.world.level.block.WallTorchBlock.FACING, facing);
        }
        Block target = hasOxygen ? GCBlocks.UNLIT_TORCH_LIT.get() : GCBlocks.UNLIT_TORCH.get();
        return target == state.getBlock() ? state : target.defaultBlockState().setValue(FACING, facing);
    }

    /** OxygenUtil.checkTorchHasOxygen (:156-173): the torch cell or any of its six neighbours holds breathable air. */
    public static boolean torchHasOxygen(ServerLevel level, BlockPos pos) {
        OxygenSealManager manager = OxygenSealManager.get(level);
        if (manager.isBreathable(pos)) return true;
        for (Direction direction : Direction.values()) {
            if (manager.isBreathable(pos.relative(direction))) return true;
        }
        return false;
    }

    /** TickHandlerServer.java:472-485: torches near a changed sealed room re-check after 2 + nextInt(30) ticks. */
    public static void scheduleOxygenChecks(ServerLevel level, Collection<BlockPos> positions) {
        for (BlockPos pos : positions) {
            if (!level.hasChunkAt(pos)) continue;
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof LegacyTorchBlock torch && torch.kind.oxygenReliant) {
                level.scheduleTick(pos, torch, 2 + level.random.nextInt(30));
            }
        }
    }

    /** BlockUnlitTorch.randomDisplayTick (:132-156): smoke, plus a flame on the lit variant. */
    @Override public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (kind == Kind.GLOWSTONE) return;
        Direction facing = state.getValue(FACING);
        double x = pos.getX() + 0.5D, y = pos.getY() + 0.7D, z = pos.getZ() + 0.5D;
        if (facing.getAxis().isHorizontal()) {
            Direction back = facing.getOpposite();
            x += 0.27D * back.getStepX();
            y += 0.22D;
            z += 0.27D * back.getStepZ();
        }
        level.addParticle(ParticleTypes.SMOKE, x, y, z, 0.0D, 0.0D, 0.0D);
        if (kind == Kind.LIT) level.addParticle(ParticleTypes.FLAME, x, y, z, 0.0D, 0.0D, 0.0D);
    }
}
