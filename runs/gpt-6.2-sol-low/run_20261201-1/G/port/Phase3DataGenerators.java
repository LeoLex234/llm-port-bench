package dev.galacticraftlegacy.galacticraft.data;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.data.tags.ItemTagsProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraftforge.client.model.generators.BlockStateProvider;
import net.minecraftforge.client.model.generators.ItemModelProvider;
import net.minecraftforge.client.model.generators.ModelFile;
import net.minecraftforge.common.data.BlockTagsProvider;
import net.minecraftforge.common.data.ExistingFileHelper;
import net.minecraftforge.common.data.LanguageProvider;
import net.minecraftforge.data.event.GatherDataEvent;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Shared, deterministic generators for the evidence-backed phase-three registry batch. */
public final class Phase3DataGenerators {
    private Phase3DataGenerators() {
    }

    public static void register(
        GatherDataEvent event,
        String providerModId,
        List<NamespaceData> namespaces,
        List<NineGridRecipe> nineGridRecipes,
        List<SmeltingRecipe> smeltingRecipes
    ) {
        PackOutput output = event.getGenerator().getPackOutput();
        ExistingFileHelper existingFiles = event.getExistingFileHelper();
        CompletableFuture<HolderLookup.Provider> lookup = event.getLookupProvider();
        List<BlockDefinition> blocks = namespaces.stream().flatMap(data -> data.blocks().stream()).toList();
        List<ItemDefinition> items = namespaces.stream().flatMap(data -> data.items().stream()).toList();

        for (NamespaceData namespace : namespaces) {
            event.getGenerator().addProvider(
                event.includeClient(),
                new Phase3BlockStates(output, namespace.modId(), existingFiles, namespace.blocks())
            );
            event.getGenerator().addProvider(
                event.includeClient(),
                new Phase3ItemModels(output, namespace.modId(), existingFiles, namespace.items())
            );
            // Both current callers also install Phase4, which includes these prior language entries.
            // One writer per path prevents a partial Phase3 file winning the async datagen race.
        }

        event.getGenerator().addProvider(
            event.includeServer(),
            new LootTableProvider(
                output,
                Set.of(),
                List.of(new LootTableProvider.SubProviderEntry(
                    () -> new Phase3BlockLoot(blocks),
                    LootContextParamSets.BLOCK
                ))
            )
        );
        event.getGenerator().addProvider(
            event.includeServer(),
            new Phase3Recipes(output, nineGridRecipes, smeltingRecipes)
        );
        Phase3BlockTags blockTags = new Phase3BlockTags(
            output,
            lookup,
            providerModId,
            existingFiles,
            blocks
        );
        // Phase4's aggregate tag providers include these blocks/items and are the sole writers.
    }

    public record NamespaceData(
        String modId,
        List<BlockDefinition> blocks,
        List<ItemDefinition> items,
        Map<String, String> englishExtra,
        Map<String, String> traditionalChineseExtra
    ) {
    }

    public record BlockDefinition(
        RegistryObject<Block> block,
        ResourceLocation texture,
        String englishName,
        String traditionalChineseName,
        Tool tool,
        Tier tier,
        List<TagKey<Block>> forgeBlockTags,
        List<TagKey<Item>> forgeItemTags,
        Supplier<? extends ItemLike> drop
    ) {
        public static BlockDefinition selfDropping(
            RegistryObject<Block> block,
            ResourceLocation texture,
            String englishName,
            String traditionalChineseName,
            Tool tool,
            Tier tier,
            List<TagKey<Block>> forgeBlockTags,
            List<TagKey<Item>> forgeItemTags
        ) {
            return new BlockDefinition(
                block,
                texture,
                englishName,
                traditionalChineseName,
                tool,
                tier,
                forgeBlockTags,
                forgeItemTags,
                block
            );
        }
    }

