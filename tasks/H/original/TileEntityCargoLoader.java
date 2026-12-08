原始行號 | 原始內容
 225 |    @Override
 226 |    public EnumFacing byIndex() {
 227 |       IBlockState state = this.field_145850_b.func_180495_p(this.func_174877_v());
 228 |       return state.func_177230_c() instanceof BlockCargoLoader ? (EnumFacing)state.func_177229_b(BlockCargoLoader.FACING) : EnumFacing.NORTH;
 229 |    }
 230 | 
 231 |    @Override
 232 |    public EnumFacing getElectricInputDirection() {
 233 |       return this.byIndex().func_176746_e();
 234 |    }
 235 | 
 236 |    @Override
 237 |    public void clearLockedInventory() {
 238 |       for (int i = 1; i < 15; i++) {
 239 |          this.getInventory().set(i, ItemStack.field_190927_a);
 240 |       }
 241 |    }
 242 | 
 243 |    @Override
 244 |    public boolean getLocked() {
 245 |       return this.locked;
 246 |    }
 247 | 
 248 |    @Deprecated
 249 |    @ForRemoval(deadline = "4.1.0")
 250 |    @ReplaceWith("byIndex()")
 251 |    @Override
 252 |    public EnumFacing getFront() {
 253 |       return this.byIndex();
 254 |    }
 255 | }
