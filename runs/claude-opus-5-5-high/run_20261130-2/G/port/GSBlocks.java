package dev.galacticraftlegacy.galaxyspace.registry;

import dev.galacticraftlegacy.galaxyspace.GalaxySpaceLegacy;
import dev.galacticraftlegacy.galaxyspace.common.block.GSWorldPlants;
import dev.galacticraftlegacy.galacticraft.common.machine.MachineKind;
import dev.galacticraftlegacy.galaxyspace.common.GSFormalMachineBlock;
import dev.galacticraftlegacy.galaxyspace.common.GSMachineBlock;
import dev.galacticraftlegacy.galaxyspace.common.GSMachineKind;
import dev.galacticraftlegacy.galaxyspace.common.GSPowerBlock;
import dev.galacticraftlegacy.galaxyspace.common.GSPowerKind;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.GrassBlock;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.EnumMap;

public final class GSBlocks {
    public static final DeferredRegister<Block> BLOCKS =
        DeferredRegister.create(ForgeRegistries.BLOCKS, GalaxySpaceLegacy.MOD_ID);
    public static final Map<GSPowerKind, RegistryObject<Block>> POWER_BLOCKS = powerBlocks();
    public static final RegistryObject<GSPowerBlock.Part> POWER_PART = BLOCKS.register("power_machine_part",
        () -> new GSPowerBlock.Part(BlockBehaviour.Properties.of().strength(1F).sound(SoundType.METAL).noOcclusion().noLootTable()));

    public static final Map<GSMachineKind, RegistryObject<Block>> MACHINES = machineBlocks();

    public static final RegistryObject<Block> NATURAL_GAS = BLOCKS.register("naturegas_block",
        () -> new dev.galacticraftlegacy.galaxyspace.common.block.GSNaturalGasBlock(
            BlockBehaviour.Properties.of().noCollission().noOcclusion().replaceable().noLootTable()));

