原始行號 | 原始內容
 242 |    public EnumFacing byIndex() {
 243 |       IBlockState state = this.field_145850_b.func_180495_p(this.func_174877_v());
 244 |       return state.func_177230_c() instanceof BlockOxygenSealer ? (EnumFacing)state.func_177229_b(BlockOxygenSealer.FACING) : EnumFacing.NORTH;
 245 |    }
 246 | 
 247 |    @Override
 248 |    public EnumFacing getElectricInputDirection() {
 249 |       return this.byIndex().func_176746_e();
 250 |    }
 251 | 
 252 |    @Override
 253 |    public ItemStack getBatteryInSlot() {
 254 |       return this.func_70301_a(0);
 255 |    }
 256 | 
 257 |    @Override
 258 |    public boolean shouldUseOxygen() {
 259 |       return this.hasEnoughEnergyToRun && this.active;
 260 |    }
 261 | 
 262 |    @Override
 263 |    public EnumSet<EnumFacing> getOxygenInputDirections() {
 264 |       return EnumSet.of(this.getElectricInputDirection().func_176734_d());
 265 |    }
 266 | 
 267 |    @Override
 268 |    public EnumSet<EnumFacing> getOxygenOutputDirections() {
 269 |       return EnumSet.noneOf(EnumFacing.class);
 270 |    }
 271 | 
 272 |    public static HashMap<BlockVec3, TileEntityOxygenSealer> getSealersAround(World world, BlockPos pos, int rSquared) {
 273 |       HashMap<BlockVec3, TileEntityOxygenSealer> ret = new HashMap<>();
 274 | 
 275 |       for (TileEntityOxygenSealer tile : new ArrayList<>(loadedTiles)) {
 276 |          if (tile != null && tile.func_145831_w() == world && tile.func_145835_a(pos.func_177958_n(), pos.func_177956_o(), pos.func_177952_p()) < rSquared) {
 277 |             ret.put(new BlockVec3(tile.func_174877_v()), tile);
 278 |          }
 279 |       }
 280 | 
