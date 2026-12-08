原始行號 | 原始內容
 118 |       return state.func_177230_c() instanceof BlockOxygenCompressor
 119 |          ? ((EnumFacing)state.func_177229_b(BlockOxygenCompressor.FACING)).func_176746_e()
 120 |          : EnumFacing.NORTH;
 121 |    }
 122 | 
 123 |    @Override
 124 |    public EnumFacing getElectricInputDirection() {
 125 |       return this.byIndex();
 126 |    }
 127 | 
 128 |    @Override
 129 |    public ItemStack getBatteryInSlot() {
 130 |       return this.func_70301_a(1);
 131 |    }
 132 | 
 133 |    @Override
 134 |    public boolean shouldUseOxygen() {
 135 |       return false;
 136 |    }
 137 | 
 138 |    @Override
 139 |    public EnumSet<EnumFacing> getOxygenInputDirections() {
 140 |       return EnumSet.of(this.getElectricInputDirection().func_176734_d());
 141 |    }
 142 | 
 143 |    @Override
 144 |    public EnumSet<EnumFacing> getOxygenOutputDirections() {
 145 |       return EnumSet.noneOf(EnumFacing.class);
 146 |    }
 147 | 
 148 |    @Deprecated
 149 |    @ForRemoval(deadline = "4.1.0")
 150 |    @ReplaceWith("byIndex()")
 151 |    @Override
 152 |    public EnumFacing getFront() {
 153 |       return this.byIndex();
 154 |    }
 155 | }
