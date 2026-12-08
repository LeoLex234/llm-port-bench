原始行號 | 原始內容
 182 |    @Override
 183 |    public EnumFacing byIndex() {
 184 |       IBlockState state = this.field_145850_b.func_180495_p(this.func_174877_v());
 185 |       return state.func_177230_c() instanceof BlockCargoLoader ? (EnumFacing)state.func_177229_b(BlockCargoLoader.FACING) : EnumFacing.NORTH;
 186 |    }
 187 | 
 188 |    @Override
 189 |    public EnumFacing getElectricInputDirection() {
 190 |       return this.byIndex().func_176746_e();
 191 |    }
 192 | 
 193 |    @Deprecated
 194 |    @ForRemoval(deadline = "4.1.0")
 195 |    @ReplaceWith("byIndex()")
 196 |    @Override
 197 |    public EnumFacing getFront() {
 198 |       return this.byIndex();
 199 |    }
 200 | }
