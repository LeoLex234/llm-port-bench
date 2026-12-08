原始行號 | 原始內容
 136 |    @Override
 137 |    public EnumFacing byIndex() {
 138 |       IBlockState state = this.field_145850_b.func_180495_p(this.func_174877_v());
 139 |       return state.func_177230_c() instanceof BlockOxygenCollector ? (EnumFacing)state.func_177229_b(BlockOxygenCollector.FACING) : EnumFacing.NORTH;
 140 |    }
 141 | 
 142 |    @Override
 143 |    public EnumFacing getElectricInputDirection() {
 144 |       return this.byIndex().func_176746_e();
 145 |    }
 146 | 
 147 |    @Override
 148 |    public ItemStack getBatteryInSlot() {
 149 |       return this.func_70301_a(0);
 150 |    }
 151 | 
 152 |    @Override
 153 |    public boolean shouldPullOxygen() {
 154 |       return false;
 155 |    }
 156 | 
 157 |    @Override
 158 |    public boolean shouldUseOxygen() {
 159 |       return false;
 160 |    }
 161 | 
 162 |    @Override
 163 |    public EnumSet<EnumFacing> getOxygenInputDirections() {
 164 |       return EnumSet.noneOf(EnumFacing.class);
 165 |    }
 166 | 
 167 |    @Override
 168 |    public EnumSet<EnumFacing> getOxygenOutputDirections() {
 169 |       return EnumSet.of(this.getElectricInputDirection().func_176734_d());
 170 |    }
 171 | 
 172 |    @Override
 173 |    public int getOxygenProvide(EnumFacing direction) {
 174 |       return this.getOxygenOutputDirections().contains(direction) ? Math.min(500, this.getOxygenStored()) : 0;
 175 |    }
 176 | 
 177 |    @Deprecated
 178 |    @ForRemoval(deadline = "4.1.0")
 179 |    @ReplaceWith("byIndex()")
 180 |    @Override
 181 |    public EnumFacing getFront() {
 182 |       return this.byIndex();
 183 |    }
 184 | }
