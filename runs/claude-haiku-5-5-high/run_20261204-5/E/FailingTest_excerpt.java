        var mergedPipe = craft(h, "galacticraftplanets:walkway_pipe_alt", true, new ItemStack(GCItems.WALKWAY.get()), pipeItem.copy());
        h.assertTrue(mergedWire.is(GCItems.WALKWAY_WIRE.get()) && mergedWire.getCount() == 1
            && mergedPipe.is(GCItems.WALKWAY_PIPE.get()) && mergedPipe.getCount() == 1, "shapeless merges yield one walkway");
        h.succeed();
    }

    // BlockSpaceWart.java:9-13: BlockNetherWart without random ticking, no item, drops nether wart.
    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void spaceWartNeverGrowsAndDropsNetherWart(GameTestHelper h) {
        var level = h.getLevel();
        var pos = h.absolutePos(POS);
        var wart = GCAsteroidBlocks.SPACE_WART.get();
        h.assertTrue(ForgeRegistries.BLOCKS.getValue(id("galacticraftplanets", "spacewart")) == wart && wart instanceof NetherWartBlock,
            "spacewart must be a nether wart block");
        h.assertTrue(ForgeRegistries.ITEMS.getValue(id("galacticraftplanets", "spacewart")) == Items.AIR && wart.asItem() == Items.AIR,
            "spacewart has no item (registerBlock(spaceWart, null))");
        BlockState young = wart.defaultBlockState();
        h.assertTrue(!young.isRandomlyTicking() && Blocks.NETHER_WART.defaultBlockState().isRandomlyTicking(),
            "setTickRandomly(false) must stop growth");
        h.assertTrue(young.getDestroySpeed(level, pos) == 0.0F && young.getCollisionShape(level, pos).isEmpty(),
            "space wart breaks instantly and has no collision");
        h.setBlock(POS.below(), Blocks.SOUL_SAND);
        h.assertTrue(young.canSurvive(level, pos), "soul sand supports the wart");
        h.setBlock(POS.below(), Blocks.STONE);
        h.assertTrue(!young.canSurvive(level, pos), "stone does not support the wart");
        var grown = young.setValue(NetherWartBlock.AGE, 3);
        for (int i = 0; i < 20; i++) {
            var drops = Block.getDrops(grown, level, pos, null);
            h.assertTrue(drops.size() == 1 && drops.get(0).is(Items.NETHER_WART) && drops.get(0).getCount() >= 2 && drops.get(0).getCount() <= 4,
                "a mature wart drops two to four nether wart");
        }
        var drops = Block.getDrops(young, level, pos, null);
        h.assertTrue(drops.size() == 1 && drops.get(0).is(Items.NETHER_WART) && drops.get(0).getCount() == 1, "a young wart drops one");
        h.succeed();
    }
