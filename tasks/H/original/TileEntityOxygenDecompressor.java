原始行號 | 原始內容
 109 |       return state.func_177230_c() instanceof BlockOxygenCompressor
 110 |          ? ((EnumFacing)state.func_177229_b(BlockOxygenCompressor.FACING)).func_176746_e()
 111 |          : EnumFacing.NORTH;
 112 |    }
 113 | 
 114 |    @Override
 115 |    public EnumFacing getElectricInputDirection() {
 116 |       return this.byIndex();
 117 |    }
 118 | 
 119 |    @Override
 120 |    public ItemStack getBatteryInSlot() {
 121 |       return this.func_70301_a(1);
 122 |    }
 123 | 
 124 |    public EnumFacing getOxygenOutputDirection() {
 125 |       return this.getElectricInputDirection().func_176734_d();
 126 |    }
 127 | 
 128 |    @Override
 129 |    public EnumSet<EnumFacing> getOxygenInputDirections() {
 130 |       return EnumSet.noneOf(EnumFacing.class);
 131 |    }
 132 | 
 133 |    @Override
 134 |    public EnumSet<EnumFacing> getOxygenOutputDirections() {
 135 |       return EnumSet.of(this.getElectricInputDirection().func_176734_d());
 136 |    }
 137 | 
 138 |    @Override
 139 |    public boolean shouldPullOxygen() {
 140 |       return false;
 141 |    }
 142 | 
 143 |    @Override
 144 |    public boolean shouldUseOxygen() {
 145 |       return false;
 146 |    }
 147 | 
 148 |    @Override
 149 |    public int getOxygenProvide(EnumFacing direction) {
 150 |       return this.getOxygenOutputDirections().contains(direction) ? Math.min(100, this.getOxygenStored()) : 0;
 151 |    }
 152 | 
 153 |    @Deprecated
 154 |    @ForRemoval(deadline = "4.1.0")
 155 |    @ReplaceWith("byIndex()")
 156 |    @Override
 157 |    public EnumFacing getFront() {
 158 |       return this.byIndex();
 159 |    }
 160 | }