    public record ItemDefinition(
        RegistryObject<Item> item,
        ResourceLocation texture,
        String englishName,
        String traditionalChineseName,
        List<TagKey<Item>> forgeTags
    ) {
    }

    public record NineGridRecipe(
        ResourceLocation id,
        Supplier<? extends ItemLike> input,
        Supplier<? extends ItemLike> output
    ) {
    }

    public record SmeltingRecipe(
        ResourceLocation id,
        Supplier<? extends ItemLike> input,
        Supplier<? extends ItemLike> output,
        float experience,
        int cookingTime
    ) {
    }

    public enum Tool {
        NONE,
        PICKAXE,
        SHOVEL,
        AXE
    }

    public enum Tier {
        NONE,
        STONE,
        IRON,
        DIAMOND
    }

    private static final class Phase3BlockStates extends BlockStateProvider {
        private final List<BlockDefinition> blocks;

        private Phase3BlockStates(
            PackOutput output,
            String modId,
            ExistingFileHelper existingFiles,
            List<BlockDefinition> blocks
        ) {
            super(output, modId, existingFiles);
            this.blocks = blocks;
        }

        @Override
        protected void registerStatesAndModels() {
            for (BlockDefinition definition : blocks) {
                Block block = definition.block().get();
                if (definition.texture() == null) continue; // Hand-written multi-face models live in main resources.
                String path = ForgeRegistries.BLOCKS.getKey(block).getPath();
                ModelFile model = models().cubeAll(path, definition.texture());
                simpleBlockWithItem(block, model);
            }
        }
    }

    private static final class Phase3ItemModels extends ItemModelProvider {
        private final List<ItemDefinition> items;

        private Phase3ItemModels(
            PackOutput output,
            String modId,
            ExistingFileHelper existingFiles,
            List<ItemDefinition> items
        ) {
            super(output, modId, existingFiles);
            this.items = items;
        }

        @Override
        protected void registerModels() {
            for (ItemDefinition definition : items) {
                String path = ForgeRegistries.ITEMS.getKey(definition.item().get()).getPath();
                singleTexture(
                    path,
                    ResourceLocation.fromNamespaceAndPath("minecraft", "item/generated"),
                    "layer0",
                    definition.texture()
                );
            }
        }
    }

    private static final class Phase3Language extends LanguageProvider {
        private final NamespaceData namespace;
        private final String locale;
        private final boolean english;

        private Phase3Language(PackOutput output, NamespaceData namespace, String locale, boolean english) {
            super(output, namespace.modId(), locale);
            this.namespace = namespace;
            this.locale = locale;
            this.english = english;
        }

        @Override
        public String getName() {
            return "Languages: " + namespace.modId() + " " + locale;
        }

        @Override
        protected void addTranslations() {
            for (BlockDefinition definition : namespace.blocks()) {
                add(
                    definition.block().get(),
                    english ? definition.englishName() : definition.traditionalChineseName()
                );
            }
            for (ItemDefinition definition : namespace.items()) {
                add(
                    definition.item().get(),
                    english ? definition.englishName() : definition.traditionalChineseName()
                );
            }
            (english ? namespace.englishExtra() : namespace.traditionalChineseExtra()).forEach(this::add);
        }
    }

    private static final class Phase3BlockLoot extends BlockLootSubProvider {
        private final List<BlockDefinition> blocks;

        private Phase3BlockLoot(List<BlockDefinition> blocks) {
            super(Set.of(), FeatureFlags.REGISTRY.allFlags());
            this.blocks = blocks;
        }

        @Override
        protected void generate() {
            for (BlockDefinition definition : blocks) {
                Block block = definition.block().get();
                ItemLike drop = definition.drop().get();
                if (drop == block) {
                    dropSelf(block);
                } else {
                    add(block, createOreDrop(block, drop.asItem()));
                }
            }
        }

        @Override
        protected Iterable<Block> getKnownBlocks() {
            return blocks.stream().map(definition -> definition.block().get()).toList();
        }
    }

