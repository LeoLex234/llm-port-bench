package dev.galacticraftlegacy.galaxyspace.registry;

import dev.galacticraftlegacy.galaxyspace.GalaxySpaceLegacy;
import dev.galacticraftlegacy.galaxyspace.common.GSArmorMaterials;
import dev.galacticraftlegacy.galaxyspace.common.GSAnimalCageItem;
import dev.galacticraftlegacy.galaxyspace.common.GSDungeonKeyItem;
import dev.galacticraftlegacy.galaxyspace.common.GSGasExtractorItem;
import dev.galacticraftlegacy.galaxyspace.common.GSGeologicalScannerItem;
import dev.galacticraftlegacy.galaxyspace.common.GSGuideBookItem;
import dev.galacticraftlegacy.galaxyspace.common.GSKitItem;
import dev.galacticraftlegacy.galaxyspace.common.ItemJetpack;
import dev.galacticraftlegacy.galaxyspace.common.ItemFluidCanisterGS;
import dev.galacticraftlegacy.galaxyspace.common.ItemGSOxygenTank;
import dev.galacticraftlegacy.galaxyspace.common.ItemPlasmaAxe;
import dev.galacticraftlegacy.galaxyspace.common.ItemPlasmaPickaxe;
import dev.galacticraftlegacy.galaxyspace.common.ItemPlasmaSword;
import dev.galacticraftlegacy.galaxyspace.common.ItemSpaceSuit;
import dev.galacticraftlegacy.galaxyspace.common.ItemSpaceSuitLight;
import dev.galacticraftlegacy.galaxyspace.common.ItemSpaceSuitTier1;
import dev.galacticraftlegacy.galaxyspace.common.ItemThermalPaddingBase;
import dev.galacticraftlegacy.galacticraft.common.item.BatteryItem;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorItem.Type;
import java.util.List;
import dev.galacticraftlegacy.galacticraft.common.machine.MachineKind;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;
import dev.galacticraftlegacy.galacticraft.registry.GCFluids;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.EnumMap;

