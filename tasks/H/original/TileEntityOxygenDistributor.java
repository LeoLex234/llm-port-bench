原始行號 | 原始內容
 295 |    public EnumFacing byIndex() {
 296 |       IBlockState state = this.field_145850_b.func_180495_p(this.func_174877_v());
 297 |       return state.func_177230_c() instanceof BlockOxygenDistributor ? (EnumFacing)state.func_177229_b(BlockOxygenDistributor.FACING) : EnumFacing.NORTH;
 298 |    }
 299 | 
 300 |    @Override
 301 |    public EnumFacing getElectricInputDirection() {
 302 |       return this.byIndex().func_176746_e();
 303 |    }
 304 | 
 305 |    @Override
 306 |    public ItemStack getBatteryInSlot() {
 307 |       return this.func_70301_a(0);
 308 |    }
 309 | 
 310 |    @Override
 311 |    public boolean shouldUseOxygen() {
 312 |       return this.hasEnoughEnergyToRun;
 313 |    }
 314 | 
 315 |    @Override
 316 |    public EnumSet<EnumFacing> getOxygenInputDirections() {
 317 |       return EnumSet.of(this.getElectricInputDirection().func_176734_d());
 318 |    }
 319 | 
 320 |    @Override
 321 |    public EnumSet<EnumFacing> getOxygenOutputDirections() {
 322 |       return EnumSet.noneOf(EnumFacing.class);
 323 |    }
 324 | 
 325 |    public boolean inBubble(double pX, double pY, double pZ) {
 326 |       double r = this.bubbleSize;
 327 |       r *= r;
 328 |       double d3 = this.func_174877_v().func_177958_n() + 0.5 - pX;
 329 |       d3 *= d3;
 330 |       if (d3 > r) {
 331 |          return false;
 332 |       }
