原始行號 | 原始內容
  36 |       float f = 1.0F - this.getStarBrightness(1.0F);
  37 |       return new Vector3(0.6039216F * f, 0.44705883F * f, 0.25882354F * f);
  38 |    }
  39 | 
  40 |    @Override
  41 |    public boolean hasSunset() {
  42 |       return false;
  43 |    }
  44 | 
  45 |    @Override
  46 |    public long getDayLength() {
  47 |       return 24660L;
  48 |    }
  49 | 
  50 |    @Override
  51 |    public Class<? extends IChunkGenerator> getChunkProviderClass() {
  52 |       return ChunkProviderMars.class;
  53 |    }
  54 | 
  55 |    @SideOnly(Side.CLIENT)
  56 |    public float getStarBrightness(float par1) {
  57 |       float f1 = this.field_76579_a.func_72826_c(par1);
  58 |       float f2 = 1.0F - (MathHelper.func_76134_b(f1 * (float) (Math.PI * 2)) * 2.0F + 0.25F);
  59 |       if (f2 < 0.0F) {
  60 |          f2 = 0.0F;
  61 |       }
  62 | 
  63 |       if (f2 > 1.0F) {
  64 |          f2 = 1.0F;
  65 |       }
  66 | 
  67 |       return f2 * f2 * 0.75F;
  68 |    }
  69 | 
  70 |    public double getHorizon() {
  71 |       return 44.0;
  72 |    }
  73 | 
  74 |    public int func_76557_i() {
  75 |       return 76;
  76 |    }
  77 | 
  78 |    public boolean func_76566_a(int var1, int var2) {
  79 |       return true;
  80 |    }
  81 | 
  82 |    @Override
