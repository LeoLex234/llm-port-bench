原始行號 | 原始內容
 590 |                      new PacketSimple(
 591 |                         PacketSimple.EnumSimplePacket.C_UPDATE_SPACESTATION_DATA, GCCoreUtil.getDimensionID(player.field_70170_p), new Object[]{dimID, var2x}
 592 |                      ),
 593 |                      player
 594 |                   );
 595 |             }
 596 | 
 597 |             removeEntityFromWorld(worldOld, player, true);
 598 |             if (ridingRocket != null) {
 599 |                spawnPos = new Vector3(ridingRocket);
 600 |             } else {
 601 |                spawnPos = type.getPlayerSpawnLocation((WorldServer)worldNew, player);
 602 |             }
 603 | 
 604 |             forceMoveEntityToPos(entity, (WorldServer)worldNew, spawnPos, true);
 605 |             GalacticraftCore.logger
 606 |                .info("Server attempting to transfer player " + PlayerUtil.getName(player) + " to dimension " + GCCoreUtil.getDimensionID(worldNew));
 607 |             if (worldNew.field_73011_w instanceof WorldProviderSpaceStation) {
 608 |                GalacticraftCore.packetPipeline
 609 |                   .sendTo(new PacketSimple(PacketSimple.EnumSimplePacket.C_RESET_THIRD_PERSON, GCCoreUtil.getDimensionID(worldNew), new Object[0]), player);
 610 |             }
 611 | 
 612 |             player.field_71075_bZ.field_75100_b = false;
 613 |             player.field_71133_b.func_184103_al().func_72375_a(player, (WorldServer)worldOld);
 614 |             player.field_71134_c.func_73080_a((WorldServer)worldNew);
 615 |             player.field_71135_a.func_147359_a(new SPacketPlayerAbilities(player.field_71075_bZ));
 616 |             player.field_71133_b.func_184103_al().func_72354_b(player, (WorldServer)worldNew);
 617 |             player.field_71133_b.func_184103_al().func_72385_f(player);
 618 | 
 619 |             for (Object o : player.func_70651_bq()) {
 620 |                PotionEffect var10 = (PotionEffect)o;
 649 |             }
 650 |          }
 651 |       } else if (entity instanceof EntityPlayerMP) {
 652 |          player = (EntityPlayerMP)entity;
 653 |          player.func_71053_j();
 654 |          GCPlayerStats stats = GCPlayerStats.get(player);
 655 |          stats.setUsingPlanetSelectionGui(false);
 656 |          if (ridingRocket != null) {
 657 |             spawnPos = new Vector3(ridingRocket);
 658 |          } else {
 659 |             spawnPos = type.getPlayerSpawnLocation((WorldServer)entity.field_70170_p, (EntityPlayerMP)entity);
 660 |          }
 661 | 
 662 |          forceMoveEntityToPos(entity, (WorldServer)worldNew, spawnPos, false);
 663 |          GalacticraftCore.logger
 664 |             .info("Server attempting to transfer player " + PlayerUtil.getName(player) + " within same dimension " + GCCoreUtil.getDimensionID(worldNew));
 665 |          if (worldNew.field_73011_w instanceof WorldProviderSpaceStation) {
 666 |             GalacticraftCore.packetPipeline
 667 |                .sendTo(new PacketSimple(PacketSimple.EnumSimplePacket.C_RESET_THIRD_PERSON, GCCoreUtil.getDimensionID(worldNew), new Object[0]), player);
 668 |          }
 669 | 
 670 |          player.field_71075_bZ.field_75100_b = false;
 671 |       }
 672 | 
 673 |       if (player != null) {
 674 |          GCPlayerStats stats = GCPlayerStats.get(player);
 675 |          if (ridingRocket == null
 676 |             && type.useParachute()
 677 |             && stats.getExtendedInventory().func_70301_a(4) != null
 678 |             && stats.getExtendedInventory().func_70301_a(4).func_77973_b() instanceof ItemParaChute) {
 679 |             GCPlayerHandler.setUsingParachute(player, stats, true);
 680 |          } else {
 681 |             GCPlayerHandler.setUsingParachute(player, stats, false);
 682 |          }
 683 | 
 684 |          if (stats.getRocketStacks() != null && !stats.getRocketStacks().isEmpty()) {
 685 |             for (int stack = 0; stack < stats.getRocketStacks().size(); stack++) {
 686 |                if (transferInv) {
 687 |                   if (((ItemStack)stats.getRocketStacks().get(stack)).func_190926_b()) {
 688 |                      if (stack == stats.getRocketStacks().size() - 1) {
 689 |                         if (stats.getRocketItem() != null) {
 690 |                            stats.getRocketStacks().set(stack, new ItemStack(stats.getRocketItem(), 1, stats.getRocketType()));
 691 |                         }
 692 |                      } else if (stack == stats.getRocketStacks().size() - 2) {
 693 |                         ItemStack launchpad = stats.getLaunchpadStack();
 694 |                         stats.getRocketStacks().set(stack, launchpad == null ? ItemStack.field_190927_a : launchpad);
 695 |                         stats.setLaunchpadStack(null);
 696 |                      }
 697 |                   }
 698 |                } else {
 699 |                   stats.getRocketStacks().set(stack, ItemStack.field_190927_a);
 700 |                }
 701 |             }
 702 |          }
 703 | 
 704 |          if (transferInv && stats.getChestSpawnCooldown() == 0) {
 705 |             stats.setChestSpawnVector(type.getParaChestSpawnLocation((WorldServer)entity.field_70170_p, player, new Random()));
 706 |             stats.setChestSpawnCooldown(200);
 707 |          }
 708 |       }
 709 | 
 710 |       if (ridingRocket != null) {
 711 |          boolean previous = CompatibilityManager.forceLoadChunks((WorldServer)worldNew);
 712 |          ridingRocket.field_98038_p = true;
 713 |          worldNew.func_72838_d(ridingRocket);
 714 |          ridingRocket.func_70029_a(worldNew);
 715 |          worldNew.func_72866_a(ridingRocket, true);
 716 |          CompatibilityManager.forceLoadChunksEnd((WorldServer)worldNew, previous);
 717 |          entity.func_184220_m(ridingRocket);
 718 |          GalacticraftCore.logger
 719 |             .debug(
 720 |                "Entering rocket at : "
 721 |                   + entity.field_70165_t
 722 |                   + ","
 723 |                   + entity.field_70161_v
 724 |                   + " rocket at: "
 725 |                   + ridingRocket.field_70165_t
 726 |                   + ","
 727 |                   + ridingRocket.field_70161_v
 728 |             );
 729 |       } else if (otherRiddenEntity != null) {
 730 |          if (dimChange) {
 731 |             World worldOld = otherRiddenEntity.field_70170_p;
 732 |             NBTTagCompound nbt = new NBTTagCompound();
 733 |             otherRiddenEntity.func_70039_c(nbt);
 734 |             removeEntityFromWorld(worldOld, otherRiddenEntity, true);
 735 |             otherRiddenEntity = EntityList.func_75615_a(nbt, worldNew);
 736 |             worldNew.func_72838_d(otherRiddenEntity);
 737 |             otherRiddenEntity.func_70029_a(worldNew);
 738 |          }
 739 | 
 740 |          otherRiddenEntity.func_70080_a(
 741 |             entity.field_70165_t, entity.field_70163_u - 10.0, entity.field_70161_v, otherRiddenEntity.field_70177_z, otherRiddenEntity.field_70125_A
 742 |          );
 743 |          worldNew.func_72866_a(otherRiddenEntity, true);
 744 |       }
 745 | 
 746 |       if (entity instanceof EntityPlayerMP) {
 747 |          if (dimChange) {
 748 |             FMLCommonHandler.instance().firePlayerChangedDimensionEvent((EntityPlayerMP)entity, oldDimID, dimID);
 749 |          }
 750 | 
 751 |          type.onSpaceDimensionChanged(worldNew, (EntityPlayerMP)entity, ridingRocket != null);
 752 |       }
 753 | 
 754 |       return entity;
 755 |    }
 756 | 
 757 |    public static Entity teleportEntitySimple(World worldNew, int dimID, EntityPlayerMP player, Vector3 spawnPos) {
 758 |       if (player.func_184187_bx() != null) {
 759 |          player.func_184187_bx().func_70106_y();
 760 |          player.func_184210_p();
 761 |       }
 762 | 
 763 |       World worldOld = player.field_70170_p;
 764 |       int oldDimID = GCCoreUtil.getDimensionID(worldOld);
 765 |       boolean dimChange = worldOld != worldNew;
