原始行號 | 原始內容
  42 |       return this.shouldDisablePrecipitation();
  43 |    }
  44 | 
  45 |    public abstract boolean hasSunset();
  46 | 
  47 |    public abstract long getDayLength();
  48 | 
  49 |    public abstract Class<? extends IChunkGenerator> getChunkProviderClass();
  50 | 
  51 |    public Class<? extends BiomeProvider> getBiomeProviderClass() {
  52 |       return null;
  53 |    }
  54 | 
  55 |    public void setDimension(int var1) {
  56 |       super.setDimension(var1);
  57 |    }
  58 | 
  59 |    public void updateWeather() {
  60 |       if (!this.field_76579_a.field_72995_K) {
  61 |          long newTime = this.field_76579_a.func_72912_H().func_76073_f();
  62 |          if (this.preTickTime == Long.MIN_VALUE) {
  63 |             int savedTick = 0;
  64 | 
  65 |             try {
  66 |                tickCounter.setAccessible(true);
  67 |                savedTick = tickCounter.getInt(this.field_76579_a.field_72982_D);
 158 |    public boolean canBlockFreeze(BlockPos pos, boolean byWater) {
 159 |       return super.canBlockFreeze(pos, byWater);
 160 |    }
 161 | 
 162 |    public boolean canDoLightning(Chunk chunk) {
 163 |       return !this.shouldDisablePrecipitation();
 164 |    }
 165 | 
 166 |    public boolean canDoRainSnowIce(Chunk chunk) {
 167 |       return !this.shouldDisablePrecipitation();
 168 |    }
 169 | 
 170 |    @Override
 171 |    public float getSolarSize() {
 172 |       return 1.0F / this.getCelestialBody().getRelativeDistanceFromCenter().unScaledDistance;
 173 |    }
 174 | 
 175 |    public float[] func_76560_a(float var1, float var2) {
 176 |       return this.hasSunset() ? super.func_76560_a(var1, var2) : null;
 177 |    }
 178 | 
 179 |    public float func_76563_a(long par1, float par3) {
 180 |       par1 = this.getWorldTime();
 181 |       int j = (int)(par1 % this.getDayLength());
 182 |       float f1 = (j + par3) / (float)this.getDayLength() - 0.25F;
 183 |       if (f1 < 0.0F) {
 184 |          f1++;
 185 |       }
 186 | 
 187 |       if (f1 > 1.0F) {
 188 |          f1--;
 189 |       }
 190 | 
 191 |       float f2 = f1;
 192 |       f1 = 0.5F - MathHelper.func_76134_b(f1 * (float) Math.PI) / 2.0F;
 193 |       return f2 + (f1 - f2) / 3.0F;
 194 |    }
 195 | 
 196 |    @SideOnly(Side.CLIENT)
 197 |    public Vec3d func_76562_b(float var1, float var2) {
 198 |       Vector3 fogColor = this.getFogColor();
 199 |       return new Vec3d(fogColor.floatX(), fogColor.floatY(), fogColor.floatZ());
 200 |    }
 201 | 
 202 |    public Vec3d getSkyColor(Entity cameraEntity, float partialTicks) {
 203 |       Vector3 skyColor = this.getSkyColor();
 204 |       return new Vec3d(skyColor.floatX(), skyColor.floatY(), skyColor.floatZ());
 205 |    }
 206 | 
 207 |    public boolean func_76561_g() {
 208 |       return true;
 209 |    }
 210 | 
