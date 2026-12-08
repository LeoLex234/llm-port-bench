package dev.galacticraftlegacy.galaxyspace.data;

import dev.galacticraftlegacy.galacticraft.data.Phase3DataGenerators;
import dev.galacticraftlegacy.galacticraft.data.Phase4DataGenerators;
import dev.galacticraftlegacy.galacticraft.data.Phase4FluidDataGenerators;
import dev.galacticraftlegacy.galaxyspace.GalaxySpaceLegacy;
import dev.galacticraftlegacy.galaxyspace.registry.GSBlocks;
import dev.galacticraftlegacy.galaxyspace.registry.GSFluids;
import dev.galacticraftlegacy.galaxyspace.registry.GSItems;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.data.structures.SnbtToNbt;
import net.minecraftforge.common.Tags;
import net.minecraftforge.data.event.GatherDataEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.Set;
import java.nio.file.Path;

@Mod.EventBusSubscriber(modid = GalaxySpaceLegacy.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class GSDataGenerators {
    private GSDataGenerators() {
    }

    @SubscribeEvent
    public static void gatherData(GatherDataEvent event) {
        if (!"galaxyspace".equals(java.nio.file.Path.of(
            System.getProperty("legacyport.projectDir", "")).getFileName().toString())) {
            return;
        }
        List<Phase3DataGenerators.BlockDefinition> blocks = new ArrayList<>(List.of(
            block(GSBlocks.BASIC_FRAME,ResourceLocation.fromNamespaceAndPath("galacticraftcore","blocks/machine"),"Basic Machine Frame","基礎機架"),
            block(GSBlocks.ADVANCE_FRAME,ResourceLocation.fromNamespaceAndPath("galacticraftcore","blocks/machine"),"Advanced Machine Frame","進階機架"),
            block(GSBlocks.MODERN_FRAME,ResourceLocation.fromNamespaceAndPath("galacticraftcore","blocks/machine"),"Modern Machine Frame","現代機架"),
            block(GSBlocks.PHASE2_TEST_BLOCK, minecraft("block/iron_block"), "GalaxySpace Phase 2 Test Block", "GalaxySpace 第二階段測試方塊"),
            block(GSBlocks.MERCURY_SURFACE, location("block/mercury_surface"), "Mercury Surface Rock", "水星表面岩"),
            block(GSBlocks.MERCURY_SUBSURFACE, location("block/mercury_subsurface"), "Mercury Subsurface Rock", "水星次表層岩"),
            block(GSBlocks.MERCURY_STONE, location("block/mercury_stone"), "Mercury Stone", "水星石"),
            ore(GSBlocks.MERCURY_NICKEL_ORE, location("block/mercury_nickel_ore"), "Nickel Ore", "鎳礦", List.of(), List.of()),
            ore(GSBlocks.MERCURY_IRON_ORE, location("block/mercury_iron_ore"), "Iron Ore", "鐵礦", List.of(Tags.Blocks.ORES_IRON), List.of(Tags.Items.ORES_IRON)),
            ore(GSBlocks.MERCURY_MAGNESIUM_ORE, location("block/mercury_magnesium_ore"), "Magnesium Ore", "鎂礦", List.of(), List.of()),
            block(GSBlocks.CERES_GRUNT, location("block/ceres_grunt"), "Ceres Surface Rock", "穀神星表面岩"),
            block(GSBlocks.CERES_SUBGRUNT, location("block/ceres_subgrunt"), "Ceres Subsurface Rock", "穀神星次表層岩"),
            block(GSBlocks.CERES_DUNGEON_TOP, location("blocks/solarsystem/ceres/ceres_dungeon_top"), "Ceres Dungeon Block", "穀神星地牢方塊"),
            block(GSBlocks.CERES_DUNGEON_FLOOR, location("blocks/solarsystem/ceres/ceres_dungeon_floor"), "Ceres Dungeon Floor", "穀神星地牢地板"),
            // en_US.lang:342-343 / zh_TW.lang:312-313.
            dungeonBricks(GSBlocks.CERES_BRICKS, "Ceres Dungeon Brick", "穀神星地牢磚"),
            dungeonBricks(GSBlocks.IO_BRICKS, "Io Dungeon Brick", "木衛一地牢磚")
        ));
        blocks.addAll(phase14Blocks());
        blocks.addAll(decoMetalBlocks());
        blocks.addAll(geyserBlockDefinitions());

        List<Phase3DataGenerators.ItemDefinition> items = new ArrayList<>(List.of(
            item(GSItems.PHASE2_TEST_ITEM, minecraft("item/ender_eye"), "GalaxySpace Phase 2 Test Item", "GalaxySpace 第二階段測試物品", List.of()),
            item(GSItems.DOLOMITE_CRYSTAL, location("item/dolomite_crystal"), "Dolomite Crystal", "白雲石晶體", List.of(Tags.Items.GEMS)),
            item(GSItems.DOLOMITE_MEAL, location("item/dolomite_meal"), "Dolomite Meal", "白雲石粉", List.of(Tags.Items.DUSTS)),
            item(GSItems.WAFER_MODERN, location("item/wafer_modern"), "Modern Wafer", "現代晶圓", List.of()),
            item(GSItems.MODULE_SPEED,location("items/upgrades/module_speed"),"Speed Module","速度模組",List.of()),
            item(GSItems.MODULE_ENERGY,location("items/upgrades/module_energy"),"Energy Saving Module","節能模組",List.of()),
            item(GSItems.MODULE_SMALL_FUELCANISTER,location("items/rocket_modules/module_small_fuelcanister"),"Small Fuel Canister Module","小型燃料罐模組",List.of()),
            item(GSItems.MODULE_LANDER_3,location("items/rocket_modules/module_lander_3"),"Landing Module","登陸模組",List.of()),
            // Original en_US.lang:450-451 / zh_TW.lang:420-421.
            item(GSItems.MODULE_LANDER_1,location("items/rocket_modules/module_lander_1"),"Tier 1 Lander","一階登陸器",List.of()),
            item(GSItems.MODULE_LANDER_2,location("items/rocket_modules/module_lander_2"),"Tier 2 Lander","二階登陸器",List.of()),
            item(GSItems.SCHEMATIC_BOX,location("items/basic/schematic_box"),"Schematic Box","圖紙箱",List.of()),
            // ItemBasicGS BasicItems 16/18; models/item/basic/*.json, en_US.lang:419,421 / zh_TW.lang:389,391.
            item(GSItems.TEMP_SHIELD_CONTROL,location("items/basic/temp_shield_control"),"Prototype Controller Shield","原型護盾控制器",List.of()),
            item(GSItems.EMERGENCY_TELEPORT,location("items/basic/emergency_portable_teleport"),"Portable Emergency Teleporter","便攜式緊急傳送器",List.of()),
            // ItemBasicGS BasicItems 9; models/item/basic/antiradiation_tablets.json, en_US.lang:412 / zh_TW.lang:382.
            item(GSItems.ANTIRADIATION_TABLETS,location("items/basic/antiradiation_tablets"),"Anti-Radiation Tablets","抗輻射片",List.of()),
            item(GSItems.HEMATITE, location("item/hematite"), "Hematite", "赤鐵礦", List.of(Tags.Items.RAW_MATERIALS)),
            item(GSItems.SULFUR, location("item/sulfur"), "Sulfur", "硫磺", List.of(Tags.Items.DUSTS)),
            item(GSItems.RAW_PLASTIC, location("item/raw_plastic"), "Raw Plastic", "粗製塑膠", List.of()),
            item(GSItems.PLASTIC, location("item/plastic"), "Plastic Fragment", "塑膠碎片", List.of()),
            item(GSItems.ONYX, location("item/onyx"), "Onyx", "縞瑪瑙", List.of(Tags.Items.GEMS))
        ));
        String[] schematicNames={"cone","body","engine","booster","stabiliser"};
        String[] schematicEnglish={"Rocket Cone","Rocket Body","Rocket Engine","Heavy Booster","Durable Rocket Vane"};
        String[] schematicChinese={"火箭錐頭","火箭筒身","火箭引擎","重型助推器","耐用火箭翼"};
        GSItems.PART_SCHEMATICS.forEach((part,value)->items.add(item(value,
            location("items/schematics/schematic_"+schematicNames[part]),
            schematicEnglish[part]+" Schematic",schematicChinese[part]+"圖紙",List.of())));
        GSItems.ROCKET_ASSEMBLY_ITEMS.forEach((id,value)-> {
            boolean license=id.startsWith("license_");
            String english=id.replace('_',' ');
            String chinese=license ? id.substring(id.length()-1)+"階火箭許可證" : id.substring(id.length()-1)+"階火箭"+
                Map.of("cone","錐頭","body","筒身","engine","引擎","booster","助推器","stabiliser","穩定翼").get(id.split("_")[1]);
            items.add(item(value,location((license?"items/rocket_modules/":"items/rocket_parts/")+id),english,chinese,List.of()));
        });

        List<Phase3DataGenerators.NamespaceData> phase3Namespaces = List.of(
            new Phase3DataGenerators.NamespaceData(
                GalaxySpaceLegacy.MOD_ID,
                blocks,
                items,
                fluidEnglishExtras(),
                fluidChineseExtras()
            )
        );
        Phase3DataGenerators.register(
            event,
            GalaxySpaceLegacy.MOD_ID,
            phase3Namespaces,
            List.of(new Phase3DataGenerators.NineGridRecipe(
                location("phase2_test_block"),
                GSItems.PHASE2_TEST_ITEM,
                GSBlocks.PHASE2_TEST_BLOCK
            )),
            List.of(new Phase3DataGenerators.SmeltingRecipe(
                location("plastic_smelting"), GSItems.RAW_PLASTIC, GSItems.PLASTIC, 0.0F, 200
            ), new Phase3DataGenerators.SmeltingRecipe(
                location("barnarda_c_charcoal"), GSBlocks.WORLD_BLOCKS.get("barnarda_c_test_log"),
                () -> net.minecraft.world.item.Items.CHARCOAL, 0.1F, 200
            ))
        );

        Map<String, net.minecraftforge.registries.RegistryObject<net.minecraft.world.level.block.Block>> phase4Blocks = new LinkedHashMap<>();
        GSBlocks.PHASE4_BLOCKS.forEach((id, value) -> phase4Blocks.put(GalaxySpaceLegacy.MOD_ID + ":" + id, value));
        Map<String, net.minecraftforge.registries.RegistryObject<net.minecraft.world.item.Item>> phase4Items = new LinkedHashMap<>();
        GSItems.PHASE4_ITEMS.forEach((id, value) -> phase4Items.put(GalaxySpaceLegacy.MOD_ID + ":" + id, value));
        Phase4DataGenerators.register(
            event,
            GalaxySpaceLegacy.MOD_ID,
            Set.of(GalaxySpaceLegacy.MOD_ID),
            phase4Blocks,
            phase4Items,
            phase3Namespaces,
            (namespace, id) -> {
                if (id.contains("diamond")) return () -> net.minecraft.world.item.Items.DIAMOND;
                if (id.contains("emerald")) return () -> net.minecraft.world.item.Items.EMERALD;
                if (id.contains("coal")) return () -> net.minecraft.world.item.Items.COAL;
                if (id.contains("redstone")) return () -> net.minecraft.world.item.Items.REDSTONE;
                if (id.contains("lapis")) return () -> net.minecraft.world.item.Items.LAPIS_LAZULI;
                if (id.contains("quartz")) return () -> net.minecraft.world.item.Items.QUARTZ;
                if (id.contains("onyx")) return GSItems.ONYX;
                if (id.contains("silicon")) return dev.galacticraftlegacy.galacticraft.registry.GCItems.RAW_SILICON;
                if (id.contains("sapphire")) return dev.galacticraftlegacy.galacticraft.registry.GCItems.PHASE4_CORE_ITEMS.get("lunar_sapphire");
                if (id.contains("dolomite")) return GSItems.DOLOMITE_CRYSTAL;
                if (id.contains("sulfur")) return GSItems.SULFUR;
                if (id.contains("meteoriciron")) return dev.galacticraftlegacy.galacticraft.registry.GCItems.PHASE4_CORE_ITEMS.get("meteoric_iron_raw");
                if (id.contains("desh")) return dev.galacticraftlegacy.galacticraft.registry.GCItems.RAW_DESH;
                if (id.equals("uranium_ore")) return GSItems.PHASE4_ITEMS.get("uranium_fragments");
                if (id.endsWith("oxygen_ice")) return GSItems.PHASE4_ITEMS.get("oxygen_ice_crystal");
                if (id.endsWith("nitrogen_ice")) return GSItems.PHASE4_ITEMS.get("nitrogen_ice_crystal");
                if (id.endsWith("methane_ice")) return GSItems.PHASE4_ITEMS.get("methane_ice_crystal");
                if (id.endsWith("hydrogen_ice")) return GSItems.PHASE4_ITEMS.get("hydrogen_ice_crystal");
                if (id.endsWith("dry_ice")) return GSItems.PHASE4_ITEMS.get("dry_ice_crystal");
                return phase4Blocks.get(namespace + ":" + id);
            },
            java.util.stream.Stream.concat(
                java.util.stream.Stream.of(GSBlocks.PHASE6_MACHINES, GSBlocks.POWER_BLOCKS, GSBlocks.MACHINES)
                    .flatMap(registrations -> registrations.values().stream()),
                GSBlocks.PHASE4_BLOCKS.entrySet().stream().filter(entry -> entry.getKey().startsWith("pluto_grunt_"))
                    .map(Map.Entry::getValue))
                .map(block -> (java.util.function.Supplier<? extends net.minecraft.world.level.block.Block>) block).toList()
        );
        Phase4FluidDataGenerators.register(event, GalaxySpaceLegacy.MOD_ID, GSFluids.ALL);
        GSPhase6DataGenerators.register(event);
        GSAssemblyDataGenerators.register(event);
        GSPhase13DataGenerators.register(event);
        GSPhase14DataGenerators.register(event);
        GSPhase15DataGenerators.register(event);

        String projectDir = System.getProperty("legacyport.projectDir");
        if (projectDir == null || projectDir.isBlank()) {
            throw new IllegalStateException("Missing legacyport.projectDir for GameTest structure datagen");
        }
        event.getGenerator().addProvider(
            event.includeServer(),
            new SnbtToNbt(
                event.getGenerator().getPackOutput(),
                List.of(Path.of(projectDir, "src", "main", "snbt"))
            )
        );
    }

    /** BlockDecoMetals / ItemBlocksDecoMetals.getUnlocalizedName: the _1/_2 variants share one name (en_US.lang:19-23, zh_TW.lang:19-22). */
    private static List<Phase3DataGenerators.BlockDefinition> decoMetalBlocks() {
        Map<String, String[]> names = Map.of("cobaltum", new String[]{"Cobalt Decoration Block", "鈷裝飾塊"},
            "magnesium", new String[]{"Magnesium Decoration Block", "鎂裝飾塊"},
            "nickel", new String[]{"Nickel Decoration Block", "鎳裝飾塊"},
            "copper", new String[]{"Copper Decoration Block", "銅裝飾塊"},
            // zh_TW.lang has no aluminum line; translated by hand in the same pattern.
            "aluminum", new String[]{"Aluminum Decoration Block", "鋁裝飾塊"});
        List<Phase3DataGenerators.BlockDefinition> result = new ArrayList<>();
        GSBlocks.DECO_METALS.forEach((id, value) -> {
            String[] name = names.get(id.split("_")[1]);
            // Null texture: the multi-face models and item models are hand-written main resources.
            result.add(new Phase3DataGenerators.BlockDefinition(value, null, name[0], name[1],
                Phase3DataGenerators.Tool.PICKAXE, Phase3DataGenerators.Tier.IRON, List.of(), List.of(), value));
        });
        return List.copyOf(result);
    }

    private static final String[] GLASS_EN = {"Black", "Red", "Green", "Brown", "Blue", "Purple", "Cyan", "Light Gray", "Gray",
        "Pink", "Lime", "Yellow", "Light Blue", "Magenta", "Orange", "White"};
    private static final String[] GLASS_ZH = {"黑色", "紅色", "綠色", "棕色", "藍色", "紫色", "青色", "淺灰色", "灰色",
        "粉紅色", "亮綠色", "黃色", "淺藍色", "品紅色", "橘色", "白色"};

    /** BlockFutureGlasses names, en_US.lang:51-66 / zh_TW.lang:49-64. */
    private static Map<String, String> withColoredGlass(Map<String, String> base, boolean english) {
        Map<String, String> result = new LinkedHashMap<>(base);
        for (int i = 0; i < GSBlocks.FUTURE_GLASS_COLORS.size(); i++) {
            result.put("block.galaxyspace.futureglass_" + GSBlocks.FUTURE_GLASS_COLORS.get(i),
                english ? GLASS_EN[i] + " Futuristic Glass" : GLASS_ZH[i] + "未來玻璃");
        }
        worldBlockNames(english).forEach((key, value) -> {
            if (!key.contains("geyser")) result.put(key, value);
        });
        addMiscItemLanguage(result, english);
        return result;
    }

    private static void addMiscItemLanguage(Map<String, String> result, boolean english) {
        // Original en_US.lang and zh_TW.lang. Missing zh_TW entries retain their English text.
        result.put("book.button.back.name", english ? "Back" : "返回");
        result.put("book.category.blocks.name", english ? "Blocks" : "方塊");
        result.put("book.category.bodies.name", english ? "Celestial bodies" : "天體");
        result.put("book.category.general.name", english ? "General" : "基本信息");
        result.put("book.category.items.name", english ? "Items" : "物品");
        result.put("book.category.mechanics.name", english ? "Mechanics" : "環境參數");
        result.put("book.machine.assembly_machine", english ? "Modified compressor. Welds materials together with a high-precision laser." : "壓縮機的改良版。 使用高強度雷射熔接材料。");
        result.put("book.machine.fuel_generator", english ? "Fuel Generator uses fuel to produce a decent amount of energy. A good option for fuel magnates." : "燃油發電機消耗燃油並產生大量能量。 燃油大亨的好選擇。");
        result.put("book.machine.gas_burner", english ? "Burns supplied gases." : "燒掉廢氣。");
        result.put("book.machine.gravitation_module", english ? "Creates Earth-like gravity within a custom radius in all directions." : "在指定的半徑內創建類似地球的重力場。");
        result.put("book.machine.hydroponic_base", english ? "Base block for a Hydroponic Farm. Install a few Hydroponic Farm blocks on top of this machine." : "水培農場的基底方塊。 应在上方安裝農場方塊。");
        result.put("book.machine.liquid_extractor", english ? "Gathers liquid from below." : "收集自身下方的液體。");
        result.put("book.machine.liquid_separator", english ? "Separates liquids into elements or combines them." : "將一種流體分離成其組成部分或將這些部分組合在一起。");
        result.put("book.machine.modification_table", english ? "Allows you to install modules into items that support them." : "允許您在可修改造物品中安裝模組。");
        result.put("book.machine.rocket_assembler", english ? "Assembles rockets from components made in the NASA workbench." : "收集從NASA工作臺製造的零件組合火箭。");
        result.put("book.machine.universal_recycler", english ? "Recycles one resource into another. Sometimes the resulting resource is liquid." : "將一項資源轉換成另一項資源。 某些產物是液態的。");
        result.put("book.machine.wind_generator", english ? "Generates energy from wind streams, providing some energy on planets with an atmosphere." : "利用风產生能量，在擁有大氣的星球上運作。");
        result.put("book.page.about_addon.name", english ? "About Galaxy Space" : "關於星空Mod");
        result.put("book.page.about_addon.text", english ? "Galaxy Space in an addon for Galacticraft, adding an impressive amount of content. !n!nThe development of the addon has been going on for over 4 years, gradually introducing more and more game content. !n!nAll star systems are based on real data and are as close to reality as the Minecraft engine allows. This addon's tends to lay onto realistic side in other aspecs as well. " : "星空 - 星系模組的拓展, 添加了大量遊戲內容。 !n项目开发至今已有4年。 !n!n所有新增的行星、衛星乃至星系都在基礎引擎所允許的範圍內盡可能地貼近現實，這個模組正是寫實派的。");
        result.put("book.page.actual_update.name", english ? "Actual Update" : "更新概況");
        result.put("book.page.atmosphere_pressure.name", english ? "Atmosphere Pressure" : "氣壓");
        result.put("book.page.atmosphere_pressure.text", english ? "Atmospheric pressure is one of the main problems when colonizing planets with atmosphere. !nWith a !c_rhigh !c_watmospheric pressure you'll experience various negative effects, such as: nausea, blindness and slowness. !n!nWith !c_oeven higher !c_watmospheric pressure you'll start to loose health. !nIf the pressure scale is !c_ymaxed out !c_wyou'll die instantly. !nProtect yourself from radiation by wearing a !c_oSpacesuit !c_wor being inside a !c_oGravity Module's !c_wrange. " : "大氣壓強有時會影響玩家生存，處在!c_r高強度氣壓!c_w下，玩家會受到多重負面影響，包括反胃、失明和緩慢，同時還會流失生命值。!n裝備重型太空服可以使玩家免受高強度氣壓的影響。");
        result.put("book.page.solar_radiation.name", english ? "Solar Radiation" : "恆星輻射");
        result.put("book.page.solar_radiation.text", english ? "Solar Radiation - a negative effect that gradually kills the player. !nWhen the radiation scale crosses the !c_rred !c_wborder effect is activated. !nIf a player is in a shelter or underground the radiation does not accumulate and decreases if the scale is above the !c_rred !c_wborder. !n!nYou can get rid of the remaining radiation by using !c_gAntiradiation Tablets. !c_w!nProtect yourself from radiation by wearing a !c_oSpacesuit !c_wor being inside a bubble from a !c_oMagnetic Field Generator." : "由恆星放射的有損健康的輻射。!n防輻射值超過!c_r紅色!c_w警戒線，玩家會受到輻射Debuff影响。!n如果玩家在太空服、磁場或者地下的庇護所中，輻射值將穩定在安全水平。!n服用!c_g抗輻射含片可以降低輻射值!c_w。");
        result.put("book.page.solarsystem.barnards.barnarda_b", english ? "Barnarda B - Gas giant located close to its star. It has a ring made of tiny stones." : "巴納德B - 挨近主星的氣態巨星。 擁有一個由碎石組成的星環。");
        result.put("book.page.solarsystem.barnards.barnarda_b1", english ? "Planet's ring, consisting of many tiny stones." : "巴納德B的星環, 由眾多組成。");
        result.put("book.page.solarsystem.barnards.barnarda_c", english ? "Barnarda C - Planet located in the !c_ghabitable zone !c_wof its star. It has suitable conditions for humans." : "巴納德C - 位於環主星!c_g宜居带!c_w的星球。 有著適宜人類生存的環境。");
        result.put("book.page.solarsystem.barnards.barnarda_c1", english ? "Barnarda C1 - Frozen moon. It's too cold for humans." : "巴納德C1 - 凍結的衛星。 對於人類來說太寒冷了。");
        result.put("book.page.solarsystem.barnards.barnarda_c2", english ? "Barnarda C2 - Undiscovered moon." : "巴納德 C2 - 還未正式的衛星。");
        result.put("book.page.solarsystem.barnards.barnarda_d", english ? "Asteroid belt is a massive cluster of asteroids orbiting the star. Many asteroids contain a large amount of minerals." : "小行星帶是一個由眾多小行星組成的天體帶。!n多數小行星中含有大量的礦物。");
        result.put("book.page.solarsystem.barnards.barnarda_e", english ? "Barnarda E - Distant gas giant." : "巴納德E - 遙遠的氣態巨星。");
        result.put("book.page.solarsystem.sol.asteroids", english ? "Asteroid belt is a massive cluster of asteroids orbiting the sun. Many asteroids contain a large amount of minerals." : "小行星帶是一個由眾多小行星組成的天體帶。!n多數小行星中含有大量的礦物。");
        result.put("book.page.solarsystem.sol.callisto", english ? "Callisto - The farthest moon of Jupiter." : "木衛四 - 木星最遠的衛星。");
        result.put("book.page.solarsystem.sol.ceres", english ? "Ceres is a dwarf planet in the Asteroid Belt. It contains copious amounts of meteoric iron and dolomite crystals." : "穀神星是小行星帶中的一顆矮行星。!n它含有不少隕鐵礦石和白雲石狂鼠。");
        result.put("book.page.solarsystem.sol.jupiter", english ? "Jupiter - Gas giant with many moons that can be explored." : "木星 - 氣態巨星，擁有眾多可以探索的岩石衛星。");
        result.put("book.page.star.barnarda_a.desc", english ? "!c_yBarnarda A - Orange dwarf. !c_wA star close to the sun." : "!c_y巴納德A - 橙矮星。 !c_wA星與太陽很像。");
        result.put("book.page.star.barnarda_a.title", english ? "Barnard's Star" : "巴納德A");
        result.put("book.page.star.sol.desc", english ? "!c_ySol - Yellow dwarf. !c_wHumanity's home star." : "!c_y太陽 - 黃矮星。 !c_w人類文明的主恆星。");
        result.put("book.page.star.sol.title", "Sol");
        result.put("book.page.temp_on_planet.name", english ? "Temperature" : "溫度");
        result.put("book.page.temp_on_planet.text", english ? "With GalaxySpace temperature place a much larger role. !nYou no longer can plant crops in space since they'll die instantly. Now you'll have to protect your farms by isolating them from environment. !n!n!nAdditionally, you can only take !c_gcanned food !c_wwhile in vacuum. !nLiquids in space will either freeze or varporize (depends on temperature of a planet)." : "星空模組加大了溫度因素的影響。 !n當沒有支持作物生長的環境時你無法在太空中種植它們。 因此你現在需要將農場與惡劣的環境隔離開。 !n!n!n另外，你在真空中只能食用!c_g罐裝食物!c_w。 !n流體在太空中也會發生凍結或蒸發(視所在星球的溫度而定)。");
        result.put("gui.animal_cage.desc", english ? "Allows you to transport animals. It is destroyed when the animal is released." : "用于運輸動物。 釋放出其中的動物時被銷毀。");
        result.put("gui.animal_cage_stored.desc", english ? "Stored Animal:" : "裝載的動物:");
        result.put("gui.gas_extractor.desc", english ? "Collects gases into the canisters located in the inventory." : "將氣體收集到玩家攜帶的罐子裡。");
        result.put("gui.geological_scanner.desc", english ? "Allows you to determine the type of rock within the working radius and scan the depth for oil, lava, and gas." : "能夠掃描工作半徑內的礦石數量，發現石油、岩漿、天然氣。");
        result.put("gui.tier5.desc", english ? "Tier 5" : "五階");
        result.put("item.galaxyspace.advanced_emergency_kit", english ? "Advanced Emergency Kit" : "高級急救包");
        result.put("item.galaxyspace.animal_cage", english ? "Animal Cage" : "動物箱");
        result.put("item.galaxyspace.colonist_kit", english ? "Colonist's Kit" : "殖民者套件");
        result.put("item.galaxyspace.gas_extractor", english ? "Gas Extractor" : "抽氣機");
        result.put("item.galaxyspace.geo_scanner", english ? "Geological Scanner" : "地質勘探儀");
        result.put("item.galaxyspace.guide_book", english ? "[WIP] Info-Pad" : "[WIP] 信息面板");
        result.put("item.galaxyspace.key_tier_4", english ? "Dungeon Key" : "地牢鑰匙");
        result.put("item.galaxyspace.key_tier_5", english ? "Dungeon Key" : "地牢鑰匙");
    }

    private static Map<String, String> worldBlockNames(boolean english) {
        Map<String, String> names = new LinkedHashMap<>();
        // GalaxySpace 2.2.0 en_US.lang and zh_TW.lang. Missing zh_TW entries use the original English text.
        String namesByLocale = """
            block.galaxyspace.barnarda_c1_dripstone_base|Barnard C1 Dripstone Base|Barnard C1 Dripstone Base
            block.galaxyspace.barnarda_c1_dripstone_large|Barnard C1 Dripstone Large|Barnard C1 Dripstone Large
            block.galaxyspace.barnarda_c1_dripstone_medium|Barnard C1 Dripstone Medium|Barnard C1 Dripstone Medium
            block.galaxyspace.barnarda_c1_dripstone_small|Barnard C1 Dripstone Small|Barnard C1 Dripstone Small
            block.galaxyspace.barnarda_c1_dripstone_thin|Barnard C1 Dripstone Thin|Barnard C1 Dripstone Thin
            block.galaxyspace.barnarda_c_birch_log|Barnard C Birch Wood|Barnard C Birch Wood
            block.galaxyspace.barnarda_c_cactus|Barnard C Cactus|Barnard C Cactus
            block.galaxyspace.barnarda_c_desert_down|Barnard C Desert Flower|巴納德C沙漠花朵
            block.galaxyspace.barnarda_c_desert_up|Barnard C Desert Flower|巴納德C沙漠花朵
            block.galaxyspace.barnarda_c_farmland|Barnard C Farmland|巴納德C農田
            block.galaxyspace.barnarda_c_glow_plant_1|Barnard C Glow Plant|Barnard C Glow Plant
            block.galaxyspace.barnarda_c_glow_plant_2|Barnard C Glow Plant|Barnard C Glow Plant
            block.galaxyspace.barnarda_c_glow_plant_3|Barnard C Glow Plant|Barnard C Glow Plant
            block.galaxyspace.barnarda_c_glow_plant_4|Barnard C Glow Plant|Barnard C Glow Plant
            block.galaxyspace.barnarda_c_grass_1|Barnard C Grass|巴納德C草地
            block.galaxyspace.barnarda_c_green_fern|Barnard C Green Fern|巴納德C 綠色蕨類
            block.galaxyspace.barnarda_c_hopper_flower|Barnard C Hopper Flower|巴納德C漏斗花
            block.galaxyspace.barnarda_c_leaves_1|Barnard C Violet Leaves|巴納德C樹葉
            block.galaxyspace.barnarda_c_leaves_balls|Barnard C Leaves Balls|巴納德C樹葉球
            block.galaxyspace.barnarda_c_light_balls|Barnard C Light Balls|巴納德C亮球
            block.galaxyspace.barnarda_c_red_fern|Barnard C Red Fern|巴納德C 紅色蕨類
            block.galaxyspace.barnarda_c_reeds|Barnard C Violet Reeds|巴納德C紫蘆葦
            block.galaxyspace.barnarda_c_reeds_fruits|Barnard C Violet Reeds|巴納德C紫蘆葦
            block.galaxyspace.barnarda_c_tall_grass|Barnard C Grass|巴納德C高草
            block.galaxyspace.barnarda_c_tallgrass_dark|Barnard C Grass|巴納德C高草
            block.galaxyspace.barnarda_c_test_glow_log|Barnard C Glowing Violet Wood|巴納德C紫色發光原木
            block.galaxyspace.barnarda_c_test_log|Barnard C Violet Wood|巴納德C紫色原木
            block.galaxyspace.barnarda_c_violet_door|Barnard C Violet Door|Barnard C Violet Door
            block.galaxyspace.barnarda_c_violet_sapling|Barnard C Violet Tree Sapling|紫色樹樹苗
            block.galaxyspace.barnarda_c_violet_trapdoor|Barnard C Violet Trapdoor|Barnard C Violet Trapdoor
            block.galaxyspace.barnarda_c_water_grass|Barnard C Lichen|巴納德C地衣
            block.galaxyspace.barnarda_c_yellow_grass_down|Barnard C Yellow Grass|巴納德C黃色草地
            block.galaxyspace.barnarda_c_yellow_grass_up|Barnard C Yellow Grass|巴納德C黃色草地
            block.galaxyspace.brain_coral|Brain Coral|腦紋珊瑚
            block.galaxyspace.brain_coral_fan|Brain Coral Fan|腦紋珊瑚扇
            block.galaxyspace.bubble_coral|Bubble Coral|氣泡珊瑚
            block.galaxyspace.bubble_coral_fan|Bubble Coral Fan|氣泡珊瑚扇
            block.galaxyspace.dry_leaves|Dead Leaves|Dead Leaves
            block.galaxyspace.enceladus_crystal|Unknown Crystal Cluster|未知水晶
            block.galaxyspace.europa_geyser|Europa Geyser|木衛二間歇泉
            block.galaxyspace.europa_uwgeyser|Europa Geyser|木衛二水下間歇泉
            block.galaxyspace.fire_coral|Fire Coral|火珊瑚
            block.galaxyspace.fire_coral_fan|Fire Coral Fan|火珊瑚扇
            block.galaxyspace.horn_coral|Horn Coral|鹿角珊瑚
            block.galaxyspace.horn_coral_fan|Horn Coral Fan|鹿角珊瑚扇
            block.galaxyspace.io_lava_geyser|Io Lava Geyser|木衛一岩漿噴泉
            block.galaxyspace.io_sulfur_geyser|Io Sulfur Geyser|木衛一硫噴泉
            block.galaxyspace.proxima_b_grass|Proxima B Grass|Proxima B Grass
            block.galaxyspace.proxima_b_log_1|Proxima B Burnt Wood|焦化原木
            block.galaxyspace.proxima_b_log_2|Proxima B Frozen Wood|冷凍原木
            block.galaxyspace.proxima_b_mushroom_log|Proxima B Mushroom Stem|Proxima B Mushroom Stem
            block.galaxyspace.proxima_b_tallgrass|Proxima B Red Tallgrass|Proxima B Red Tallgrass
            block.galaxyspace.proxima_b_tallgrass_2|Proxima B Red Tallgrass|Proxima B Red Tallgrass
            block.galaxyspace.sponge_coral|Sponge Coral|海綿珊瑚
            block.galaxyspace.triton_geyser|Triton Geyser|海衛一間歇泉
            block.galaxyspace.triton_geyser_2|Small Triton Geyser|海衛一小型間歇泉
            block.galaxyspace.tube_coral|Tube Coral|管珊瑚
            block.galaxyspace.tube_coral_fan|Tube Coral Fan|管珊瑚扇
            block.galaxyspace.watergrass_red|Red Algae|紅藻
            block.galaxyspace.watergrass_slime_bottom|Slime Algae Base|粘性藻株底部
            block.galaxyspace.watergrass_slime_top|Slime Algae Top|粘性藻株頂部
            block.galaxyspace.watergrass_standart_bottom|Algae Base|藻株底部
            block.galaxyspace.watergrass_standart_middle|Algae|藻株
            block.galaxyspace.watergrass_standart_top|Algae Top|藻株頂部
            block.galaxyspace.watergrass_thick_green|Thick Algae|褐藻
            item.galaxyspace.tree_juice|Tree Juice|巴納德C樹脂
            item.galaxyspace.violet_reeds|Barnard C Violet Reeds|巴納德C紫蘆葦
            item.galaxyspace.water_grass|Barnard C Lichen|巴納德C地衣
            item.galaxyspace.yellow_fruits|Yellow Fruits|巴納德C黃果
            """;
        namesByLocale.lines().forEach(row -> {
            String[] parts = row.split("\\|", -1);
            names.put(parts[0], parts[english ? 1 : 2]);
        });
        return names;
    }

    private static Map<String, String> fluidEnglishExtras() {
        return withColoredGlass(fluidEnglishBase(), true);
    }

    private static Map<String, String> fluidChineseExtras() {
        return withColoredGlass(fluidChineseBase(), false);
    }

    private static Map<String, String> fluidEnglishBase() {
        return Map.ofEntries(
            Map.entry("block.galaxyspace.energy_pad", "Energy Pad"),
            Map.entry("block.galaxyspace.energy_pad.desc", "Charges all electrical items on the player and in their inventory."),
            Map.entry("block.galaxyspace.gas_burner", "Gas Burner"),
            Map.entry("block.galaxyspace.gas_burner.desc", "Burns supplied gases."),
            Map.entry("block.galaxyspace.gas_collector", "Gas Collector"),
            Map.entry("block.galaxyspace.gas_collector.desc", "Collects gases within its working radius. The radius can be extended by installing a module."),
            Map.entry("block.galaxyspace.gravitation_module", "Gravity Module"),
            Map.entry("block.galaxyspace.gravitation_module.desc", "Creates Earth-like gravity within a custom radius in all directions."),
            Map.entry("block.galaxyspace.hydroponic_base", "Hydroponic Base"),
            Map.entry("block.galaxyspace.hydroponic_base.desc", "Base block for a Hydroponic Farm. Install a few Hydroponic Farm blocks on top of this machine."),
            Map.entry("block.galaxyspace.hydroponic_farm", "Hydroponic Farm Block"),
            Map.entry("block.galaxyspace.hydroponic_farm.desc", "Install up to three above a Hydroponic Base. Required for the operation of a Hydroponic Farm."),
            Map.entry("block.galaxyspace.liquid_extractor", "Liquid Collector"),
            Map.entry("block.galaxyspace.liquid_extractor.desc", "Gathers liquid from below."),
            Map.entry("block.galaxyspace.liquid_separator", "Liquid Separator"),
            Map.entry("block.galaxyspace.liquid_separator.desc", "Separates liquids into elements or combines them."),
            Map.entry("block.galaxyspace.planet_shield", "Planetary Shield"),
            Map.entry("block.galaxyspace.planet_shield.desc", "Protects the area from falling meteorites."),
            Map.entry("block.galaxyspace.radiation_stabiliser", "Magnetic Field Generator"),
            Map.entry("block.galaxyspace.radiation_stabiliser.desc", "Creates a field that protects against solar radiation. The range can be extended by installing additional modules."),
            Map.entry("gui.gravity.radius.name", "Working area:"),
            Map.entry("gui.gravity.strength.name", "Gravity strength:"),
            Map.entry("block.galaxyspace.adv_wind_generator", "Advanced Wind Turbine"),
            Map.entry("block.galaxyspace.fuel_generator", "Fuel Generator"),
            Map.entry("block.galaxyspace.gas_generator", "Gas Generator"),
            Map.entry("block.galaxyspace.modern_single_solarpanel", "Modern Solar Mini-Panel"),
            Map.entry("block.galaxyspace.modern_solarpanel", "Hybrid Solar Panel"),
            Map.entry("block.galaxyspace.modern_storage_module", "Modern Energy Cluster"),
            Map.entry("block.galaxyspace.oxygen_storage_module_1", "Oxygen Storage Cluster"),
            Map.entry("block.galaxyspace.panel_controller", "Mini-Panels Controller"),
            Map.entry("block.galaxyspace.single_solarpanel", "Solar Mini-Panel"),
            Map.entry("block.galaxyspace.solarwind_panel", "Solar Wind Panel"),
            Map.entry("block.galaxyspace.wind_generator", "Wind Turbine"),
            Map.entry("item.galaxyspace.carbon_fan", "Carbon Fan"),
            Map.entry("item.galaxyspace.iron_fan", "Iron Fan"),
            Map.entry("item.galaxyspace.plastic_fan", "Plastic Fan"),
            Map.entry("item.galaxyspace.steel_fan", "Steel Fan"),
            Map.entry("gui.tank.oxygen_remaining", "Oxygen Remaining"),
            Map.entry("item.galaxyspace.cobalt_sword", "Cobalt Sword"),
            Map.entry("item.galaxyspace.cobalt_axe", "Cobalt Axe"),
            Map.entry("item.galaxyspace.cobalt_spade", "Cobalt Shovel"),
            Map.entry("item.galaxyspace.cobalt_hoe", "Cobalt Hoe"),
            Map.entry("item.galaxyspace.cobalt_pickaxe", "Cobalt Pickaxe"),
            Map.entry("item.galaxyspace.plasma_sword", "Plasma Sword"),
            Map.entry("item.galaxyspace.plasma_axe", "Plasma Axe"),
            Map.entry("item.galaxyspace.plasma_pickaxe", "Plasma Pickaxe"),
            Map.entry("item.galaxyspace.modern_battery", "Modern Battery"),
            Map.entry("item.galaxyspace.extra_battery", "Extra Battery"),
            Map.entry("item.galaxyspace.ultimate_battery", "Ultimate Battery"),
            Map.entry("item.galaxyspace.oxygen_tank_4", "Very Heavy Oxygen Tank"),
            Map.entry("item.galaxyspace.oxygen_tank_5", "Extremely Heavy Oxygen Tank"),
            Map.entry("item.galaxyspace.oxygen_tank_6", "Ultimate Oxygen Tank"),
            Map.entry("item.galaxyspace.oxygen_tank_epp_1", "Environmental Protection Oxygen Tank"),
            Map.entry("item.galaxyspace.wolf_thermal_suit", "Wolf Thermal Suit"),
            Map.entry("item.galaxyspace.module_electrolyse", "Electrolyser Module"),
            Map.entry("item.galaxyspace.module_expander", "Expander Module"),
            Map.entry("item.galaxyspace.module_stabiliser", "Stabilizer Module"),
            Map.entry("item.galaxyspace.hydrogen_canister", "Hydrogen Canister"),
            Map.entry("item.galaxyspace.ethane_canister", "Ethane Canister"),
            Map.entry("item.galaxyspace.em_canister", "Ethane-Methane Canister"),
            Map.entry("item.galaxyspace.helium_canister", "Helium-3 Canister"),
            Map.entry("item.galaxyspace.hh_canister", "Helium-Hydrogen Canister"),
            Map.entry("item.galaxyspace.naturegas_canister", "Natural Gas Canister"),
            Map.entry("gui.status.heat.name", "Heat"),
            Map.entry("gui.plasma_tools.desc", "High-tech instruments using plasma. When used, they consume a plasma charge and heat up. Automatically replenishes the charge from capsules in the inventory. Does not break."),
            Map.entry("gui.tank.passive_oxygen_regen.desc1", "Passively generates oxygen"),
            Map.entry("gui.tank.passive_oxygen_regen.desc2", "if the player is in an oxygen-filled area (bubble, sealed room)."),
            Map.entry("gui.schematic_oxtanks.desc", "Oxygen EPP Tank"),
            Map.entry("item.galaxyspace.schematic_oxygen_tank", "Oxygen EPP Tank"),
            Map.entry("gui.module.epp", "Environmental Protection Oxygen Tank"),
            Map.entry("gui.module.epp.desc", "Passively generates oxygen if the player is in an oxygen-filled area (bubble, sealed room)."),
            Map.entry("itemGroup.galaxyspace.galaxyspace_blocks", "GalaxySpace: Blocks"),
            Map.entry("itemGroup.galaxyspace.galaxyspace_items", "GalaxySpace: Items"),
            Map.entry("itemGroup.galaxyspace.galaxyspace_armor", "GalaxySpace: Armor"),
            Map.entry("itemGroup.galaxyspace.galaxyspace_rocket", "GalaxySpace: Rockets"),
            Map.entry("fluid.galaxyspace.liquidethanemethane", "Liquid Ethane-Methane"),
            Map.entry("fluid.galaxyspace.helium3", "Helium-3"),
            Map.entry("fluid.galaxyspace.ethane", "Ethane"),
            Map.entry("fluid.galaxyspace.heliumhydrogen", "Liquid Helium-Hydrogen"),
            Map.entry("fluid.galaxyspace.naturegas", "Natural Gas"),
            Map.entry("item.galaxyspace.liquidethanemethane_bucket", "Liquid Ethane-Methane Bucket"),
            Map.entry("item.galaxyspace.heliumhydrogen_bucket", "Liquid Helium-Hydrogen Bucket")
            ,Map.entry("block.galaxyspace.advanced_circuit_fabricator", "Advanced Circuit Fabricator")
            ,Map.entry("block.galaxyspace.universal_recycler", "Universal Recycler")
            ,Map.entry("block.galaxyspace.assembly_machine", "Assembler")
            ,Map.entry("block.galaxyspace.rocket_assembler", "Rocket Assembler")
            ,Map.entry("block.galaxyspace.futureglass_none", "Future Glass")
            ,Map.entry("entity.galaxyspace.evolved_coldblaze", "Evolved Cold Blaze")
            ,Map.entry("entity.galaxyspace.astro_wolf", "Astro Wolf")
            ,Map.entry("entity.galaxyspace.evolved_boss_blaze", "Ceres Blaze Boss")
            ,Map.entry("entity.galaxyspace.evolved_boss_ghast", "Io Ghast Boss")
            ,Map.entry("block.galaxyspace.treasure_t4", "Tier 4 Treasure Chest")
            ,Map.entry("block.galaxyspace.treasure_t5", "Tier 5 Treasure Chest")
            ,Map.entry("item.galaxyspace.rocket_tier_4", "Tier 4 Rocket")
            ,Map.entry("item.galaxyspace.rocket_tier_5", "Tier 5 Rocket")
            ,Map.entry("item.galaxyspace.rocket_tier_6", "Tier 6 Rocket")
            ,Map.entry("entity.galaxyspace.rocket_tier_4", "Tier 4 Rocket")
            ,Map.entry("entity.galaxyspace.rocket_tier_5", "Tier 5 Rocket")
            ,Map.entry("entity.galaxyspace.rocket_tier_6", "Tier 6 Rocket")
            ,Map.entry("block.galaxyspace.modification_table", "Modification Table")
            ,Map.entry("item.galaxyspace.space_suit_head", "Spacesuit Helmet")
            ,Map.entry("item.galaxyspace.space_suit_chest", "Spacesuit Chestplate")
            ,Map.entry("item.galaxyspace.space_suit_legs", "Spacesuit Leggings")
            ,Map.entry("item.galaxyspace.space_suit_feet", "Spacesuit Boots")
            ,Map.entry("item.galaxyspace.space_suit_light_head", "Light Spacesuit Helmet")
            ,Map.entry("item.galaxyspace.space_suit_light_chest", "Light Spacesuit Chestplate")
            ,Map.entry("item.galaxyspace.space_suit_light_legs", "Light Spacesuit Leggings")
            ,Map.entry("item.galaxyspace.space_suit_light_feet", "Light Spacesuit Boots")
            ,Map.entry("item.galaxyspace.jetpack", "Electric Jetpack")
            ,Map.entry("item.galaxyspace.advanced_battery", "Advanced Battery")
            ,Map.entry("item.galaxyspace.cobalt_helmet", "Cobalt Helmet")
            ,Map.entry("item.galaxyspace.cobalt_chest", "Cobalt Chestplate")
            ,Map.entry("item.galaxyspace.cobalt_legs", "Cobalt Leggings")
            ,Map.entry("item.galaxyspace.cobalt_boots", "Cobalt Boots")
            ,Map.entry("item.galaxyspace.ice_bucket", "Ice Bucket")
            ,Map.entry("gui.tier3.desc", "Tier 3")
            ,Map.entry("gui.tier4.desc", "Tier 4")
            ,Map.entry("gui.spacesuit.type", "Space suit type:")
            ,Map.entry("gui.spacesuit.type.1", "Light")
            ,Map.entry("gui.spacesuit.type.2", "Heavy")
            ,Map.entry("gui.spacesuit.desc.light", "The light spacesuit protects from solar radiation.")
            ,Map.entry("gui.spacesuit.desc.heavy", "The heavy spacesuit protects from solar radiation and stabilizes atmospheric pressure.")
            ,Map.entry("gui.module.available_modules", "Available modules:")
            ,Map.entry("gui.module.list", "List of modules:")
            ,Map.entry("gui.module.active", "Active module")
            ,Map.entry("gui.module.passive", "Passive module")
            ,Map.entry("gui.module.empty_slot", "Empty slot. Place a module in the slot.")
            ,Map.entry("gui.module.autofeeding", "Autofeeding")
            ,Map.entry("gui.module.autofeeding.desc", "Automatically consumes food from the inventory, satiating the player.")
            ,Map.entry("gui.module.sensor", "Sensor Glasses")
            ,Map.entry("gui.module.sensor.desc", "Adds Sensor Glasses to the helmet. Displays nearby ores and monsters.")
            ,Map.entry("gui.module.water_breathing", "Water Breathing")
            ,Map.entry("gui.module.water_breathing.desc", "This module allows you to stay underwater much longer by consuming oxygen from your tanks.")
            ,Map.entry("gui.module.nightvision", "Night Vision")
            ,Map.entry("gui.module.nightvision.desc", "Allows you to see in the dark. Useful for exploring dark places without torches.")
            ,Map.entry("gui.module.jetpack", "Electric Jetpack")
            ,Map.entry("gui.module.jetpack.desc", "Integrated jetpack. Allows you to flutter like a butterfly until the chestplate's charge runs out.")
            ,Map.entry("gui.module.gravity", "Gravity Force")
            ,Map.entry("gui.module.gravity.desc", "The layer of magnesium plates gives the effect of gravity. Adaptation on planets is now much easier!")
            ,Map.entry("gui.module.stepassist", "Bigger Step")
            ,Map.entry("gui.module.stepassist.desc", "Installing a slimeball seems useless... But now you can run up blocks like a staircase!")
            ,Map.entry("gui.module.jump", "High Jump")
            ,Map.entry("gui.module.jump.desc", "Installing pistons was a good idea! Now you can jump twice as high as usual!")
            ,Map.entry("gui.module.speed", "Speed Boosters")
            ,Map.entry("gui.module.speed.desc", "Installing boosters slightly increases your running speed. Now you can run away from enemies even faster!")
            ,Map.entry("gui.module.energy", "Advanced Battery")
            ,Map.entry("gui.module.energy.desc", "Doubles the maximum energy supply limit.")
            ,Map.entry("gui.module.protection", "Protection")
            ,Map.entry("gui.module.protection.desc", "Cobalt inserts in the suit give you extra protection against damage.")
            ,Map.entry("gui.message.required_equipment.name", "Required equipment")
            ,Map.entry("item_desc.shift.name", "Press %s for more info")
            ,Map.entry("key.categories.galaxyspace", "GalaxySpace")
            ,Map.entry("item.galaxyspace.thermal_helm", "Thermal Padding Helmet")
            ,Map.entry("item.galaxyspace.thermal_chestplate", "Thermal Padding Chestpiece")
            ,Map.entry("item.galaxyspace.thermal_leggings", "Thermal Padding Leggings")
            ,Map.entry("item.galaxyspace.thermal_boots", "Thermal Padding Boots")
            ,Map.entry("keybind.togglehelmet.name", "Toggle spacesuit helmet modules")
            ,Map.entry("keybind.togglechest.name", "Toggle spacesuit chestplate modules")
            ,Map.entry("keybind.togglelegs.name", "Toggle spacesuit leggings modules")
            ,Map.entry("keybind.toggleboots.name", "Toggle spacesuit boots modules")
            ,Map.entry("item.galaxyspace.ion_engine", "Ion Engine")
            ,Map.entry("gui.message.now_noshield", "Your shield controller broke!")
            // en_US.lang:505,570 (AntiRadiation names itself effect.antiradiation; the lang file used potion.*).
            ,Map.entry("effect.galaxyspace.antiradiation", "Anti-Radiation Effect")
            ,Map.entry("gui.message.noradiation", "You don't have solar radiation! That's a good thing!")
            // ItemBasicGS.addInformation:115-144 / en_US.lang:533-572; gui.seconds is GC core en_us.lang.
            ,Map.entry("gui.temp_shield_control.desc", "Provides protection against atmospheric corrosion, but degrades over time.")
            ,Map.entry("gui.emergency_portable_teleport.desc", "Emergency teleport to anchor point. Triggers with HP below 6. Shift + Right-click to set destination point, Right-click to turn on/off.")
            ,Map.entry("gui.message.can_find_in_dungeon", "Can be found in dungeons.")
            ,Map.entry("gui.charge", "Charge:")
            ,Map.entry("gui.seconds", "s")
            ,Map.entry("gui.not_attached.desc", "Not attached")
            ,Map.entry("gui.attached.desc", "Attached:")
            ,Map.entry("gui.enabled.desc", "Enabled")
            ,Map.entry("gui.message.invalid_teleport_conf", "Invalid teleport configuration or no energy.")
            ,Map.entry("item.galaxyspace.sublight_engine", "Sublight Engine")
            ,Map.entry("engine.galaxyspace.ion_engine", "Ion Engine")
            ,Map.entry("engine.galaxyspace.sublight_engine", "Sublight Engine")
            ,Map.entry("gui.galaxyspace.install_module", "Install")
            ,Map.entry("gui.galaxyspace.remove_module", "Remove")
            ,Map.entry("gui.galaxyspace.nasa_part_3", "Heavy Booster")
            ,Map.entry("gui.galaxyspace.nasa_part_0", "Rocket Cone")
            ,Map.entry("gui.galaxyspace.nasa_part_1", "Rocket Body")
            ,Map.entry("gui.galaxyspace.nasa_part_2", "Rocket Engine")
            ,Map.entry("gui.galaxyspace.nasa_schematic", "Add Schematic")
            ,Map.entry("gui.galaxyspace.schematic_unlock", "Unlock")
            ,Map.entry("gui.galaxyspace.schematic_back", "Back")
            ,Map.entry("gui.galaxyspace.schematic_next", "Next")
            ,Map.entry("gui.galaxyspace.schematic_insert", "Insert a rocket part schematic")
            ,Map.entry("gui.galaxyspace.nasa_full_fuel", "Requires a full fuel canister (1000 mB)")
            ,Map.entry("tooltip.galaxyspace.advanced_rocket_disabled", "Disabled. See new recipe in JEI/NEI!")
            ,Map.entry("gui.galaxyspace.nasa_part_4", "Durable Rocket Vane")
            ,Map.entry("gui.galaxyspace.nasa_part_locked", "Schematic not unlocked")
            ,Map.entry("gui.galaxyspace.part_schematic_unlocked", "Schematic unlocked")
            ,Map.entry("gui.galaxyspace.part_schematic_known", "Schematic already known")
        );
    }

    private static List<Phase3DataGenerators.BlockDefinition> geyserBlockDefinitions() {
        var english = worldBlockNames(true);
        var chinese = worldBlockNames(false);
        return GSBlocks.WORLD_BLOCKS.entrySet().stream()
            .filter(entry -> entry.getKey().contains("geyser"))
            .map(entry -> {
                String key = "block.galaxyspace." + entry.getKey();
                boolean europa = entry.getKey().startsWith("europa");
                return new Phase3DataGenerators.BlockDefinition(entry.getValue(), null,
                    english.get(key), chinese.get(key),
                    Phase3DataGenerators.Tool.PICKAXE, europa ? Phase3DataGenerators.Tier.NONE : Phase3DataGenerators.Tier.IRON,
                    List.of(), List.of(), entry.getValue());
            }).toList();
    }

    private static List<Phase3DataGenerators.BlockDefinition> phase14Blocks() {
        List<Phase3DataGenerators.BlockDefinition> result = new ArrayList<>();
        GSBlocks.PHASE14_BLOCKS.forEach((id, value) -> {
            boolean ore = id.endsWith("_ore");
            Phase3DataGenerators.Tool tool = id.endsWith("_dirt") || id.equals("barnarda_c_grass")
                || id.contains("snowy_") || id.endsWith("_sand")
                ? Phase3DataGenerators.Tool.SHOVEL
                : id.endsWith("_oak_planks") ? Phase3DataGenerators.Tool.AXE : Phase3DataGenerators.Tool.PICKAXE;
            Phase3DataGenerators.Tier tier = ore ? Phase3DataGenerators.Tier.IRON : Phase3DataGenerators.Tier.NONE;
            List<net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block>> blockTags = ore
                ? List.of(Tags.Blocks.ORES) : List.of();
            List<net.minecraft.tags.TagKey<net.minecraft.world.item.Item>> itemTags = ore
                ? List.of(Tags.Items.ORES) : List.of();
            java.util.function.Supplier<? extends net.minecraft.world.level.ItemLike> drop = value;
            if (id.equals("barnarda_c_grass")) drop = GSBlocks.PHASE14_BLOCKS.get("barnarda_c_dirt");
            else if (id.contains("coal_ore")) drop = () -> net.minecraft.world.item.Items.COAL;
            else if (id.contains("redstone_ore")) drop = () -> net.minecraft.world.item.Items.REDSTONE;
            else if (id.contains("lapis_ore")) drop = () -> net.minecraft.world.item.Items.LAPIS_LAZULI;
            else if (id.contains("diamond_ore")) drop = () -> net.minecraft.world.item.Items.DIAMOND;
            else if (id.contains("quartz_ore")) drop = () -> net.minecraft.world.item.Items.QUARTZ;
            else if (id.contains("silicon_ore")) drop = dev.galacticraftlegacy.galacticraft.registry.GCItems.RAW_SILICON;
            else if (id.contains("onyx_ore")) drop = GSItems.ONYX;
            result.add(new Phase3DataGenerators.BlockDefinition(value, location("block/" + id), title(id), title(id),
                tool, tier, blockTags, itemTags, drop));
        });
        return List.copyOf(result);
    }

    private static String title(String id) {
        StringBuilder result = new StringBuilder();
        for (String part : id.split("_")) {
            if (!result.isEmpty()) result.append(' ');
            result.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return result.toString().replace("Tauceti", "Tau Ceti");
    }

    private static Map<String, String> fluidChineseBase() {
        return Map.ofEntries(
            Map.entry("block.galaxyspace.energy_pad", "充能板"),
            Map.entry("block.galaxyspace.energy_pad.desc", "為玩家攜帶的物品和裝備充能。"),
            Map.entry("block.galaxyspace.gas_burner", "焚氣爐"),
            Map.entry("block.galaxyspace.gas_burner.desc", "燒掉廢氣。"),
            Map.entry("block.galaxyspace.gas_collector", "气体收集器"),
            Map.entry("block.galaxyspace.gas_collector.desc", "採集作業半徑內的氣體。 支援模塊擴展範圍。"),
            Map.entry("block.galaxyspace.gravitation_module", "重力单元"),
            Map.entry("block.galaxyspace.gravitation_module.desc", "在指定的半徑內創建類似地球的重力場。"),
            Map.entry("block.galaxyspace.hydroponic_base", "水培基座"),
            Map.entry("block.galaxyspace.hydroponic_base.desc", "水培農場的基底方塊。 应在上方安裝農場方塊。"),
            Map.entry("block.galaxyspace.hydroponic_farm", "水培農場方塊"),
            Map.entry("block.galaxyspace.hydroponic_farm.desc", "安裝在水培基座的頂部。 是水耕農場運作的必要設備。最多可以設置3層。"),
            Map.entry("block.galaxyspace.liquid_extractor", "液體抽取器"),
            Map.entry("block.galaxyspace.liquid_extractor.desc", "收集自身下方的液體。"),
            Map.entry("block.galaxyspace.liquid_separator", "流體分離器"),
            Map.entry("block.galaxyspace.liquid_separator.desc", "將一種流體分離成其組成部分或將這些部分組合在一起。"),
            Map.entry("block.galaxyspace.planet_shield", "行星護盾"),
            Map.entry("block.galaxyspace.planet_shield.desc", "保護區域免於墜落的隕石。"),
            Map.entry("block.galaxyspace.radiation_stabiliser", "磁場產生器"),
            Map.entry("block.galaxyspace.radiation_stabiliser.desc", "創建一個防止恆星輻射的力場。 支援模塊擴展範圍。"),
            Map.entry("gui.gravity.radius.name", "動作半徑："),
            Map.entry("block.galaxyspace.adv_wind_generator", "??風力發電機"),
            Map.entry("block.galaxyspace.fuel_generator", "燃油發電機"),
            Map.entry("block.galaxyspace.gas_generator", "燃氣發電機"),
            Map.entry("block.galaxyspace.modern_single_solarpanel", "現代太陽能微型面板"),
            Map.entry("block.galaxyspace.modern_solarpanel", "複合式太陽能板"),
            Map.entry("block.galaxyspace.modern_storage_module", "現代能源簇"),
            Map.entry("block.galaxyspace.oxygen_storage_module_1", "儲氧簇"),
            Map.entry("block.galaxyspace.panel_controller", "微型面板控制器"),
            Map.entry("block.galaxyspace.single_solarpanel", "太陽能微型面板"),
            Map.entry("block.galaxyspace.solarwind_panel", "太陽風板"),
            Map.entry("block.galaxyspace.wind_generator", "風力發電機"),
            Map.entry("item.galaxyspace.carbon_fan", "碳扇葉"),
            Map.entry("item.galaxyspace.iron_fan", "鐵扇葉"),
            Map.entry("item.galaxyspace.plastic_fan", "塑料扇葉"),
            Map.entry("item.galaxyspace.steel_fan", "鋼扇葉"),
            Map.entry("gui.tank.oxygen_remaining", "氧氣剩餘"),
            Map.entry("item.galaxyspace.cobalt_sword", "鈷劍"),
            Map.entry("item.galaxyspace.cobalt_axe", "鈷斧"),
            Map.entry("item.galaxyspace.cobalt_spade", "鈷鏟"),
            Map.entry("item.galaxyspace.cobalt_hoe", "鈷鋤"),
            Map.entry("item.galaxyspace.cobalt_pickaxe", "鈷鎬"),
            Map.entry("item.galaxyspace.plasma_sword", "等離子劍"),
            Map.entry("item.galaxyspace.plasma_axe", "等離子斧"),
            Map.entry("item.galaxyspace.plasma_pickaxe", "等離子鎬"),
            Map.entry("item.galaxyspace.modern_battery", "現代電池"),
            Map.entry("item.galaxyspace.extra_battery", "精英電池"),
            Map.entry("item.galaxyspace.ultimate_battery", "終極電池"),
            Map.entry("item.galaxyspace.oxygen_tank_4", "超重型氧氣罐"),
            Map.entry("item.galaxyspace.oxygen_tank_5", "極重型氧氣罐"),
            Map.entry("item.galaxyspace.oxygen_tank_6", "超極重型氧氣罐"),
            Map.entry("item.galaxyspace.oxygen_tank_epp_1", "環保氧氣罐"),
            Map.entry("item.galaxyspace.wolf_thermal_suit", "犬用保暖服"),
            Map.entry("item.galaxyspace.module_electrolyse", "電解模組"),
            Map.entry("item.galaxyspace.module_expander", "拓展模組"),
            Map.entry("item.galaxyspace.module_stabiliser", "穩定模組"),
            Map.entry("item.galaxyspace.hydrogen_canister", "氫氣罐"),
            Map.entry("item.galaxyspace.ethane_canister", "乙烷罐"),
            Map.entry("item.galaxyspace.em_canister", "乙烷-甲烷混合物罐"),
            Map.entry("item.galaxyspace.helium_canister", "氦-3罐"),
            Map.entry("item.galaxyspace.hh_canister", "氫氦混合物罐"),
            Map.entry("item.galaxyspace.naturegas_canister", "天然氣罐"),
            Map.entry("gui.status.heat.name", "熱"),
            Map.entry("gui.plasma_tools.desc", "使用等離子體的高級工具。 使用時消耗等離子體預熱。 自動使用玩家攜帶的等離子體罐進行填充。 不會損壞。"),
            Map.entry("gui.tank.passive_oxygen_regen.desc1", "被動產生氧氣"),
            Map.entry("gui.tank.passive_oxygen_regen.desc2", "如果玩家在合適的範圍內（氣泡，密封的空間）。"),
            Map.entry("gui.schematic_oxtanks.desc", "環保型氧氣罐"),
            Map.entry("item.galaxyspace.schematic_oxygen_tank", "環保型氧氣罐"),
            Map.entry("gui.module.epp", "環保氧氣罐"),
            Map.entry("gui.module.epp.desc", "被動產生氧氣 如果玩家在合適的範圍內（氣泡，密封的空間）。"),
            Map.entry("itemGroup.galaxyspace.galaxyspace_blocks", "星空|方塊"),
            Map.entry("itemGroup.galaxyspace.galaxyspace_items", "星空|物品"),
            Map.entry("itemGroup.galaxyspace.galaxyspace_armor", "星空|裝備"),
            Map.entry("itemGroup.galaxyspace.galaxyspace_rocket", "星空|火箭"),
            Map.entry("fluid.galaxyspace.liquidethanemethane", "液態乙烷甲烷"),
            Map.entry("fluid.galaxyspace.helium3", "氦-3"),
            Map.entry("fluid.galaxyspace.ethane", "乙烷"),
            Map.entry("fluid.galaxyspace.heliumhydrogen", "液態氦氫"),
            Map.entry("fluid.galaxyspace.naturegas", "天然氣"),
            Map.entry("item.galaxyspace.liquidethanemethane_bucket", "液態乙烷甲烷桶"),
            Map.entry("item.galaxyspace.heliumhydrogen_bucket", "液態氦氫桶")
            ,Map.entry("block.galaxyspace.advanced_circuit_fabricator", "進階電路製造機")
            ,Map.entry("block.galaxyspace.universal_recycler", "通用回收機")
            ,Map.entry("block.galaxyspace.assembly_machine", "組裝機")
            ,Map.entry("block.galaxyspace.rocket_assembler", "火箭組裝機")
            ,Map.entry("block.galaxyspace.futureglass_none", "未來玻璃")
            ,Map.entry("entity.galaxyspace.evolved_coldblaze", "進化寒冰烈焰使者")
            ,Map.entry("entity.galaxyspace.astro_wolf", "太空狼")
            ,Map.entry("entity.galaxyspace.evolved_boss_blaze", "穀神星烈焰首領")
            ,Map.entry("entity.galaxyspace.evolved_boss_ghast", "木衛一地獄幽靈首領")
            ,Map.entry("block.galaxyspace.treasure_t4", "四階地牢寶箱")
            ,Map.entry("block.galaxyspace.treasure_t5", "五階地牢寶箱")
            ,Map.entry("item.galaxyspace.rocket_tier_4", "四階火箭")
            ,Map.entry("item.galaxyspace.rocket_tier_5", "五階火箭")
            ,Map.entry("item.galaxyspace.rocket_tier_6", "六階火箭")
            ,Map.entry("entity.galaxyspace.rocket_tier_4", "四階火箭")
            ,Map.entry("entity.galaxyspace.rocket_tier_5", "五階火箭")
            ,Map.entry("entity.galaxyspace.rocket_tier_6", "六階火箭")
            ,Map.entry("block.galaxyspace.modification_table", "改造桌")
            ,Map.entry("item.galaxyspace.space_suit_head", "重型太空裝頭盔")
            ,Map.entry("item.galaxyspace.space_suit_chest", "重型太空裝胸甲")
            ,Map.entry("item.galaxyspace.space_suit_legs", "重型太空裝護腿")
            ,Map.entry("item.galaxyspace.space_suit_feet", "重型太空裝靴子")
            ,Map.entry("item.galaxyspace.space_suit_light_head", "輕型太空裝頭盔")
            ,Map.entry("item.galaxyspace.space_suit_light_chest", "輕型太空裝胸甲")
            ,Map.entry("item.galaxyspace.space_suit_light_legs", "輕型太空裝護腿")
            ,Map.entry("item.galaxyspace.space_suit_light_feet", "輕型太空裝靴子")
            ,Map.entry("item.galaxyspace.jetpack", "電力噴射背包")
            ,Map.entry("item.galaxyspace.advanced_battery", "高級電池")
            ,Map.entry("item.galaxyspace.cobalt_helmet", "鈷頭盔")
            ,Map.entry("item.galaxyspace.cobalt_chest", "鈷胸甲")
            ,Map.entry("item.galaxyspace.cobalt_legs", "鈷護腿")
            ,Map.entry("item.galaxyspace.cobalt_boots", "鈷靴子")
            ,Map.entry("item.galaxyspace.ice_bucket", "冰桶")
            ,Map.entry("gui.tier3.desc", "三階")
            ,Map.entry("gui.tier4.desc", "四階")
            ,Map.entry("gui.spacesuit.type", "太空服類型:")
            ,Map.entry("gui.spacesuit.type.1", "輕型")
            ,Map.entry("gui.spacesuit.type.2", "重型")
            ,Map.entry("gui.spacesuit.desc.light", "輕型太空服幫助玩家抵抗恆星輻射。")
            ,Map.entry("gui.spacesuit.desc.heavy", "重型太空服幫助玩家抵抗恆星輻射並能穩定內部氣壓。")
            ,Map.entry("gui.module.available_modules", "可用模組:")
            ,Map.entry("gui.module.list", "模組列表:")
            ,Map.entry("gui.module.active", "主動模組")
            ,Map.entry("gui.module.passive", "被動模組")
            ,Map.entry("gui.module.empty_slot", "空槽。 放入物品加裝模組。")
            ,Map.entry("gui.module.sensor", "感測眼鏡")
            ,Map.entry("gui.module.sensor.desc", "在頭盔上增加了感測眼鏡。 掃描玩家周圍的區域，然後在螢幕上顯示礦石。還突出顯示怪物。")
            ,Map.entry("gui.module.water_breathing", "水肺")
            ,Map.entry("gui.module.water_breathing.desc", "消耗攜帶的氧氣用於在水下呼吸。")
            ,Map.entry("gui.module.nightvision", "夜視")
            ,Map.entry("gui.module.nightvision.desc", "讓我們在黑暗中看。 對於黑暗的地方有用且不需要火把。")
            ,Map.entry("gui.module.jetpack", "電力噴射背包")
            ,Map.entry("gui.module.jetpack.desc", "安裝噴氣背包。 使您像蝴蝶一樣飛翔，直到胸甲中的電力耗盡。")
            ,Map.entry("gui.module.gravity", "重力")
            ,Map.entry("gui.module.gravity.desc", "事實證明，鎂板具有重力作用。 現在，適應行星要好得多！")
            ,Map.entry("gui.module.stepassist", "增加步伐")
            ,Map.entry("gui.module.stepassist.desc", "也許不容易看出史萊姆球對這個裝置的作用...不過它能幫助您平滑地跑上一格高的方塊！")
            ,Map.entry("gui.module.jump", "跳躍")
            ,Map.entry("gui.module.jump.desc", "安裝活塞是一個好主意。 現在您的跳躍比平時高2倍！")
            ,Map.entry("gui.module.speed", "助跑器")
            ,Map.entry("gui.module.speed.desc", "安裝加速器可以稍微提高移動速度。 現在您可以更快地逃離敵人！")
            ,Map.entry("gui.module.energy", "高級電池")
            ,Map.entry("gui.module.energy.desc", "最大能量供應增加2倍。")
            ,Map.entry("gui.module.protection", "防護")
            ,Map.entry("gui.module.protection.desc", "加裝鈷內襯增加額外護甲。")
            ,Map.entry("gui.message.required_equipment.name", "所需裝備")
            ,Map.entry("item_desc.shift.name", "按住%s查看詳情")
            ,Map.entry("key.categories.galaxyspace", "GalaxySpace")
            ,Map.entry("item.galaxyspace.thermal_helm", "熱力頭盔")
            ,Map.entry("item.galaxyspace.thermal_chestplate", "熱力胸甲")
            ,Map.entry("item.galaxyspace.thermal_leggings", "熱力護腿")
            ,Map.entry("item.galaxyspace.thermal_boots", "熱力靴子")
            ,Map.entry("gui.module.autofeeding", "自動進食")
            ,Map.entry("gui.module.autofeeding.desc", "自動消耗物品欄中的食物來補充飢餓值。")
            ,Map.entry("keybind.togglehelmet.name", "切換太空服頭盔模組")
            ,Map.entry("keybind.togglechest.name", "切換太空服胸甲模組")
            ,Map.entry("keybind.togglelegs.name", "切換太空服護腿模組")
            ,Map.entry("keybind.toggleboots.name", "切換太空服靴子模組")
            ,Map.entry("item.galaxyspace.ion_engine", "離子引擎")
            ,Map.entry("gui.message.now_noshield", "你的護盾控制器毀損了!")
            // zh_TW.lang:472,539.
            ,Map.entry("effect.galaxyspace.antiradiation", "抗輻射")
            ,Map.entry("gui.message.noradiation", "您沒有受到恆星輻射！ 很好！")
            // zh_TW.lang:501-541; garbled originals corrected (501 "而而", 502 simplified 将, 515 "已安裝ed:", 541 "可再").
            ,Map.entry("gui.temp_shield_control.desc", "抵抗大氣腐蝕，不過會隨著時間流逝而損耗。")
            ,Map.entry("gui.emergency_portable_teleport.desc", "緊急將玩家傳送到標定點，生命低於6時生效。Shift+右擊在任何方塊上標定點，右擊啟用/禁用。")
            ,Map.entry("gui.message.can_find_in_dungeon", "可在地牢裡發現。")
            ,Map.entry("gui.charge", "充能:")
            ,Map.entry("gui.seconds", "秒")
            ,Map.entry("gui.not_attached.desc", "未安裝")
            ,Map.entry("gui.attached.desc", "已安裝:")
            ,Map.entry("gui.enabled.desc", "啟動")
            ,Map.entry("gui.message.invalid_teleport_conf", "無效的傳送配置或沒有能量。")
            ,Map.entry("item.galaxyspace.sublight_engine", "亞光速引擎")
            ,Map.entry("engine.galaxyspace.ion_engine", "離子引擎")
            ,Map.entry("engine.galaxyspace.sublight_engine", "亞光速引擎")
            ,Map.entry("gui.galaxyspace.install_module", "安裝")
            ,Map.entry("gui.galaxyspace.remove_module", "拆卸")
            ,Map.entry("gui.galaxyspace.nasa_part_3", "重型助推器")
            ,Map.entry("gui.galaxyspace.nasa_part_0", "火箭錐頭")
            ,Map.entry("gui.galaxyspace.nasa_part_1", "火箭筒身")
            ,Map.entry("gui.galaxyspace.nasa_part_2", "火箭引擎")
            ,Map.entry("gui.galaxyspace.nasa_schematic", "加入圖紙")
            ,Map.entry("gui.galaxyspace.schematic_unlock", "解鎖")
            ,Map.entry("gui.galaxyspace.schematic_back", "上一頁")
            ,Map.entry("gui.galaxyspace.schematic_next", "下一頁")
            ,Map.entry("gui.galaxyspace.schematic_insert", "放入火箭部件圖紙")
            ,Map.entry("gui.galaxyspace.nasa_full_fuel", "需要裝滿燃料的罐子（1000 mB）")
            // GSClientTickHandler.java:92-93; Chinese translated from the original English.
            ,Map.entry("tooltip.galaxyspace.advanced_rocket_disabled", "已停用。請在 JEI/NEI 查看新配方！")
            ,Map.entry("gui.galaxyspace.nasa_part_4", "耐用火箭尾翼")
            ,Map.entry("gui.galaxyspace.nasa_part_locked", "尚未解鎖此圖紙")
            ,Map.entry("gui.galaxyspace.part_schematic_unlocked", "已解鎖圖紙")
            ,Map.entry("gui.galaxyspace.part_schematic_known", "已知此圖紙")
        );
    }

    private static Phase3DataGenerators.BlockDefinition block(
        net.minecraftforge.registries.RegistryObject<net.minecraft.world.level.block.Block> block,
        ResourceLocation texture,
        String english,
        String chinese
    ) {
        return Phase3DataGenerators.BlockDefinition.selfDropping(
            block,
            texture,
            english,
            chinese,
            Phase3DataGenerators.Tool.PICKAXE,
            Phase3DataGenerators.Tier.IRON,
            List.of(),
            List.of()
        );
    }

    private static Phase3DataGenerators.BlockDefinition ore(
        net.minecraftforge.registries.RegistryObject<net.minecraft.world.level.block.Block> block,
        ResourceLocation texture,
        String english,
        String chinese,
        List<net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block>> extraBlockTags,
        List<net.minecraft.tags.TagKey<net.minecraft.world.item.Item>> extraItemTags
    ) {
        return Phase3DataGenerators.BlockDefinition.selfDropping(
            block,
            texture,
            english,
            chinese,
            Phase3DataGenerators.Tool.PICKAXE,
            Phase3DataGenerators.Tier.IRON,
            concat(Tags.Blocks.ORES, extraBlockTags),
            concat(Tags.Items.ORES, extraItemTags)
        );
    }

    /**
     * DungeonBlocks:37 setHarvestLevel("pickaxe", 3) → mineable/pickaxe + needs_diamond_tool; func_180660_a:51-57 and
     * func_180651_a:59-65 drop the block itself with its own metadata, so each variant self-drops. Null texture: the
     * two-layer models (original models/block/{ceres,io}_bricks.json, parent galaxyspace:block/dungeon_bricks) and the
     * item models are hand-written main resources, exactly like the deco metal blocks.
     */
    private static Phase3DataGenerators.BlockDefinition dungeonBricks(
        net.minecraftforge.registries.RegistryObject<net.minecraft.world.level.block.Block> block,
        String english,
        String chinese
    ) {
        return Phase3DataGenerators.BlockDefinition.selfDropping(
            block,
            null,
            english,
            chinese,
            Phase3DataGenerators.Tool.PICKAXE,
            Phase3DataGenerators.Tier.DIAMOND,
            List.of(),
            List.of()
        );
    }

    private static Phase3DataGenerators.ItemDefinition item(
        net.minecraftforge.registries.RegistryObject<net.minecraft.world.item.Item> item,
        ResourceLocation texture,
        String english,
        String chinese,
        List<net.minecraft.tags.TagKey<net.minecraft.world.item.Item>> tags
    ) {
        return new Phase3DataGenerators.ItemDefinition(item, texture, english, chinese, tags);
    }

    private static <T> List<T> concat(T first, List<T> rest) {
        ArrayList<T> values = new ArrayList<>();
        values.add(first);
        values.addAll(rest);
        return List.copyOf(values);
    }

    private static ResourceLocation location(String path) {
        return ResourceLocation.fromNamespaceAndPath(GalaxySpaceLegacy.MOD_ID, path);
    }

    private static ResourceLocation minecraft(String path) {
        return ResourceLocation.fromNamespaceAndPath("minecraft", path);
    }
}
