原始行號 | 原始內容
 160 |    public int getDistanceFromServer(int par1, int par3, int par5) {
 161 |       int d3 = this.func_174877_v().func_177958_n() - par1;
 162 |       int d4 = this.func_174877_v().func_177956_o() - par3;
 163 |       int d5 = this.func_174877_v().func_177952_p() - par5;
 164 |       return d3 * d3 + d4 * d4 + d5 * d5;
 165 |    }
 166 | 
 167 |    @Override
 168 |    public void func_73660_a() {
 169 |       if (!this.field_145850_b.field_72995_K) {
 170 |          ItemStack oxygenItemStack = this.func_70301_a(1);
 171 |          if (oxygenItemStack != null && oxygenItemStack.func_77973_b() instanceof IItemOxygenSupply) {
 172 |             IItemOxygenSupply oxygenItem = (IItemOxygenSupply)oxygenItemStack.func_77973_b();
 173 |             int oxygenDraw = (int)Math.floor(Math.min(this.oxygenPerTick * 2.5F, this.getMaxOxygenStored() - this.getOxygenStored()));
 174 |             this.setOxygenStored(this.getOxygenStored() + oxygenItem.discharge(oxygenItemStack, oxygenDraw));
 175 |             if (this.getOxygenStored() > this.getMaxOxygenStored()) {
 176 |                this.setOxygenStored(this.getOxygenStored());
 177 |             }
 178 |          }
 179 |       }
 180 | 
 181 |       super.func_73660_a();
 182 |       if (!this.field_145850_b.field_72995_K) {
 183 |          if (this.getEnergyStoredGC() > 0.0F && this.hasEnoughEnergyToRun && this.getOxygenStored() > this.oxygenPerTick) {
 184 |             this.bubbleSize += 0.01F;
 185 |          } else {
 186 |             this.bubbleSize -= 0.1F;
 187 |          }
 188 | 
 189 |          this.bubbleSize = Math.min(Math.max(this.bubbleSize, 0.0F), 10.0F);
 190 |       }
 191 | 
 192 |       if (!this.field_145850_b.field_72995_K) {
 193 |          this.active = this.bubbleSize >= 1.0F && this.hasEnoughEnergyToRun && this.getOxygenStored() > this.oxygenPerTick;
 194 |          if (this.ticks % (this.active ? 20 : 4) == 0) {
 195 |             double size = this.bubbleSize;
 196 |             int bubbleR = MathHelper.func_76128_c(size) + 4;
 197 |             int bubbleR2 = (int)(size * size);
 198 | 
 199 |             for (int x = this.func_174877_v().func_177958_n() - bubbleR; x <= this.func_174877_v().func_177958_n() + bubbleR; x++) {
 200 |                for (int y = this.func_174877_v().func_177956_o() - bubbleR; y <= this.func_174877_v().func_177956_o() + bubbleR; y++) {
 201 |                   for (int z = this.func_174877_v().func_177952_p() - bubbleR; z <= this.func_174877_v().func_177952_p() + bubbleR; z++) {
 202 |                      BlockPos pos = new BlockPos(x, y, z);
 203 |                      IBlockState state = this.field_145850_b.func_180495_p(pos);
 204 |                      Block block = state.func_177230_c();
 205 |                      if (block instanceof IOxygenReliantBlock) {