    private static final class Phase3Recipes extends RecipeProvider {
        private final List<NineGridRecipe> nineGridRecipes;
        private final List<SmeltingRecipe> smeltingRecipes;

        private Phase3Recipes(
            PackOutput output,
            List<NineGridRecipe> nineGridRecipes,
            List<SmeltingRecipe> smeltingRecipes
        ) {
            super(output);
            this.nineGridRecipes = nineGridRecipes;
            this.smeltingRecipes = smeltingRecipes;
        }

        @Override
        protected void buildRecipes(Consumer<FinishedRecipe> consumer) {
            for (NineGridRecipe recipe : nineGridRecipes) {
                ItemLike input = recipe.input().get();
                ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, recipe.output().get())
                    .pattern("###")
                    .pattern("###")
                    .pattern("###")
                    .define('#', input)
                    .unlockedBy("has_input", has(input))
                    .save(consumer, recipe.id());
            }
            for (SmeltingRecipe recipe : smeltingRecipes) {
                ItemLike input = recipe.input().get();
                SimpleCookingRecipeBuilder.smelting(
                        Ingredient.of(input),
                        RecipeCategory.MISC,
                        recipe.output().get(),
                        recipe.experience(),
                        recipe.cookingTime()
                    )
                    .unlockedBy("has_input", has(input))
                    .save(consumer, recipe.id());
            }
        }
    }

    private static final class Phase3BlockTags extends BlockTagsProvider {
        private final List<BlockDefinition> blocks;

        private Phase3BlockTags(
            PackOutput output,
            CompletableFuture<HolderLookup.Provider> lookup,
            String modId,
            ExistingFileHelper existingFiles,
            List<BlockDefinition> blocks
        ) {
            super(output, lookup, modId, existingFiles);
            this.blocks = blocks;
        }

        @Override
        protected void addTags(HolderLookup.Provider provider) {
            for (BlockDefinition definition : blocks) {
                Block block = definition.block().get();
                if (definition.tool() == Tool.PICKAXE) {
                    tag(BlockTags.MINEABLE_WITH_PICKAXE).add(block);
                } else if (definition.tool() == Tool.SHOVEL) {
                    tag(BlockTags.MINEABLE_WITH_SHOVEL).add(block);
                } else if (definition.tool() == Tool.AXE) {
                    tag(BlockTags.MINEABLE_WITH_AXE).add(block);
                }
                if (definition.tier() == Tier.STONE) {
                    tag(BlockTags.NEEDS_STONE_TOOL).add(block);
                } else if (definition.tier() == Tier.IRON) {
                    tag(BlockTags.NEEDS_IRON_TOOL).add(block);
                } else if (definition.tier() == Tier.DIAMOND) {
                    tag(BlockTags.NEEDS_DIAMOND_TOOL).add(block);
                }
                definition.forgeBlockTags().forEach(tag -> tag(tag).add(block));
            }
        }
    }

    private static final class Phase3ItemTags extends ItemTagsProvider {
        private final List<BlockDefinition> blocks;
        private final List<ItemDefinition> items;

        private Phase3ItemTags(
            PackOutput output,
            CompletableFuture<HolderLookup.Provider> lookup,
            CompletableFuture<net.minecraft.data.tags.TagsProvider.TagLookup<Block>> blockTags,
            String modId,
            ExistingFileHelper existingFiles,
            List<BlockDefinition> blocks,
            List<ItemDefinition> items
        ) {
            super(output, lookup, blockTags, modId, existingFiles);
            this.blocks = blocks;
            this.items = items;
        }

        @Override
        protected void addTags(HolderLookup.Provider provider) {
            for (BlockDefinition definition : blocks) {
                definition.forgeItemTags().forEach(tag -> tag(tag).add(definition.block().get().asItem()));
            }
            for (ItemDefinition definition : items) {
                definition.forgeTags().forEach(tag -> tag(tag).add(definition.item().get()));
            }
        }
    }
}
