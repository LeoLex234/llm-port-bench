原始行號 | 原始內容
  46 |    public Vector3 getSkyColor() {
  47 |       return new Vector3(0.0, 0.0, 0.0);
  48 |    }
  49 | 
  50 |    @Override
  51 |    public boolean hasSunset() {
  52 |       return false;
  53 |    }
  54 | 
  55 |    @Override
  56 |    public long getDayLength() {
  57 |       return 0L;
  58 |    }
  59 | 
  60 |    public boolean isDaytime() {
  61 |       return true;
  62 |    }
  63 | 
  64 |    @Override
  65 |    public Class<? extends IChunkGenerator> getChunkProviderClass() {
  66 |       return ChunkProviderAsteroids.class;
  67 |    }
  68 | 
  69 |    @Override
  70 |    public float func_76563_a(long par1, float par3) {
  71 |       return 0.25F;
  72 |    }
  73 | 
  74 |    @SideOnly(Side.CLIENT)
  75 |    public float getStarBrightness(float par1) {
  76 |       return 1.0F;
  77 |    }
  78 | 
  79 |    public double getHorizon() {
  80 |       return 44.0;
  81 |    }
  82 | 
  83 |    public int func_76557_i() {
  84 |       return 96;
  85 |    }
  86 | 
  87 |    public boolean func_76566_a(int var1, int var2) {
  88 |       return true;
  89 |    }
  90 | 
  91 |    @Override
  92 |    public boolean func_76567_e() {
  93 |       if (EventHandlerGC.bedActivated) {
  94 |          EventHandlerGC.bedActivated = false;
