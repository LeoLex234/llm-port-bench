原始行號 | 原始內容
 541 |    @Override
 542 |    public boolean shouldUseEnergy() {
 543 |       return false;
 544 |    }
 545 | 
 546 |    @Override
 547 |    public EnumFacing byIndex() {
 548 |       IBlockState state = this.field_145850_b.func_180495_p(this.func_174877_v());
 549 |       return state.func_177230_c() instanceof BlockLaserTurret ? (EnumFacing)state.func_177229_b(BlockLaserTurret.FACING) : EnumFacing.NORTH;
 550 |    }
 551 | 
 552 |    @Override
 553 |    public EnumFacing getElectricInputDirection() {
 554 |       switch (this.getSide(IMachineSides.MachineSide.ELECTRIC_IN)) {
 555 |          case RIGHT:
 556 |             return this.byIndex().func_176735_f();
 557 |          case REAR:
 558 |             return this.byIndex().func_176734_d();
 559 |          case TOP:
 560 |             return EnumFacing.UP;
 561 |          case BOTTOM:
 562 |             return EnumFacing.DOWN;
 563 |          case LEFT:
 564 |          default:
 565 |             return this.byIndex().func_176746_e();
 566 |       }
 567 |    }
 568 | 
 569 |    public void setOwnerUUID(UUID uniqueID) {
 570 |       this.ownerUUID = uniqueID;
 571 |       if (uniqueID != null) {
 572 |          EntityPlayer player = this.field_145850_b.func_152378_a(uniqueID);
 573 |          if (player != null) {
 574 |             this.ownerName = player.func_70005_c_();
 575 |          }
 576 |       }
 577 | 
 578 |       UnmodifiableIterator var4 = SpaceRaceManager.getSpaceRaces().iterator();
 579 | 
 580 |       while (var4.hasNext()) {
 581 |          SpaceRace race = (SpaceRace)var4.next();
 582 |          if (this.ownerName != null && race.getPlayerNames().contains(this.ownerName)) {
 583 |             this.setOwnerSpaceRace(race);
 584 |          }
 585 |       }
 666 | 
 667 |       return result;
 668 |    }
 669 | 
 670 |    @Override
 671 |    public IMachineSides.MachineSide[] listConfigurableSides() {
 672 |       return new IMachineSides.MachineSide[]{IMachineSides.MachineSide.ELECTRIC_IN};
 673 |    }
 674 | 
 675 |    @Override
 676 |    public IMachineSides.Face[] listDefaultFaces() {
 677 |       return new IMachineSides.Face[]{IMachineSides.Face.LEFT};
 678 |    }
 679 | 
 680 |    @Override
 681 |    public synchronized IMachineSides.MachineSidePack[] getAllMachineSides() {
 682 |       if (this.machineSides == null) {
 683 |          this.initialiseSides();
 684 |       }
 685 | 
 686 |       return this.machineSides;
 687 |    }
 688 | 
 689 |    @Override
 690 |    public void setupMachineSides(int length) {
 691 |       this.machineSides = new IMachineSides.MachineSidePack[length];
 692 |    }
 693 | 
 694 |    public void onLoad() {
 695 |       this.clientOnLoad();
 696 |    }
 697 | 
 698 |    @Override
 699 |    public IMachineSidesProperties getConfigurationType() {
 700 |       return BlockMachineTiered.MACHINESIDES_RENDERTYPE;
 701 |    }
 702 | 
 703 |    @Deprecated
 704 |    @ForRemoval(deadline = "4.1.0")
 705 |    @ReplaceWith("byIndex()")
 706 |    @Override
 707 |    public EnumFacing getFront() {
 708 |       return this.byIndex();
 709 |    }
 710 | 
 711 |    // $VF: Compiled from TileEntityLaserTurret.java
 712 |    private class EntityEntrySortable {
 713 |       private EntityLivingBase entity;
 714 |       private double distance;
 715 | 
 716 |       public EntityEntrySortable(EntityLivingBase entity, double distance) {
