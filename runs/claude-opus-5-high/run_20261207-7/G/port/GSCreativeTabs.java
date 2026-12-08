package dev.galacticraftlegacy.galaxyspace.registry;

import dev.galacticraftlegacy.galaxyspace.GalaxySpaceLegacy;
import dev.galacticraftlegacy.galaxyspace.config.GSConfigs;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class GSCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
        DeferredRegister.create(Registries.CREATIVE_MODE_TAB, GalaxySpaceLegacy.MOD_ID);

    // 1.12.2 GalaxySpace.java:186-189: blocks (assembler icon), items (ingots icon), armor (space suit body icon)
    // and rockets (tier-4 rocket icon). GS armour, tools, electric armour, thermal padding, jetpack, gas extractor
    // and geological scanner return GSArmorTab (ItemArmorGS:30, ItemElectricArmor:57, Item*GS:16-46,
    // ItemThermalPaddingBase:46, ItemJetpack:36); tier 4-6 rockets and the Mars rover use GSVehiclesTab.
    public enum Page { BLOCKS, ITEMS, ARMOR, VEHICLES }

    public static final RegistryObject<CreativeModeTab> BLOCKS = page("galaxyspace_blocks", Page.BLOCKS, null,
        () -> icon("assembly_machine", GSItems.MODIFICATION_TABLE.get()));
    public static final RegistryObject<CreativeModeTab> ITEMS = page("galaxyspace_items", Page.ITEMS, BLOCKS,
        () -> icon("cobaltum_ingot", GSItems.ONYX.get()));
    public static final RegistryObject<CreativeModeTab> ARMOR = page("galaxyspace_armor", Page.ARMOR, ITEMS,
        () -> new ItemStack(GSItems.SPACE_SUIT_BODY.get()));
    public static final RegistryObject<CreativeModeTab> VEHICLES = page("galaxyspace_rocket", Page.VEHICLES, ARMOR,
        () -> new ItemStack(GSItems.ROCKET_T4.get()));

    private static RegistryObject<CreativeModeTab> page(String id, Page page, RegistryObject<CreativeModeTab> before,
                                                       java.util.function.Supplier<ItemStack> icon) {
        return TABS.register(id, () -> {
            var builder = CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.galaxyspace." + id))
                .icon(icon)
                .displayItems((parameters, output) -> all(parameters, (stack, visibility) -> {
                    if (pageOf(stack) == page) output.accept(stack, visibility);
                }));
            if (before != null) builder.withTabsBefore(before.getKey());
            return builder.build();
        });
    }

    private static ItemStack icon(String id, net.minecraft.world.item.Item fallback) {
        var item = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation(GalaxySpaceLegacy.MOD_ID, id));
        return new ItemStack(item == null || item == net.minecraft.world.item.Items.AIR ? fallback : item);
    }

    public static Page pageOf(ItemStack stack) {
        var item = stack.getItem();
        if (item instanceof dev.galacticraftlegacy.galacticraft.common.item.RocketItem) return Page.VEHICLES;
        if (item == GSItems.BARNARDA_REEDS.get() || item == GSItems.BARNARDA_WATER_GRASS.get()) return Page.ITEMS;
        if (item instanceof net.minecraft.world.item.BlockItem) return Page.BLOCKS;
        if (item instanceof net.minecraft.world.item.ArmorItem || item instanceof net.minecraft.world.item.TieredItem
            || item == GSItems.THERMAL_PADDING_3.get() || item == GSItems.THERMAL_PADDING_4.get()
            || item == GSItems.JETPACK.get() || item == GSItems.GEOLOGICAL_SCANNER.get()
            || item == GSItems.GAS_EXTRACTOR.get()) return Page.ARMOR;
        return Page.ITEMS;
    }

    private static void all(CreativeModeTab.ItemDisplayParameters parameters, CreativeModeTab.Output output) {
                output.accept(GSItems.MERCURY_SURFACE.get());
                output.accept(GSItems.MERCURY_SUBSURFACE.get());
                output.accept(GSItems.MERCURY_STONE.get());
                output.accept(GSItems.MERCURY_NICKEL_ORE.get());
                output.accept(GSItems.MERCURY_IRON_ORE.get());
                output.accept(GSItems.MERCURY_MAGNESIUM_ORE.get());
                output.accept(GSItems.CERES_GRUNT.get());
                output.accept(GSItems.CERES_SUBGRUNT.get());
                output.accept(GSItems.CERES_DUNGEON_TOP.get());
                output.accept(GSItems.CERES_DUNGEON_FLOOR.get());
                // DungeonBlocks.func_149666_a:41-45 lists both metadata variants; getCategory:68-70 is GENERAL.
                output.accept(GSItems.CERES_BRICKS.get());
                output.accept(GSItems.IO_BRICKS.get());
                output.accept(GSItems.DOLOMITE_CRYSTAL.get());
                output.accept(GSItems.DOLOMITE_MEAL.get());
                output.accept(GSItems.WAFER_MODERN.get());
                output.accept(GSItems.HEMATITE.get());
                output.accept(GSItems.SULFUR.get());
                output.accept(GSItems.GUIDE_BOOK.get());
                output.accept(GSItems.ADVANCED_EMERGENCY_KIT.get());
                output.accept(GSItems.COLONIST_KIT.get());
                output.accept(GSItems.ANIMAL_CAGE.get());
                output.accept(GSItems.RAW_PLASTIC.get());
                output.accept(GSItems.PLASTIC.get());
                output.accept(GSItems.ONYX.get());
                output.accept(GSItems.MODIFICATION_TABLE.get());output.accept(GSItems.ION_ENGINE.get());output.accept(GSItems.SUBLIGHT_ENGINE.get());
                output.accept(GSItems.BASIC_FRAME.get());output.accept(GSItems.ADVANCE_FRAME.get());output.accept(GSItems.MODERN_FRAME.get());
                output.accept(GSItems.MODULE_SPEED.get());output.accept(GSItems.MODULE_ENERGY.get());
                GSWorldBlocks.addToCreativeTab(output);
                GSItems.ROCKET_ASSEMBLY_ITEMS.values().forEach(item->output.accept(item.get()));
                output.accept(GSItems.MODULE_SMALL_FUELCANISTER.get());output.accept(GSItems.FUTURE_GLASS_BASIC.get());
                GSItems.FUTURE_GLASS_COLORED_ITEMS.values().forEach(item->output.accept(item.get()));
                GSItems.DECO_METAL_ITEMS.values().forEach(item->output.accept(item.get()));
                output.accept(GSItems.MODULE_LANDER_1.get());output.accept(GSItems.MODULE_LANDER_2.get());
                output.accept(GSItems.MODULE_LANDER_3.get());output.accept(GSItems.SCHEMATIC_BOX.get());
                output.accept(GSItems.ANTIRADIATION_TABLETS.get());
                GSItems.SPACE_SUITS.forEach(suit -> output.accept(suit.get()));
                output.accept(GSItems.JETPACK.get());
                output.accept(GSItems.ADVANCED_BATTERY.get());
                for (var item : java.util.List.of(GSItems.COBALT_SWORD, GSItems.COBALT_AXE, GSItems.COBALT_SPADE,
                    GSItems.COBALT_HOE, GSItems.COBALT_PICKAXE, GSItems.PLASMA_SWORD, GSItems.PLASMA_AXE,
                    GSItems.PLASMA_PICKAXE, GSItems.MODERN_BATTERY, GSItems.EXTRA_BATTERY,
                    GSItems.ULTIMATE_BATTERY, GSItems.SCHEMATIC_OXYGEN_TANK, GSItems.WOLF_THERMAL_SUIT, GSItems.MODULE_ELECTROLYSE,
                    GSItems.MODULE_EXPANDER, GSItems.MODULE_STABILISER)) {
                    output.accept(item.get());
                }
                GSItems.GAS_CANISTERS.forEach(item -> output.accept(item.get().filled()));
                GSItems.OXYGEN_TANKS.forEach(item -> {
                    output.accept(item.get());
                    output.accept(item.get().emptyTank());
                });
                output.accept(GSItems.ICE_BUCKET.get());
                output.accept(GSItems.COBALT_HELMET.get());
                output.accept(GSItems.COBALT_CHEST.get());
                output.accept(GSItems.COBALT_LEGS.get());
                output.accept(GSItems.COBALT_BOOTS.get());
                for (int piece = 0; piece < 4; piece++) {
                    output.accept(GSItems.THERMAL_PADDING_3.get().ofPiece(piece));
                    output.accept(GSItems.THERMAL_PADDING_4.get().ofPiece(piece));
                }
                output.accept(GSItems.GEOLOGICAL_SCANNER.get());
                output.accept(GSItems.GAS_EXTRACTOR.get());
                GSItems.PART_SCHEMATICS.values().forEach(item->output.accept(item.get()));
                for(var rocket:java.util.List.of(GSItems.ROCKET_T4,GSItems.ROCKET_T5,GSItems.ROCKET_T6))
                    for(var variant:dev.galacticraftlegacy.galacticraft.common.rocket.RocketVariant.values())
                        output.accept(dev.galacticraftlegacy.galacticraft.common.item.RocketItem.variant(rocket.get(),variant));
                GSItems.PHASE4_BLOCK_ITEMS.values().forEach(item -> output.accept(item.get()));
                GSItems.PHASE14_BLOCK_ITEMS.values().forEach(item -> output.accept(item.get()));
                GSItems.PHASE4_ITEMS.values().forEach(item -> output.accept(item.get()));
                GSItems.POWER_BLOCK_ITEMS.values().forEach(item -> output.accept(item.get()));
                GSItems.WIND_FAN_ITEMS.forEach(item -> output.accept(item.get()));
                output.accept(GSItems.KEY_T4.get());
                output.accept(GSItems.KEY_T5.get());
                GSItems.PHASE6_MACHINE_ITEMS.values().forEach(item -> output.accept(item.get()));
                GSItems.MACHINE_ITEMS.values().forEach(item -> output.accept(item.get()));
                GSFluids.ALL.values().stream().filter(fluid -> fluid.worldPlaceable())
                    .forEach(fluid -> output.accept(fluid.bucket().get()));
                if (GSConfigs.COMMON.enablePhase2TestContent.get()) {
                    output.accept(GSItems.PHASE2_TEST_BLOCK_ITEM.get());
                    output.accept(GSItems.PHASE2_TEST_ITEM.get());
                }
    }

    private GSCreativeTabs() {
    }

    public static void register(IEventBus modBus) {
        TABS.register(modBus);
    }
}
