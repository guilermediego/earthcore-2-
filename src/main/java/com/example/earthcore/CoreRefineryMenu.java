package com.example.earthcore;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.items.SlotItemHandler;

public class CoreRefineryMenu extends AbstractContainerMenu {
   public static final int BUTTON_MODE = 0;
   private static final int SLOT_INPUT = 0;
   private static final int SLOT_SPEED = 1;
   private static final int SLOT_PRODUCTION = 2;
   private static final int PLAYER_START = 7;
   private static final int HOTBAR_START = 34;
   private static final int HOTBAR_END = 43;
   private final ContainerLevelAccess access;
   private final ContainerData data;
   private final CoreRefineryBlockEntity be;

   public CoreRefineryMenu(int id, Inventory inventory, FriendlyByteBuf buf) {
      this(id, inventory, (CoreRefineryBlockEntity)inventory.player.level().getBlockEntity(buf.readBlockPos()), new SimpleContainerData(8));
   }

   public CoreRefineryMenu(int id, Inventory inventory, CoreRefineryBlockEntity be) {
      this(id, inventory, be, be.getDataAccess());
   }

   private CoreRefineryMenu(int id, Inventory inventory, CoreRefineryBlockEntity be, ContainerData data) {
      super((MenuType)ModMenus.CORE_REFINERY.get(), id);
      this.be = be;
      this.data = data;
      this.access = ContainerLevelAccess.create(be.getLevel(), be.getBlockPos());
      this.addSlot(new SlotItemHandler(be.getInput(), 0, 56, 18));
      this.addSlot(new UpgradeSlot(be.getUpgrades().getSlots(), 0, 56, 52, 0));
      this.addSlot(new UpgradeSlot(be.getUpgrades().getSlots(), 1, 74, 52, 1));

      for (int i = 0; i < 4; i++) {
         this.addSlot(new OutputSlot(be.getOutput(), i, 130 + i % 2 * 18, 18 + i / 2 * 18));
      }

      for (int row = 0; row < 3; row++) {
         for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 112 + row * 18));
         }
      }

      for (int col = 0; col < 9; col++) {
         this.addSlot(new Slot(inventory, col, 8 + col * 18, 170));
      }

      this.addDataSlots(data);
   }

   public int getData(int index) {
      return this.data.get(index);
   }

   public CoreRefineryRecipe.Mode getMode() {
      CoreRefineryRecipe.Mode[] modes = CoreRefineryRecipe.Mode.values();
      return modes[Math.floorMod(this.data.get(5), modes.length)];
   }

   public boolean clickMenuButton(Player player, int id) {
      if (id == 0) {
         this.be.toggleMode();
         return true;
      } else {
         return false;
      }
   }

   public ItemStack quickMoveStack(Player player, int index) {
      Slot slot = (Slot)this.slots.get(index);
      if (slot != null && slot.hasItem()) {
         ItemStack stack = slot.getItem();
         ItemStack copy = stack.copy();
         if (index < 7) {
            if (!this.moveItemStackTo(stack, 7, 43, true)) {
               return ItemStack.EMPTY;
            }
         } else if (stack.is((Item)ModItems.SPEED_UPGRADE.get())) {
            if (!this.moveItemStackTo(stack, 1, 2, false)) {
               return ItemStack.EMPTY;
            }
         } else if (stack.is((Item)ModItems.PRODUCTION_UPGRADE.get())) {
            if (!this.moveItemStackTo(stack, 2, 3, false)) {
               return ItemStack.EMPTY;
            }
         } else if (this.be.getInput().isItemValid(0, stack)) {
            if (!this.moveItemStackTo(stack, 0, 1, false)) {
               return ItemStack.EMPTY;
            }
         } else if (index < 34) {
            if (!this.moveItemStackTo(stack, 34, 43, false)) {
               return ItemStack.EMPTY;
            }
         } else if (!this.moveItemStackTo(stack, 7, 34, false)) {
            return ItemStack.EMPTY;
         }

         this.be.setChanged();
         if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
         } else {
            slot.setChanged();
         }

         if (stack.getCount() == copy.getCount()) {
            return ItemStack.EMPTY;
         } else {
            slot.onTake(player, stack);
            return copy;
         }
      } else {
         return ItemStack.EMPTY;
      }
   }

   public boolean stillValid(Player player) {
      return stillValid(this.access, player, (Block)ModBlocks.CORE_REFINERY.get());
   }
}