    private static Map<GSMachineKind, RegistryObject<Block>> machineBlocks() {
        var blocks = new EnumMap<GSMachineKind, RegistryObject<Block>>(GSMachineKind.class);
        for (GSMachineKind kind : GSMachineKind.values()) {
            blocks.put(kind, BLOCKS.register(kind.id, () -> new GSMachineBlock(kind,
                BlockBehaviour.Properties.of().strength(1F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion())));
        }
        return Collections.unmodifiableMap(blocks);
    }

    private static Map<GSPowerKind, RegistryObject<Block>> powerBlocks() {
        var blocks = new EnumMap<GSPowerKind, RegistryObject<Block>>(GSPowerKind.class);
        for (GSPowerKind kind : GSPowerKind.values()) {
            blocks.put(kind, BLOCKS.register(kind.id, () -> {
                var properties = BlockBehaviour.Properties.of().strength(kind.slots == 0 ? 2F : 1F)
                    .sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion();
                return switch (kind) {
                    case SINGLE_SOLARPANEL -> new GSPowerBlock.MiniPanel(1, properties);
                    case MODERN_SINGLE_SOLARPANEL -> new GSPowerBlock.MiniPanel(2, properties);
                    case MODERN_STORAGE_MODULE, OXYGEN_STORAGE_MODULE -> new GSPowerBlock.Storage(kind, properties);
                    default -> new GSPowerBlock(kind, properties);
                };
            }));
        }
        return Collections.unmodifiableMap(blocks);
    }

    public static final RegistryObject<Block> FUTURE_GLASS_BASIC=BLOCKS.register("futureglass_none",()->new net.minecraft.world.level.block.GlassBlock(
        BlockBehaviour.Properties.copy(Blocks.GLASS).strength(.2F).isValidSpawn((state,level,pos,type)->false)
            .isRedstoneConductor((state,level,pos)->false).isSuffocating((state,level,pos)->false).isViewBlocking((state,level,pos)->false)));
    // Declared before FUTURE_GLASS_COLORED / DECO_METALS: static initializers run in source order.
    /** EnumBlockFutureGlass metadata 0-15 order (BlockFutureGlasses.java:93-108); "magneta" is the original spelling. */
    public static final java.util.List<String> FUTURE_GLASS_COLORS = java.util.List.of("black", "red", "green", "brown", "blue",
        "purple", "cyan", "lightgray", "gray", "pink", "lime", "yellow", "lightblue", "magneta", "orange", "white");
    /** EnumBlockDecoMetals metadata 0-9 order (BlockDecoMetals.java:74-83). */
    public static final java.util.List<String> DECO_METAL_IDS = java.util.List.of("deco_cobaltum_1", "deco_magnesium_1",
        "deco_nickel_1", "deco_copper_1", "deco_cobaltum_2", "deco_magnesium_2", "deco_nickel_2", "deco_copper_2",
        "deco_aluminum_1", "deco_aluminum_2");
    /** BlockFutureGlasses (GSBlocks:98): sixteen dye variants, hardness 0.2 / resistance 1.0, silk-touch only, translucent layer. */
    public static final Map<String, RegistryObject<Block>> FUTURE_GLASS_COLORED = futureGlassColored();
    /** BlockDecoMetals (GSBlocks:95): ten variants, hardness 1.0, stone sound, pickaxe harvest level 2. */
    public static final Map<String, RegistryObject<Block>> DECO_METALS = decoMetals();
    public static final RegistryObject<Block> BASIC_FRAME = BLOCKS.register("basic_frame",()->new Block(BlockBehaviour.Properties.of().strength(1).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> ADVANCE_FRAME = BLOCKS.register("advance_frame",()->new Block(BlockBehaviour.Properties.of().strength(1).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> MODERN_FRAME = BLOCKS.register("modern_frame",()->new Block(BlockBehaviour.Properties.of().strength(1).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> MODIFICATION_TABLE = BLOCKS.register("modification_table",
        ()->new dev.galacticraftlegacy.galaxyspace.common.GSModificationTableBlock(BlockBehaviour.Properties.of().strength(1).sound(SoundType.METAL)));
    public static final RegistryObject<Block> CERES_BOSS_SPAWNER = BLOCKS.register("ceres_boss_spawner",
        () -> new dev.galacticraftlegacy.galaxyspace.common.GSDungeonBossSpawnerBlock(
            BlockBehaviour.Properties.of().strength(-1.0F, 3600000.0F).noCollission().noOcclusion()));
    public static final RegistryObject<Block> IO_BOSS_SPAWNER = BLOCKS.register("io_boss_spawner",
        () -> new dev.galacticraftlegacy.galaxyspace.common.GSDungeonBossSpawnerBlock(
            BlockBehaviour.Properties.of().strength(-1.0F, 3600000.0F).noCollission().noOcclusion()));
    public static final RegistryObject<Block> TREASURE_T4 = BLOCKS.register("treasure_t4",
        () -> new dev.galacticraftlegacy.galaxyspace.common.GSDungeonTreasureBlock(4,
            BlockBehaviour.Properties.of().strength(-1.0F, 3600000.0F).noOcclusion()));
    public static final RegistryObject<Block> TREASURE_T5 = BLOCKS.register("treasure_t5",
        () -> new dev.galacticraftlegacy.galaxyspace.common.GSDungeonTreasureBlock(5,
            BlockBehaviour.Properties.of().strength(-1.0F, 3600000.0F).noOcclusion()));

    public static final RegistryObject<Block> PHASE2_TEST_BLOCK = BLOCKS.register(
        "phase2_test_block",
        () -> new Block(BlockBehaviour.Properties.of().strength(3.0F, 6.0F).requiresCorrectToolForDrops())
    );

    // Legacy galaxyspace:mercuryblocks metadata 0-5.
    public static final RegistryObject<Block> MERCURY_SURFACE = stone("mercury_surface");
    public static final RegistryObject<Block> MERCURY_SUBSURFACE = stone("mercury_subsurface");
    public static final RegistryObject<Block> MERCURY_STONE = stone("mercury_stone");
    public static final RegistryObject<Block> MERCURY_NICKEL_ORE = stone("mercury_nickel_ore");
    public static final RegistryObject<Block> MERCURY_IRON_ORE = stone("mercury_iron_ore");
    public static final RegistryObject<Block> MERCURY_MAGNESIUM_ORE = stone("mercury_magnesium_ore");

    // Legacy galaxyspace:ceresblocks metadata 0-1.
    public static final RegistryObject<Block> CERES_GRUNT = stone("ceres_grunt");
    public static final RegistryObject<Block> CERES_SUBGRUNT = stone("ceres_subgrunt");
    public static final RegistryObject<Block> CERES_DUNGEON_TOP = BLOCKS.register("ceres_dungeon_top",
        () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).sound(SoundType.STONE)
            .strength(3.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> CERES_DUNGEON_FLOOR = BLOCKS.register("ceres_dungeon_floor",
        () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).sound(SoundType.STONE)
            .strength(3.0F).requiresCorrectToolForDrops()));
    // Legacy galaxyspace:dungeon_blocks metadata 0-1 (DungeonBlocks.java:114-115, GSBlocks.java:131,185).
    public static final RegistryObject<Block> CERES_BRICKS = dungeonBricks("ceres_bricks");
    public static final RegistryObject<Block> IO_BRICKS = dungeonBricks("io_bricks");
    public static final Map<MachineKind, RegistryObject<GSFormalMachineBlock>> PHASE6_MACHINES = phase6Machines();

    public static final Map<String, RegistryObject<Block>> PHASE4_BLOCKS = phase4Blocks("""
        callisto_grunt=STONE
        callisto_stone=STONE
        enceladus_snow=ICE
        enceladus_grunt=STONE
        enceladus_coal_ore=ORE
        europa_grunt=STONE
        europa_stone=STONE
        europa_brown_ice=ICE
        europa_emerald_ore=ORE
        europa_silicon_ore=ORE
        europa_aluminum_ore=ORE
        europa_surface_ice_2=ICE
        ganymede_grunt=STONE
        ganymede_stone=STONE
        ganymede_magnesium_ore=ORE
        ganymede_titanium_ore=ORE
        io_grunt=STONE
        io_stone=STONE
        io_ash=DIRT
        io_copper_ore=ORE
        io_sulfur_ore=ORE
        io_volcanic_ore=ORE
        io_top=DUNGEON
        io_floor=DUNGEON
        io_dungeon_bricks=DUNGEON
        miranda_grunt=STONE
        miranda_subgrunt=STONE
        miranda_stone=STONE
        miranda_iron_ore=ORE
        miranda_dolomite_ore=ORE
        miranda_diamond_ore=ORE
        miranda_quartz_ore=ORE
        miranda_cobalt_ore=ORE
        miranda_nickel_ore=ORE
        miranda_grunt_2=STONE
        miranda_grunt_3=STONE
        miranda_subgrunt_2=STONE
        miranda_subgrunt_3=STONE
        miranda_stone_2=STONE
        miranda_stone_3=STONE
        miranda_ice=ICE
        phobos_regolite=STONE
        phobos_stone=STONE
        phobos_iron_ore=ORE
        phobos_meteoriciron_ore=ORE
        phobos_nickel_ore=ORE
        phobos_desh_ore=ORE
        titan_grunt=STONE
        titan_subgrunt=STONE
        titan_stone=STONE
        titan_sapphire_ore=ORE
        titan_emerald_ore=ORE
        titan_diamond_ore=ORE
        titan_coal_ore=ORE
        titan_lapis_ore=ORE
        titan_redstone_ore=ORE
        triton_grunt=STONE
        triton_subgrunt=STONE
        triton_stone=STONE
        ceres_dolomite_ore=ORE
        ceres_meteoriciron_ore=ORE
        haumea_ground=STONE
        haumea_stone=STONE
        haumea_cobblestone=STONE
        haumea_aluminum_ore=ORE
        mars_diamond=ORE
        mars_gold=ORE
        mars_coal=ORE
        mars_redstone=ORE
        mars_silicon=ORE
        mars_aluminum=ORE
        cobalt_block=METAL
        nickel_block=METAL
        magnesium_block=METAL
        cobaltum_ore=ORE
        nickel_ore=ORE
        uranium_ore=ORE
        oxygen_ice=ICE
        nitrogen_ice=ICE
        methane_ice=ICE
        hydrogen_ice=ICE
        dry_ice=ICE
        pluto_grunt_1=STONE
        pluto_grunt_2=STONE
        pluto_grunt_3=STONE
        pluto_grunt_4=STONE
        pluto_subgrunt=STONE
        pluto_stone=STONE
        """);

    /** Metadata-split terrain and ore blocks proved by the four production Phase 14 providers. */
    public static final Map<String, RegistryObject<Block>> PHASE14_BLOCKS = phase4Blocks("""
        proxima_b_surface=STONE
        proxima_b_subsurface=STONE
        proxima_b_stone=STONE
        proxima_b_ice_surface=ICE
        proxima_b_ash_rock=STONE
        proxima_b_gold_ore=ORE
        proxima_b_tin_ore=ORE
        proxima_b_copper_ore=ORE
        proxima_b_coal_ore=ORE
        proxima_b_silicon_ore=ORE
        proxima_b_diamond_ore=ORE
        proxima_b_rocky_surface=STONE
        proxima_b_mushroom_skin=DIRT
        proxima_b_mushroom_geyser=DIRT
        proxima_b_mud=DIRT
        barnarda_c_dirt=DIRT
        barnarda_c_grass=GRASS
        barnarda_c_stone=STONE
        barnarda_c_sandstone=STONE
        barnarda_c_dirt_1=DIRT
        barnarda_c_cobblestone=STONE
        barnarda_c_stone_bricks=STONE
        barnarda_c_oak_planks=WOOD
        barnarda_c_sand=SAND
        barnarda_c_coal_ore=ORE
        barnarda_c_iron_ore=ORE
        barnarda_c_gold_ore=ORE
        barnarda_c_redstone_ore=ORE
        barnarda_c_lapis_ore=ORE
        barnarda_c_diamond_ore=ORE
        barnarda_c_silicon_ore=ORE
        barnarda_c_copper_ore=ORE
        barnarda_c_tin_ore=ORE
        barnarda_c_aluminum_ore=ORE
        barnarda_c_quartz_ore=ORE
        barnarda_c_cobaltum_ore=ORE
        barnarda_c_nickel_ore=ORE
        barnarda_c1_snowy_surface=DIRT
        barnarda_c1_snowy_subsurface=DIRT
        barnarda_c1_icy_subsurface=ICE
        barnarda_c1_stone=STONE
        barnarda_c1_onyx_ore=ORE
        barnarda_c1_iron_ore=ORE
        barnarda_c1_copper_ore=ORE
        barnarda_c1_tin_ore=ORE
        tauceti_f_dirt=DIRT
        tauceti_f_grass=GRASS
        tauceti_f_stone=STONE
        """);

    private GSBlocks() {
    }

    public static final Map<String, RegistryObject<Block>> WORLD_BLOCKS = GSWorldBlocks.register(BLOCKS);

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
    }

    private static RegistryObject<Block> stone(String id) {
        return BLOCKS.register(id, () -> new Block(BlockBehaviour.Properties.copy(Blocks.STONE)));
    }

    /**
     * DungeonBlocks: rock material, stone sound (DungeonBlocks.java:34-36), hardness 1.0 (GSBlocks.java:131),
     * pickaxe level 3 (DungeonBlocks.java:37, tags in GSDataGenerators). isFullCube is false
     * (DungeonBlocks.java:84-86), so 1.12 neither suffocates nor conducts redstone; it stays opaque and side-solid
     * (DungeonBlocks.java:72-82, 96-98). The cutout-mipped layer (DungeonBlocks.java:92-94) is set in the models.
     */
    private static RegistryObject<Block> dungeonBricks(String id) {
        return BLOCKS.register(id, () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
            .sound(SoundType.STONE).strength(1.0F).requiresCorrectToolForDrops()
            .isRedstoneConductor((state, level, pos) -> false).isSuffocating((state, level, pos) -> false)));
    }

    private static Map<String, RegistryObject<Block>> futureGlassColored() {
        Map<String, RegistryObject<Block>> result = new LinkedHashMap<>();
        for (String color : FUTURE_GLASS_COLORS) {
            String id = "futureglass_" + color;
            result.put(id, BLOCKS.register(id, () -> new net.minecraft.world.level.block.GlassBlock(
                BlockBehaviour.Properties.copy(Blocks.GLASS).strength(.2F).isValidSpawn((state, level, pos, type) -> false)
                    .isRedstoneConductor((state, level, pos) -> false).isSuffocating((state, level, pos) -> false)
                    .isViewBlocking((state, level, pos) -> false))));
        }
        return Collections.unmodifiableMap(result);
    }

    private static Map<String, RegistryObject<Block>> decoMetals() {
        Map<String, RegistryObject<Block>> result = new LinkedHashMap<>();
        for (String id : DECO_METAL_IDS) {
            result.put(id, BLOCKS.register(id, () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                .sound(SoundType.STONE).strength(1.0F).requiresCorrectToolForDrops())));
        }
        return Collections.unmodifiableMap(result);
    }

    private static Map<MachineKind, RegistryObject<GSFormalMachineBlock>> phase6Machines() {
        Map<MachineKind, RegistryObject<GSFormalMachineBlock>> result = new EnumMap<>(MachineKind.class);
        for (MachineKind kind : MachineKind.values()) {
            if (!kind.owner().equals(GalaxySpaceLegacy.MOD_ID) || kind.phase() != 6) continue;
            result.put(kind, BLOCKS.register(kind.id(), () -> new GSFormalMachineBlock(kind,
                BlockBehaviour.Properties.of().mapColor(MapColor.METAL).sound(SoundType.METAL)
                    .strength(4.0F, 8.0F).requiresCorrectToolForDrops())));
        }
        return Collections.unmodifiableMap(result);
    }

    private static Map<String, RegistryObject<Block>> phase4Blocks(String specifications) {
        Map<String, RegistryObject<Block>> result = new LinkedHashMap<>();
        specifications.lines().map(String::trim).filter(line -> !line.isEmpty()).forEach(line -> {
            String[] parts = line.split("=", 2);
            BlockProfile profile = BlockProfile.valueOf(parts[1]);
            String id = parts[0];
            result.put(id, BLOCKS.register(id, () -> {
                if (id.equals("barnarda_c_grass")) return new GSWorldPlants.SurfaceGrass(false);
                if (id.equals("barnarda_c_dirt")) return new GSWorldPlants.BarnardaDirt(profile.properties());
                if (id.startsWith("pluto_grunt_")) return new Block(profile.properties().strength(3F));
                return profile.create();
            }));
        });
        return Collections.unmodifiableMap(result);
    }

    private enum BlockProfile {
        STONE, ORE, DIRT, METAL, ICE, DUNGEON, WOOD, SAND, GRASS;

        private Block create() {
            return switch (this) {
                case SAND -> new FallingBlock(properties());
                case GRASS -> new GrassBlock(properties().randomTicks());
                default -> new Block(properties());
            };
        }

        private BlockBehaviour.Properties properties() {
            return switch (this) {
                case STONE -> BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                    .sound(SoundType.STONE).strength(1.5F, 6.0F).requiresCorrectToolForDrops();
                case ORE -> BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                    .sound(SoundType.STONE).strength(3.0F, 3.0F).requiresCorrectToolForDrops();
                case DIRT -> BlockBehaviour.Properties.of().mapColor(MapColor.DIRT)
                    .sound(SoundType.GRAVEL).strength(0.5F);
                case METAL -> BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
                    .sound(SoundType.METAL).strength(5.0F, 6.0F).requiresCorrectToolForDrops();
                case ICE -> BlockBehaviour.Properties.of().mapColor(MapColor.ICE)
                    .sound(SoundType.GLASS).strength(0.5F).friction(0.98F).requiresCorrectToolForDrops();
                case DUNGEON -> BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                    .sound(SoundType.STONE).strength(4.0F, 40.0F).requiresCorrectToolForDrops();
                case WOOD -> BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
                    .sound(SoundType.WOOD).strength(2.0F, 3.0F);
                case SAND -> BlockBehaviour.Properties.of().mapColor(MapColor.SAND)
                    .sound(SoundType.SAND).strength(0.5F);
                case GRASS -> BlockBehaviour.Properties.of().mapColor(MapColor.GRASS)
                    .sound(SoundType.GRASS).strength(0.6F);
            };
        }
    }
}
