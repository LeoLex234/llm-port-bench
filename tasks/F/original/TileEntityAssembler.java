原始行號 | 原始內容
  80 |                         this.func_174877_v(),
  81 |                         SoundEvents.field_187689_f,
  82 |                         SoundCategory.BLOCKS,
  83 |                         0.3F,
  84 |                         this.field_145850_b.field_73012_v.nextFloat() * 0.1F + 0.9F
  85 |                      );
  86 |                   this.processTicks = 0;
  87 |                   this.compressIntoSlot(1);
  88 |                   updateInv = true;
  89 |                }
  90 |             }
  91 |          }
  92 | 
  93 |          if (updateInv) {
  94 |             this.func_70296_d();
  95 |          }
  96 |       }
  97 |    }
  98 | 
  99 |    private boolean canCompress() {
 100 |       ItemStack itemstack = this.producingStack;
 101 |       if (itemstack.func_190926_b()) {
 102 |          return false;
 103 |       }
 104 | 
 105 |       if (((ItemStack)this.getInventory().get(1)).func_190926_b()) {
 106 |          return true;
 107 |       }
 108 | 
 109 |       if (!((ItemStack)this.getInventory().get(1)).func_190926_b() && !((ItemStack)this.getInventory().get(1)).func_77969_a(itemstack)) {
 110 |          return false;
 111 |       }
 112 | 
 113 |       int contents1 = ((ItemStack)this.getInventory().get(1)).func_190916_E();
 114 |       int result = itemstack.func_190916_E();
 115 |       result += contents1;
 116 |       return result <= this.func_70297_j_() && result <= itemstack.func_77976_d();
 117 |    }
 118 | 
 119 |    public void updateInput() {
 120 |       this.producingStack = AssemblyRecipes.findMatchingRecipe(this.testCraftMatrix, this.field_145850_b);
 121 |    }
 122 | 
 123 |    private void compressIntoSlot(int slot) {
 124 |       if (this.canCompress()) {
 125 |          ItemStack resultItemStack = this.producingStack;
 126 |          if (((ItemStack)this.getInventory().get(slot)).func_190926_b()) {
 127 |             this.getInventory().set(slot, resultItemStack);
 128 |          } else if (((ItemStack)this.getInventory().get(slot)).func_77969_a(resultItemStack)) {
 129 |             if (((ItemStack)this.getInventory().get(slot)).func_190916_E() + resultItemStack.func_190916_E() > resultItemStack.func_77976_d()) {
 130 |                resultItemStack.func_190917_f(((ItemStack)this.getInventory().get(slot)).func_190916_E() - resultItemStack.func_77976_d());
 131 |                GCCoreUtil.spawnItem(this.field_145850_b, this.func_174877_v(), resultItemStack);
 132 |                ((ItemStack)this.getInventory().get(slot)).func_190920_e(resultItemStack.func_77976_d());
 133 |             } else {
 134 |                ((ItemStack)this.getInventory().get(slot)).func_190917_f(resultItemStack.func_190916_E());
 135 |             }
 136 |          }
 137 | 
 138 |          for (int i = 0; i < this.testCraftMatrix.func_70302_i_(); i++) {
 139 |             if (!this.testCraftMatrix.func_70301_a(i).func_190926_b() && this.testCraftMatrix.func_70301_a(i).func_77973_b() == Items.field_151131_as) {
 140 |                this.testCraftMatrix.setInventorySlotContentsNoUpdate(i, new ItemStack(Items.field_151133_ar));
 141 |             } else {
 142 |                this.testCraftMatrix.func_70298_a(i, 1);
 143 |             }
 144 |          }
 145 | 
 146 |          this.updateInput();
 147 |       }
 148 |    }
 149 | 
 150 |    @Override
 151 |    public void func_145839_a(NBTTagCompound nbt) {
 152 |       super.func_145839_a(nbt);
 153 |       this.processTicks = nbt.func_74762_e("smeltingTicks");
 154 |       this.inventory = NonNullList.func_191197_a(this.func_70302_i_() - this.testCraftMatrix.func_70302_i_(), ItemStack.field_190927_a);
 155 |       NBTTagList nbttaglist = nbt.func_150295_c("Items", 10);
 156 | 
 157 |       for (int i = 0; i < nbttaglist.func_74745_c(); i++) {
 158 |          NBTTagCompound nbttagcompound = nbttaglist.func_150305_b(i);
 159 |          int j = nbttagcompound.func_74771_c("Slot") & 255;
 160 |          if (j >= 0 && j < this.getInventory().size()) {
 161 |             this.getInventory().set(j, new ItemStack(nbttagcompound));
 162 |          } else if (j < this.getInventory().size() + this.testCraftMatrix.func_70302_i_()) {
 163 |             this.testCraftMatrix.func_70299_a(j - this.getInventory().size(), new ItemStack(nbttagcompound));
 164 |          }
 165 |       }
 166 | 
 167 |       this.updateInput();
 168 |    }
 169 | 
 170 |    @Override
 171 |    public NBTTagCompound func_189515_b(NBTTagCompound nbt) {
 172 |       super.func_189515_b(nbt);
 173 |       nbt.func_74768_a("smeltingTicks", this.processTicks);
 174 |       NBTTagList var2 = new NBTTagList();
 175 | 
 176 |       for (int var3 = 0; var3 < this.getInventory().size(); var3++) {
 177 |          if (!((ItemStack)this.getInventory().get(var3)).func_190926_b()) {
 178 |             NBTTagCompound var4 = new NBTTagCompound();
 179 |             var4.func_74774_a("Slot", (byte)var3);
 180 |             ((ItemStack)this.getInventory().get(var3)).func_77955_b(var4);
 181 |             var2.func_74742_a(var4);
 182 |          }
 183 |       }
 184 | 
 185 |       for (int var5 = 0; var5 < this.testCraftMatrix.func_70302_i_(); var5++) {
 186 |          if (this.testCraftMatrix.func_70301_a(var5) != null) {
 187 |             NBTTagCompound var4 = new NBTTagCompound();
 188 |             var4.func_74774_a("Slot", (byte)(var5 + this.getInventory().size()));
 189 |             this.testCraftMatrix.func_70301_a(var5).func_77955_b(var4);
 190 |             var2.func_74742_a(var4);
 191 |          }
 192 |       }
 193 | 
 194 |       nbt.func_74782_a("Items", var2);
 195 |       return nbt;
 196 |    }
 197 | 
 198 |    @Override
 199 |    public int func_70302_i_() {
 200 |       return this.getInventory().size() + this.testCraftMatrix.func_70302_i_();
 201 |    }
 202 | 
 203 |    @Override
 204 |    public ItemStack func_70301_a(int par1) {
 205 |       return par1 >= this.getInventory().size()
 206 |          ? this.testCraftMatrix.func_70301_a(par1 - this.getInventory().size())
 207 |          : (ItemStack)this.getInventory().get(par1);
 208 |    }
 209 | 
 210 |    @Override
 211 |    public ItemStack func_70298_a(int par1, int par2) {
 212 |       if (par1 >= this.getInventory().size()) {
 213 |          ItemStack result = this.testCraftMatrix.func_70298_a(par1 - this.getInventory().size(), par2);
 214 |          if (result != null) {
 215 |             this.updateInput();
 216 |          }
 217 | 
 218 |          return result;
 219 |       } else if (!((ItemStack)this.getInventory().get(par1)).func_190926_b()) {
 220 |          if (((ItemStack)this.getInventory().get(par1)).func_190916_E() <= par2) {
 221 |             ItemStack var3 = (ItemStack)this.getInventory().get(par1);
 222 |             this.getInventory().set(par1, ItemStack.field_190927_a);
 223 |             return var3;
 224 |          }
 225 | 
 226 |          ItemStack var3 = ((ItemStack)this.getInventory().get(par1)).func_77979_a(par2);
 227 |          if (((ItemStack)this.getInventory().get(par1)).func_190926_b()) {
 228 |             this.getInventory().set(par1, ItemStack.field_190927_a);
 229 |          }
 230 | 
 231 |          this.func_70296_d();
 232 |          return var3;
 233 |       } else {
 234 |          return ItemStack.field_190927_a;
 235 |       }
 236 |    }
 237 | 
 238 |    @Override
 239 |    public ItemStack func_70304_b(int par1) {
 240 |       if (par1 >= this.getInventory().size()) {
 241 |          return this.testCraftMatrix.func_70304_b(par1 - this.getInventory().size());
 242 |       } else if (!((ItemStack)this.getInventory().get(par1)).func_190926_b()) {
 243 |          ItemStack var2 = (ItemStack)this.getInventory().get(par1);
 244 |          this.getInventory().set(par1, ItemStack.field_190927_a);
 245 |          this.func_70296_d();
 246 |          return var2;
 247 |       } else {
 248 |          return ItemStack.field_190927_a;
 249 |       }
 250 |    }
 315 |       if (removeSlots.size() <= 0) {
 316 |          return slots;
 317 |       }
 318 | 
 319 |       int[] returnSlots = new int[slots.length - removeSlots.size()];
 320 |       int j = 0;
 321 | 
 322 |       for (int i = 0; i < slots.length; i++) {
 323 |          if (i <= 0 || !removeSlots.contains(slots[i])) {
 324 |             returnSlots[j] = slots[i];
 325 |             j++;
 326 |          }
 327 |       }
 328 | 
 329 |       return returnSlots;
 330 |    }
 331 | 
 332 |    @Override
 333 |    public boolean func_180462_a(int slotID, ItemStack par2ItemStack, EnumFacing par3) {
 334 |       return this.func_94041_b(slotID, par2ItemStack);
 335 |    }
 336 | 
 337 |    @Override
 338 |    public boolean func_180461_b(int slotID, ItemStack par2ItemStack, EnumFacing par3) {
 339 |       return slotID == 1;
 340 |    }
 341 | 
 342 |    @Override
 343 |    public boolean shouldUseEnergy() {
 344 |       return this.processTicks > 0;
 345 |    }
 346 | 
 347 |    @Override
 348 |    public ItemStack getBatteryInSlot() {
 349 |       return this.func_70301_a(0);
 350 |    }
 351 | 
 352 |    public boolean isItemCompressorInput(ItemStack stack, int id) {
 353 |       for (IRecipe recipe : AssemblyRecipes.getRecipeList()) {
 354 |          if (recipe instanceof ShapedRecipesGC) {
 355 |             if (id < ((ShapedRecipesGC)recipe).recipeItems.length) {
 356 |                ItemStack itemstack1 = ((ShapedRecipesGC)recipe).recipeItems[id];
 357 |                if (stack.func_77973_b() == itemstack1.func_77973_b()
 358 |                   && (itemstack1.func_77952_i() == 32767 || stack.func_77952_i() == itemstack1.func_77952_i())) {
 359 |                   for (int i = 0; i < ((ShapedRecipesGC)recipe).recipeItems.length; i++) {
 360 |                      if (i != id) {
 361 |                         ItemStack itemstack2 = ((ShapedRecipesGC)recipe).recipeItems[i];
 362 |                         if (stack.func_77973_b() == itemstack2.func_77973_b()
 363 |                            && (itemstack2.func_77952_i() == 32767 || stack.func_77952_i() == itemstack2.func_77952_i())) {
 364 |                            ItemStack is3 = this.func_70301_a(id + 3);
 365 |                            ItemStack is4 = this.func_70301_a(i + 3);
 366 |                            return is3.func_190926_b() || !is4.func_190926_b() && is3.func_190916_E() < is4.func_190916_E();
 367 |                         }
 368 |                      }
 369 |                   }
 370 | 
 371 |                   return true;
 372 |                }
 373 |             }
 374 |          } else if (recipe instanceof ShapelessOreRecipeGC) {
 375 |             ArrayList<Object> required = new ArrayList<>(((ShapelessOreRecipeGC)recipe).getInput());
 376 |             Iterator<Object> req = required.iterator();
 377 |             int match = 0;
 378 | 
 379 |             while (req.hasNext()) {
 380 |                Object next = req.next();
 381 |                if (next instanceof ItemStack) {
 382 |                   if (OreDictionary.itemMatches((ItemStack)next, stack, false)) {
 383 |                      match++;
 384 |                   }
 385 |                } else if (next instanceof ArrayList) {
