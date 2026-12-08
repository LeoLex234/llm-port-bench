原始行號 | 原始內容
  88 |                   networkedList.add(-1);
  89 |                   networkedList.add(-1);
  90 |                   networkedList.add(-1);
  91 |                   networkedList.add(-1);
  92 |                } else {
  93 |                   networkedList.add(distributor.x);
  94 |                   networkedList.add(distributor.y);
  95 |                   networkedList.add(distributor.z);
  96 |                   networkedList.add(distributor.dim);
  97 |                }
  98 |             }
  99 |          } else {
 100 |             networkedList.add(-1);
 101 |          }
 102 | 
 103 |          networkedList.add(this.bubbleSize);
 104 |       }
 105 |    }
 106 | 
 107 |    @SideOnly(Side.CLIENT)
 108 |    public AxisAlignedBB getRenderBoundingBox() {
 109 |       return new AxisAlignedBB(
 110 |          this.func_174877_v().func_177958_n() - this.bubbleSize,
 111 |          this.func_174877_v().func_177956_o() - this.bubbleSize,
 112 |          this.func_174877_v().func_177952_p() - this.bubbleSize,
 113 |          this.func_174877_v().func_177958_n() + this.bubbleSize,
 114 |          this.func_174877_v().func_177956_o() + this.bubbleSize,
 115 |          this.func_174877_v().func_177952_p() + this.bubbleSize
 116 |       );
 117 |    }
 118 | 
 119 |    @SideOnly(Side.CLIENT)
 120 |    public double func_145833_n() {
 121 |       return 262144.0;
 122 |    }
 123 | 
 124 |    @Override
 125 |    public void readExtraNetworkedData(ByteBuf dataStream) {
 126 |       if (this.field_145850_b.field_72995_K) {
 127 |          int size = dataStream.readInt();
 128 |          if (size >= 0) {
 129 |             loadedTiles.clear();
 130 | 
 131 |             for (int i = 0; i < size; i++) {
 132 |                int i1 = dataStream.readInt();
 133 |                int i2 = dataStream.readInt();
 134 |                int i3 = dataStream.readInt();
 135 |                int i4 = dataStream.readInt();
 136 |                if (i1 != -1 || i2 != -1 || i3 != -1 || i4 != -1) {
 137 |                   loadedTiles.add(new BlockVec3Dim(i1, i2, i3, i4));
 138 |                }
 139 |             }
 140 |          }
 141 | 
 142 |          this.bubbleSize = dataStream.readFloat();
 143 |       }
 144 |    }
 145 | 
 146 |    public int getDistanceFromServer(int par1, int par3, int par5) {
 147 |       int d3 = this.func_174877_v().func_177958_n() - par1;
 148 |       int d4 = this.func_174877_v().func_177956_o() - par3;
 149 |       int d5 = this.func_174877_v().func_177952_p() - par5;
 150 |       return d3 * d3 + d4 * d4 + d5 * d5;
 151 |    }
 152 | 
 153 |    @Override
 154 |    public void func_73660_a() {
 155 |       super.func_73660_a();
 156 |       if (!this.field_145850_b.field_72995_K) {
 157 |          this.range_boost = 0;
 158 |          this.energy_boost = 0;
 159 |          this.stability = false;
 160 | 
 161 |          for (int i = 0; i <= 3; i++) {
 162 |             if (((ItemStack)this.getInventory().get(1 + i)).func_77969_a(new ItemStack(GSItems.UPGRADES, 1, 0))) {
 163 |                this.range_boost++;
 164 |             }
 165 | 
 166 |             if (((ItemStack)this.getInventory().get(1 + i)).func_77969_a(new ItemStack(GSItems.UPGRADES, 1, 3))) {
 167 |                this.energy_boost++;
 168 |             }
 169 | 
 170 |             if (((ItemStack)this.getInventory().get(1 + i)).func_77969_a(new ItemStack(GSItems.UPGRADES, 1, 1))) {
 171 |                this.stability = true;
 172 |             }
 173 |          }
 174 | 
 175 |          if (this.getEnergyStoredGC() > 0.0F && this.hasEnoughEnergyToRun && !this.disabled) {
 176 |             this.bubbleSize += 0.1F;
 177 |          } else {
 178 |             this.bubbleSize -= 0.5F;
 179 |          }
 180 | 