public final class GSItems {
    public static final DeferredRegister<Item> ITEMS =
        DeferredRegister.create(ForgeRegistries.ITEMS, GalaxySpaceLegacy.MOD_ID);
    public static final RegistryObject<Item> BASIC_FRAME = blockItem("basic_frame",GSBlocks.BASIC_FRAME);
    public static final RegistryObject<ItemSpaceSuit> SPACE_SUIT_HELMET = suit("space_suit_head", Type.HELMET, false);
    public static final RegistryObject<ItemSpaceSuit> SPACE_SUIT_BODY = suit("space_suit_chest", Type.CHESTPLATE, false);
    public static final RegistryObject<ItemSpaceSuit> SPACE_SUIT_LEGGINS = suit("space_suit_legs", Type.LEGGINGS, false);
    public static final RegistryObject<ItemSpaceSuit> SPACE_SUIT_BOOTS = suit("space_suit_feet", Type.BOOTS, false);
    public static final RegistryObject<ItemSpaceSuit> SPACE_SUIT_LIGHT_HELMET = suit("space_suit_light_head", Type.HELMET, true);
    public static final RegistryObject<ItemSpaceSuit> SPACE_SUIT_LIGHT_BODY = suit("space_suit_light_chest", Type.CHESTPLATE, true);
    public static final RegistryObject<ItemSpaceSuit> SPACE_SUIT_LIGHT_LEGGINS = suit("space_suit_light_legs", Type.LEGGINGS, true);
    public static final RegistryObject<ItemSpaceSuit> SPACE_SUIT_LIGHT_BOOTS = suit("space_suit_light_feet", Type.BOOTS, true);
    public static final List<RegistryObject<ItemSpaceSuit>> SPACE_SUITS = List.of(SPACE_SUIT_HELMET, SPACE_SUIT_BODY,
        SPACE_SUIT_LEGGINS, SPACE_SUIT_BOOTS, SPACE_SUIT_LIGHT_HELMET, SPACE_SUIT_LIGHT_BODY,
        SPACE_SUIT_LIGHT_LEGGINS, SPACE_SUIT_LIGHT_BOOTS);
    public static final RegistryObject<ItemThermalPaddingBase> THERMAL_PADDING_3 =
        ITEMS.register("thermal_padding_t3", () -> new ItemThermalPaddingBase(3));
    public static final RegistryObject<ItemThermalPaddingBase> THERMAL_PADDING_4 =
        ITEMS.register("thermal_padding_t4", () -> new ItemThermalPaddingBase(4));
    public static final RegistryObject<Item> ICE_BUCKET = ITEMS.register("ice_bucket", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<ItemJetpack> JETPACK = ITEMS.register("jetpack", ItemJetpack::new);
    public static final RegistryObject<BatteryItem> ADVANCED_BATTERY =
        ITEMS.register("advanced_battery", () -> new BatteryItem(new Item.Properties(), 60000, 200));
    public static final RegistryObject<ArmorItem> COBALT_HELMET = cobalt("cobalt_helmet", Type.HELMET);
    public static final RegistryObject<ArmorItem> COBALT_CHEST = cobalt("cobalt_chest", Type.CHESTPLATE);
    public static final RegistryObject<ArmorItem> COBALT_LEGS = cobalt("cobalt_legs", Type.LEGGINGS);
    public static final RegistryObject<ArmorItem> COBALT_BOOTS = cobalt("cobalt_boots", Type.BOOTS);

    public static final RegistryObject<Item> COBALT_SWORD = ITEMS.register("cobalt_sword",
        () -> new SwordItem(GSToolTiers.COBALT, 3, -2.4F, new Item.Properties()));
    public static final RegistryObject<Item> COBALT_AXE = ITEMS.register("cobalt_axe",
        () -> new AxeItem(GSToolTiers.COBALT, GSToolTiers.COBALT.getAttackDamageBonus(), -3F, new Item.Properties()));
    public static final RegistryObject<Item> COBALT_SPADE = ITEMS.register("cobalt_spade",
        () -> new ShovelItem(GSToolTiers.COBALT, 1.5F, -3F, new Item.Properties()));
    public static final RegistryObject<Item> COBALT_HOE = ITEMS.register("cobalt_hoe",
        () -> new HoeItem(GSToolTiers.COBALT, -2, -1F, new Item.Properties()));
    public static final RegistryObject<Item> COBALT_PICKAXE = ITEMS.register("cobalt_pickaxe",
        () -> new PickaxeItem(GSToolTiers.COBALT, 1, -2.8F, new Item.Properties()));
    public static final RegistryObject<Item> PLASMA_SWORD = ITEMS.register("plasma_sword", ItemPlasmaSword::new);
    public static final RegistryObject<Item> PLASMA_AXE = ITEMS.register("plasma_axe", ItemPlasmaAxe::new);
    public static final RegistryObject<Item> PLASMA_PICKAXE = ITEMS.register("plasma_pickaxe", ItemPlasmaPickaxe::new);

    public static final RegistryObject<BatteryItem> MODERN_BATTERY = battery("modern_battery", 120000);
    public static final RegistryObject<BatteryItem> EXTRA_BATTERY = battery("extra_battery", 180000);
    public static final RegistryObject<BatteryItem> ULTIMATE_BATTERY = battery("ultimate_battery", 300000);

    public static final RegistryObject<ItemFluidCanisterGS> HYDROGEN_CANISTER = ITEMS.register("hydrogen_canister",
        () -> new ItemFluidCanisterGS(GCFluids.CORE.get("hydrogen").source()));
    public static final RegistryObject<ItemFluidCanisterGS> ETHANE_CANISTER = canister("ethane_canister", "ethane");
    public static final RegistryObject<ItemFluidCanisterGS> EM_CANISTER = canister("em_canister", "liquidethanemethane");
    public static final RegistryObject<ItemFluidCanisterGS> HELIUM_CANISTER = canister("helium_canister", "helium3");
    public static final RegistryObject<ItemFluidCanisterGS> HH_CANISTER = canister("hh_canister", "heliumhydrogen");
    public static final RegistryObject<ItemFluidCanisterGS> NATUREGAS_CANISTER = canister("naturegas_canister", "naturegas");
    public static final List<RegistryObject<ItemFluidCanisterGS>> GAS_CANISTERS =
        List.of(HYDROGEN_CANISTER, ETHANE_CANISTER, EM_CANISTER, HELIUM_CANISTER, HH_CANISTER, NATUREGAS_CANISTER);

    public static final RegistryObject<ItemGSOxygenTank> OXYGEN_TANK_4 = oxygenTank("oxygen_tank_4", 3500, false);
    public static final RegistryObject<ItemGSOxygenTank> OXYGEN_TANK_5 = oxygenTank("oxygen_tank_5", 4000, false);
    public static final RegistryObject<ItemGSOxygenTank> OXYGEN_TANK_6 = oxygenTank("oxygen_tank_6", 4500, false);
    public static final RegistryObject<ItemGSOxygenTank> OXYGEN_TANK_EPP_1 = oxygenTank("oxygen_tank_epp_1", 2500, true);
    public static final List<RegistryObject<ItemGSOxygenTank>> OXYGEN_TANKS =
        List.of(OXYGEN_TANK_4, OXYGEN_TANK_5, OXYGEN_TANK_6, OXYGEN_TANK_EPP_1);

    public static final RegistryObject<Item> SCHEMATIC_OXYGEN_TANK = singleItem("schematic_oxygen_tank");
    public static final RegistryObject<Item> WOLF_THERMAL_SUIT = singleItem("wolf_thermal_suit");
    public static final RegistryObject<Item> MODULE_ELECTROLYSE = machineUpgrade("module_electrolyse");
    public static final RegistryObject<Item> MODULE_EXPANDER = machineUpgrade("module_expander");
    public static final RegistryObject<Item> MODULE_STABILISER = machineUpgrade("module_stabiliser");

    public static final RegistryObject<Item> MODULE_SPEED = ITEMS.register("module_speed",()->new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> MODULE_ENERGY = ITEMS.register("module_energy",()->new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> MODULE_SMALL_FUELCANISTER=item("module_small_fuelcanister");
    public static final RegistryObject<Item> MODULE_LANDER_3=item("module_lander_3");
    /** ROCKET_MODULES metadata 0 and 1; metadata 1 is an ingredient of the GS tier-2 rocket page. */
    public static final RegistryObject<Item> MODULE_LANDER_1=item("module_lander_1");
    public static final RegistryObject<Item> MODULE_LANDER_2=item("module_lander_2");
    public static final RegistryObject<Item> SCHEMATIC_BOX=ITEMS.register("schematic_box",
        ()->new dev.galacticraftlegacy.galaxyspace.common.GSSchematicBoxItem(new Item.Properties()));
    public static final Map<Integer,RegistryObject<Item>> PART_SCHEMATICS=partSchematics();
    public static final RegistryObject<Item> FUTURE_GLASS_BASIC=blockItem("futureglass_none",GSBlocks.FUTURE_GLASS_BASIC);
    public static final Map<String,RegistryObject<Item>> FUTURE_GLASS_COLORED_ITEMS=blockItems(GSBlocks.FUTURE_GLASS_COLORED);
    public static final Map<String,RegistryObject<Item>> DECO_METAL_ITEMS=blockItems(GSBlocks.DECO_METALS);
    public static final Map<String,RegistryObject<Item>> ROCKET_ASSEMBLY_ITEMS=rocketAssemblyItems();
    public static final RegistryObject<Item> ADVANCE_FRAME = blockItem("advance_frame",GSBlocks.ADVANCE_FRAME);
    public static final RegistryObject<Item> MODERN_FRAME = blockItem("modern_frame",GSBlocks.MODERN_FRAME);
    public static final RegistryObject<Item> MODIFICATION_TABLE = blockItem("modification_table",GSBlocks.MODIFICATION_TABLE);
    public static final RegistryObject<Item> ION_ENGINE = item("ion_engine");
    public static final RegistryObject<Item> SUBLIGHT_ENGINE = item("sublight_engine");
    public static final RegistryObject<Item> TEMP_SHIELD_CONTROL = ITEMS.register("temp_shield_control",
        () -> new dev.galacticraftlegacy.galaxyspace.common.TemporaryShieldItem(new Item.Properties()));
    public static final RegistryObject<Item> EMERGENCY_TELEPORT = ITEMS.register("emergency_portable_teleport",
        () -> new dev.galacticraftlegacy.galaxyspace.common.EmergencyTeleportItem(new Item.Properties()));
    /** ItemBasicGS BasicItems.ANTIRADIATION_TABLETS (meta 9, default stack size 64). */
    public static final RegistryObject<Item> ANTIRADIATION_TABLETS = ITEMS.register("antiradiation_tablets",
        () -> new dev.galacticraftlegacy.galaxyspace.common.AntiRadiationTabletsItem(new Item.Properties()));
    public static final RegistryObject<Item> ROCKET_T4 = rocket(4);
    public static final RegistryObject<Item> ROCKET_T5 = rocket(5);
    public static final RegistryObject<Item> ROCKET_T6 = rocket(6);
    private static RegistryObject<Item> rocket(int number) {
        var tier=dev.galacticraftlegacy.galacticraft.common.rocket.RocketTier.values()[number-1];
        return ITEMS.register(tier.id(),()->new dev.galacticraftlegacy.galacticraft.common.item.RocketItem(tier,new Item.Properties()));
    }

    public static final RegistryObject<Item> PHASE2_TEST_BLOCK_ITEM = ITEMS.register(
        "phase2_test_block",
        () -> new BlockItem(GSBlocks.PHASE2_TEST_BLOCK.get(), new Item.Properties())
    );
    public static final RegistryObject<Item> PHASE2_TEST_ITEM = ITEMS.register(
        "phase2_test_item",
        () -> new Item(new Item.Properties())
    );

    public static final RegistryObject<Item> MERCURY_SURFACE = blockItem("mercury_surface", GSBlocks.MERCURY_SURFACE);
    public static final RegistryObject<Item> MERCURY_SUBSURFACE = blockItem("mercury_subsurface", GSBlocks.MERCURY_SUBSURFACE);
    public static final RegistryObject<Item> MERCURY_STONE = blockItem("mercury_stone", GSBlocks.MERCURY_STONE);
    public static final RegistryObject<Item> MERCURY_NICKEL_ORE = blockItem("mercury_nickel_ore", GSBlocks.MERCURY_NICKEL_ORE);
    public static final RegistryObject<Item> MERCURY_IRON_ORE = blockItem("mercury_iron_ore", GSBlocks.MERCURY_IRON_ORE);
    public static final RegistryObject<Item> MERCURY_MAGNESIUM_ORE = blockItem("mercury_magnesium_ore", GSBlocks.MERCURY_MAGNESIUM_ORE);
    public static final RegistryObject<Item> CERES_GRUNT = blockItem("ceres_grunt", GSBlocks.CERES_GRUNT);
    public static final RegistryObject<Item> CERES_SUBGRUNT = blockItem("ceres_subgrunt", GSBlocks.CERES_SUBGRUNT);
    public static final RegistryObject<Item> CERES_DUNGEON_TOP = blockItem("ceres_dungeon_top", GSBlocks.CERES_DUNGEON_TOP);
    public static final RegistryObject<Item> CERES_DUNGEON_FLOOR = blockItem("ceres_dungeon_floor", GSBlocks.CERES_DUNGEON_FLOOR);
    // DungeonBlocks registered with ItemBlockDungeonBlocks (GSBlocks.java:185 original): one item per metadata variant.
    public static final RegistryObject<Item> CERES_BRICKS = blockItem("ceres_bricks", GSBlocks.CERES_BRICKS);
    public static final RegistryObject<Item> IO_BRICKS = blockItem("io_bricks", GSBlocks.IO_BRICKS);

    // Legacy galaxyspace:gs_basic metadata variants.
    public static final RegistryObject<Item> DOLOMITE_CRYSTAL = item("dolomite_crystal");
    public static final RegistryObject<Item> DOLOMITE_MEAL = item("dolomite_meal");
    public static final RegistryObject<Item> WAFER_MODERN = item("wafer_modern");
    public static final RegistryObject<Item> HEMATITE = item("hematite");
    public static final RegistryObject<Item> SULFUR = item("sulfur");
    public static final RegistryObject<Item> RAW_PLASTIC = item("raw_plastic");
    public static final RegistryObject<Item> PLASTIC = item("plastic");
    public static final RegistryObject<Item> ONYX = item("onyx");
    public static final RegistryObject<Item> KEY_T4 = ITEMS.register("key_tier_4", () -> new GSDungeonKeyItem(4));
    public static final RegistryObject<Item> KEY_T5 = ITEMS.register("key_tier_5", () -> new GSDungeonKeyItem(5));
    public static final RegistryObject<Item> ANIMAL_CAGE = ITEMS.register("animal_cage", GSAnimalCageItem::new);
    public static final RegistryObject<Item> ADVANCED_EMERGENCY_KIT = ITEMS.register("advanced_emergency_kit", () -> new GSKitItem(false));
    public static final RegistryObject<Item> COLONIST_KIT = ITEMS.register("colonist_kit", () -> new GSKitItem(true));
    public static final RegistryObject<GSGeologicalScannerItem> GEOLOGICAL_SCANNER =
        ITEMS.register("geo_scanner", GSGeologicalScannerItem::new);
    public static final RegistryObject<GSGasExtractorItem> GAS_EXTRACTOR =
        ITEMS.register("gas_extractor", GSGasExtractorItem::new);
    public static final RegistryObject<Item> GUIDE_BOOK = ITEMS.register("guide_book", GSGuideBookItem::new);
    public static final Map<String, RegistryObject<Item>> POWER_BLOCK_ITEMS = powerBlockItems();
    public static final Map<String, RegistryObject<Item>> MACHINE_ITEMS = machineItems();

    private static Map<String, RegistryObject<Item>> machineItems() {
        Map<String, RegistryObject<Item>> result = new LinkedHashMap<>();
        GSBlocks.MACHINES.forEach((kind, block) -> result.put(kind.id, blockItem(kind.id, block)));
        return Collections.unmodifiableMap(result);
    }
    public static final List<RegistryObject<Item>> WIND_FAN_ITEMS = List.of(
        windFan("iron_fan", 1800), windFan("steel_fan", 5400),
        windFan("plastic_fan", 21600), windFan("carbon_fan", 64800));

    public static int windFanTier(Item item) {
        for (int tier = 0; tier < WIND_FAN_ITEMS.size(); tier++) {
            if (WIND_FAN_ITEMS.get(tier).get() == item) return tier;
        }
        return -1;
    }

    private static Map<String, RegistryObject<Item>> powerBlockItems() {
        Map<String, RegistryObject<Item>> result = new java.util.LinkedHashMap<>();
        GSBlocks.POWER_BLOCKS.forEach((kind, block) -> result.put(kind.id, blockItem(kind.id, block)));
        return java.util.Collections.unmodifiableMap(result);
    }

    private static RegistryObject<Item> windFan(String id, int durability) {
        return ITEMS.register(id, () -> new Item(new Item.Properties().durability(durability + 1).setNoRepair()));
    }

    public static final Map<MachineKind, RegistryObject<Item>> PHASE6_MACHINE_ITEMS = phase6MachineItems();

    public static final Map<String, RegistryObject<Item>> PHASE4_BLOCK_ITEMS = phase4BlockItems();
    public static final Map<String, RegistryObject<Item>> WORLD_BLOCK_ITEMS = worldBlockItems();
    public static final RegistryObject<Item> BARNARDA_REEDS = ITEMS.register("violet_reeds", () ->
        new net.minecraft.world.item.ItemNameBlockItem(GSWorldBlocks.block("barnarda_c_reeds"), new Item.Properties()));
    public static final RegistryObject<Item> BARNARDA_WATER_GRASS = ITEMS.register("water_grass", () ->
        new net.minecraft.world.item.ItemNameBlockItem(GSWorldBlocks.block("barnarda_c_water_grass"), new Item.Properties()));
    public static final RegistryObject<Item> TREE_JUICE = item("tree_juice");
    public static final RegistryObject<Item> YELLOW_FRUITS = ITEMS.register("yellow_fruits", () ->
        new Item(new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(4).saturationMod(.4F).build())));
    public static final Map<String, RegistryObject<Item>> PHASE14_BLOCK_ITEMS = blockItems(GSBlocks.PHASE14_BLOCKS);
    public static final Map<String, RegistryObject<Item>> PHASE4_ITEMS = phase4Items("""
        module_smallcanister
        part_solarflares
        solarflares
        unknow_crystal
        module_base
        volcanic_stone
        meteoric_iron_fragments
        blank_schematic
        uranium_fragments
        thermal_cloth_t3
        thermal_cloth_t4
        oxygen_ice_crystal
        nitrogen_ice_crystal
        methane_ice_crystal
        hydrogen_ice_crystal
        dry_ice_crystal
        empty_plasma_cell
        filled_plasma_cell
        compressed_coal
        compressed_cobaltum
        compressed_magnesium
        compressed_nickel
        compressed_sdhd120
        hdp4
        hdp5
        hdp6
        cobaltum_ingot
        magnesium_ingot
        nickel_ingot
        cobaltum_nugget
        magnesium_nugget
        nickel_nugget
        """);

    private GSItems() {
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
    }

    private static RegistryObject<ItemSpaceSuit> suit(String id, Type type, boolean light) {
        return ITEMS.register(id, () -> light ? new ItemSpaceSuitLight(type) : new ItemSpaceSuitTier1(type));
    }

    private static RegistryObject<BatteryItem> battery(String id, int capacity) {
        return ITEMS.register(id, () -> new BatteryItem(new Item.Properties(), capacity, 200));
    }

    private static RegistryObject<ItemFluidCanisterGS> canister(String id, String fluid) {
        return ITEMS.register(id, () -> new ItemFluidCanisterGS(GSFluids.ALL.get(fluid).source()));
    }

    private static RegistryObject<ItemGSOxygenTank> oxygenTank(String id, int capacity, boolean epp) {
        return ITEMS.register(id, () -> new ItemGSOxygenTank(capacity, epp));
    }

    private static RegistryObject<Item> machineUpgrade(String id) {
        return ITEMS.register(id, () -> new Item(new Item.Properties().stacksTo(8)));
    }

    private static RegistryObject<Item> singleItem(String id) {
        return ITEMS.register(id, () -> new Item(new Item.Properties().stacksTo(1)));
    }

    private static RegistryObject<ArmorItem> cobalt(String id, Type type) {
        return ITEMS.register(id, () -> new ArmorItem(GSArmorMaterials.COBALT, type, new Item.Properties()));
    }

    private static RegistryObject<Item> item(String id) {
        return ITEMS.register(id, () -> new Item(new Item.Properties()));
    }

    private static Map<Integer,RegistryObject<Item>> partSchematics() {
        Map<Integer,RegistryObject<Item>> result=new LinkedHashMap<>();
        String[] names={"cone","body","engine","booster","stabiliser"};
        for(int i=0;i<names.length;i++) {
            final int part=i;
            result.put(i,ITEMS.register("schematic_"+names[i],
                ()->new dev.galacticraftlegacy.galaxyspace.common.GSPartSchematicItem(part,new Item.Properties())));
        }
        return Collections.unmodifiableMap(result);
    }

    private static Map<MachineKind, RegistryObject<Item>> phase6MachineItems() {
        Map<MachineKind, RegistryObject<Item>> result = new EnumMap<>(MachineKind.class);
        GSBlocks.PHASE6_MACHINES.forEach((kind, block) -> result.put(kind,
            ITEMS.register(kind.id(), () -> new BlockItem(block.get(), new Item.Properties()))));
        return Collections.unmodifiableMap(result);
    }

    private static RegistryObject<Item> blockItem(String id, RegistryObject<? extends net.minecraft.world.level.block.Block> block) {
        return ITEMS.register(id, () -> new BlockItem(block.get(), new Item.Properties()));
    }

    private static Map<String, RegistryObject<Item>> phase4Items(String ids) {
        Map<String, RegistryObject<Item>> result = new LinkedHashMap<>();
        ids.lines().map(String::trim).filter(id -> !id.isEmpty()).forEach(id ->
            result.put(id, ITEMS.register(id, () -> new Item(new Item.Properties())))
        );
        return Collections.unmodifiableMap(result);
    }
    private static Map<String,RegistryObject<Item>> rocketAssemblyItems() {
        Map<String,RegistryObject<Item>> result=new LinkedHashMap<>();
        // ItemRocketParts.names starts at the tier-3 layer (meta 0-4); tier 3 uses module_lander_3 instead of a license.
        for(String part:java.util.List.of("cone","body","engine","booster","stabiliser")) {
            String id="rocket_"+part+"_tier_3";result.put(id,item(id));
        }
        for(int tier=4;tier<=6;tier++) {
            String license="license_t"+tier;result.put(license,item(license));
            for(String part:java.util.List.of("cone","body","engine","booster","stabiliser")) {
                String id="rocket_"+part+"_tier_"+tier;result.put(id,item(id));
            }
        }
        return Collections.unmodifiableMap(result);
    }

    private static Map<String, RegistryObject<Item>> worldBlockItems() {
        Map<String, RegistryObject<Block>> blocks = new LinkedHashMap<>(GSBlocks.WORLD_BLOCKS);
        blocks.keySet().removeIf(GSWorldBlocks::usesSeparateItem);
        return blockItems(blocks);
    }

    private static Map<String, RegistryObject<Item>> phase4BlockItems() {
        return blockItems(GSBlocks.PHASE4_BLOCKS);
    }

    private static Map<String, RegistryObject<Item>> blockItems(Map<String, ? extends RegistryObject<? extends Block>> blocks) {
        Map<String, RegistryObject<Item>> result = new LinkedHashMap<>();
        blocks.forEach((id, block) -> result.put(id,
            ITEMS.register(id, () -> new BlockItem(block.get(), new Item.Properties()))));
        return Collections.unmodifiableMap(result);
    }
}
