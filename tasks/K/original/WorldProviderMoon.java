原始行號 | 原始內容
  34 |    @Override
  35 |    public Vector3 getSkyColor() {
  36 |       return new Vector3(0.0, 0.0, 0.0);
  37 |    }
  38 | 
  39 |    @Override
  40 |    public boolean hasSunset() {
  41 |       return false;
  42 |    }
  43 | 
  44 |    @Override
  45 |    public long getDayLength() {
  46 |       return 192000L;
  47 |    }
  48 | 
  49 |    @Override
  50 |    public Class<? extends IChunkGenerator> getChunkProviderClass() {
  51 |       return ChunkProviderMoon.class;
  52 |    }
  53 | 
  54 |    @SideOnly(Side.CLIENT)
  55 |    public float getStarBrightness(float par1) {
  56 |       float var2 = this.field_76579_a.func_72826_c(par1);
  57 |       float var3 = 1.0F - (MathHelper.func_76134_b(var2 * (float) (Math.PI * 2)) * 2.0F + 0.25F);
  58 |       if (var3 < 0.0F) {
  59 |          var3 = 0.0F;
  60 |       }
  61 | 
  62 |       if (var3 > 1.0F) {
  63 |          var3 = 1.0F;
  64 |       }
  65 | 
  66 |       return var3 * var3 * 0.5F + 0.3F;
  67 |    }
  68 | 
  69 |    @Override
  70 |    public boolean func_76561_g() {
