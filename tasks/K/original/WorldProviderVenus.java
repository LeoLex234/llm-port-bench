原始行號 | 原始內容
  66 |       float dayColG = 0.8117647F;
  67 |       float dayColB = 0.31764707F;
  68 |       float nightColR = 0.4627451F;
  69 |       float nightColG = 0.34901962F;
  70 |       float nightColB = 0.08235294F;
  71 |       return new Vector3(dayColR * day + nightColR * night, dayColG * day + nightColG * night, dayColB * day + nightColB * night);
  72 |    }
  73 | 
  74 |    @Override
  75 |    public boolean hasSunset() {
  76 |       return false;
  77 |    }
  78 | 
  79 |    @Override
  80 |    public long getDayLength() {
  81 |       return 720000L;
  82 |    }
  83 | 
  84 |    @Override
  85 |    public Class<? extends IChunkGenerator> getChunkProviderClass() {
  86 |       return ChunkProviderVenus.class;
  87 |    }
  88 | 
  89 |    @Override
  90 |    public Class<? extends BiomeProvider> getBiomeProviderClass() {
  91 |       BiomeAdaptive.setBodyMultiBiome(VenusModule.planetVenus);
  92 |       return BiomeProviderVenus.class;
  93 |    }
  94 | 
  95 |    @SideOnly(Side.CLIENT)
  96 |    public float getStarBrightness(float par1) {
  97 |       float f1 = this.field_76579_a.func_72826_c(par1);
  98 |       float f2 = 1.0F - (MathHelper.func_76134_b(f1 * (float) (Math.PI * 2)) * 2.0F + 0.25F);
  99 |       if (f2 < 0.0F) {
 100 |          f2 = 0.0F;
 101 |       }
 102 | 
 103 |       if (f2 > 1.0F) {
 104 |          f2 = 1.0F;
 105 |       }
 106 | 
 107 |       return f2 * f2 * 0.75F;
 108 |    }
