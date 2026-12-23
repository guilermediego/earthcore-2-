package com.example.earthcore;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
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

public class OreSynthesizerMenu extends AbstractContainerMenu {
   public static final int DATA_FIXED = 8;
   private static final int SLOT_INPUT = 0;
   private static final int SLOT_ABRASIVE = 1;
   private static final int SLOT_SPEED = 2;
   private static final int SLOT_PRODUCTION = 3;
   private static final int SLOT_PARALLEL = 4;
   private static final int PLAYER_START = 5;
   private static final int HOTBAR_START = 32;
   private static final int HOTBAR_END = 41;
   private final ContainerLevelAccess access;
   private final ContainerData data;
   private final OreSynthesizerBlockEntity be;
   private final List<OreSynthesizerMenu.Compartment> compartments;

   public OreSynthesizerMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
      this(id, inventory, (OreSynthesizerBlockEntity)inventory.player.level().getBlockEntity(buf.readBlockPos()), readCompartments(buf), null);
   }

   public OreSynthesizerMenu(int id, Inventory inventory, OreSynthesizerBlockEntity be, List<Item> items) {
      this(id, inventory, be, withDimensions(be, items), be);
   }

   private OreSynthesizerMenu(
      int id, Inventory inventory, OreSynthesizerBlockEntity be, List<OreSynthesizerMenu.Compartment> compartments, OreSynthesizerBlockEntity server
   ) {
      super((MenuType)ModMenus.ORE_SYNTHESIZER.get(), id);
      this.be = be;
      this.compartments = compartments;
      this.data = (ContainerData)(server != null ? serverData(server, compartments) : new SimpleContainerData(8 + compartments.size()));
      this.access = ContainerLevelAccess.create(be.getLevel(), be.getBlockPos());
      this.addSlot(new SlotItemHandler(be.getInput(), 0, 40, 18));
      this.addSlot(new SlotItemHandler(be.getAbrasive(), 0, 40, 40));
      this.addSlot(new UpgradeSlot(be.getUpgrades().getSlots(), 0, 62, 18, 0));
      this.addSlot(new UpgradeSlot(be.getUpgrades().getSlots(), 1, 62, 40, 1));
      this.addSlot(new UpgradeSlot(be.getParallel(), 0, 84, 18, 2));

      for (int row = 0; row < 3; row++) {
         for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 140 + row * 18));
         }
      }

      for (int col = 0; col < 9; col++) {
         this.addSlot(new Slot(inventory, col, 8 + col * 18, 198));
      }

      this.addDataSlots(this.data);
   }

   private static List<OreSynthesizerMenu.Compartment> withDimensions(OreSynthesizerBlockEntity be, List<Item> items) {
      MinecraftServer server = be.getLevel() == null ? null : be.getLevel().getServer();
      List<OreSynthesizerMenu.Compartment> list = new ArrayList<>();

      for (Item item : items) {
         list.add(new OreSynthesizerMenu.Compartment(item, server == null ? List.of() : OreCatalog.dimensionsOf(server, item)));
      }

      return list;
   }

   public static void writeExtra(RegistryFriendlyByteBuf buf, BlockPos pos, OreSynthesizerBlockEntity be, List<Item> items) {
      buf.writeBlockPos(pos);
      List<OreSynthesizerMenu.Compartment> list = withDimensions(be, items);
      buf.writeVarInt(list.size());

      for (OreSynthesizerMenu.Compartment c : list) {
         buf.writeResourceLocation(BuiltInRegistries.ITEM.getKey(c.item()));
         buf.writeVarInt(c.dimensions().size());
         c.dimensions().forEach(buf::writeResourceLocation);
      }
   }

   private static List<OreSynthesizerMenu.Compartment> readCompartments(RegistryFriendlyByteBuf buf) {
      int size = buf.readVarInt();
      List<OreSynthesizerMenu.Compartment> list = new ArrayList<>(size);

      for (int i = 0; i < size; i++) {
         Item item = (Item)BuiltInRegistries.ITEM.get(buf.readResourceLocation());
         int dims = buf.readVarInt();
         List<ResourceLocation> dimensions = new ArrayList<>(dims);

         for (int d = 0; d < dims; d++) {
            dimensions.add(buf.readResourceLocation());
         }

         list.add(new OreSynthesizerMenu.Compartment(item, dimensions));
      }

      return list;
   }

   private static ContainerData serverData(final OreSynthesizerBlockEntity be, final List<OreSynthesizerMenu.Compartment> compartments) {
      return new ContainerData() {
         public int get(int index) {
            return switch (index) {
               case 0 -> be.progress();
               case 1 -> be.processTicks();
               case 2 -> be.energyStored();
               case 3 -> be.water();
               case 4 -> be.status();
               case 5 -> be.activeJobs();
               case 6 -> be.maxJobs();
               case 7 -> {
                  Item full = be.fullCompartment();
                  int found = 0;

                  for (int i = 0; full != null && i < compartments.size(); i++) {
                     if (compartments.get(i).item() == full) {
                        found = i + 1;
                        break;
                     }
                  }

                  yield found;
               }
               default -> be.count(compartments.get(index - 8).item());
            };
         }

         public void set(int index, int value) {
         }

         public int getCount() {
            return 8 + compartments.size();
         }
      };
   }

   public int getData(int index) {
      return this.data.get(index);
   }

   public List<OreSynthesizerMenu.Compartment> getCompartments() {
      return this.compartments;
   }

   public int countAt(int index) {
      return this.data.get(8 + index);
   }

   public boolean clickMenuButton(Player player, int id) {
      int index = id >> 1;
      if (index >= 0 && index < this.compartments.size()) {
         Item item = this.compartments.get(index).item();
         int max = item.getDefaultMaxStackSize();
         int wanted = (id & 1) == 1 ? this.be.count(item) : Math.min(max, this.be.count(item));
         wanted = Math.min(wanted, roomFor(player.getInventory(), new ItemStack(item)));

         while (wanted > 0) {
            int n = Math.min(wanted, max);
            ItemStack stack = new ItemStack(item, this.be.extract(item, n, true));
            if (stack.isEmpty()) {
               break;
            }

            int before = stack.getCount();
            player.getInventory().add(stack);
            int moved = before - stack.getCount();
            if (moved <= 0) {
               break;
            }

            this.be.extract(item, moved, false);
            wanted -= moved;
            if (moved < before) {
               break;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   private static int roomFor(Inventory inventory, ItemStack stack) {
      int room = 0;

      for (ItemStack slot : inventory.items) {
         if (slot.isEmpty()) {
            room += Math.min(stack.getMaxStackSize(), inventory.getMaxStackSize());
         } else if (ItemStack.isSameItemSameComponents(slot, stack)) {
            room += Math.max(0, Math.min(slot.getMaxStackSize(), inventory.getMaxStackSize()) - slot.getCount());
         }
      }

      return room;
   }

   public ItemStack quickMoveStack(Player player, int index) {
      Slot slot = (Slot)this.slots.get(index);
      if (slot != null && slot.hasItem()) {
         ItemStack stack = slot.getItem();
         ItemStack copy = stack.copy();
         if (index < 5) {
            if (!this.moveItemStackTo(stack, 5, 41, true)) {
               return ItemStack.EMPTY;
            }
         } else if (stack.is((Item)ModItems.CORE_SHARD.get())) {
            if (!this.moveItemStackTo(stack, 0, 1, false)) {
               return ItemStack.EMPTY;
            }
         } else if (stack.is((Item)ModItems.ABRASIVE.get())) {
            if (!this.moveItemStackTo(stack, 1, 2, false)) {
               return ItemStack.EMPTY;
            }
         } else if (stack.is((Item)ModItems.SPEED_UPGRADE.get())) {
            if (!this.moveItemStackTo(stack, 2, 3, false)) {
               return ItemStack.EMPTY;
            }
         } else if (stack.is((Item)ModItems.PRODUCTION_UPGRADE.get())) {
            if (!this.moveItemStackTo(stack, 3, 4, false)) {
               return ItemStack.EMPTY;
            }
         } else if (stack.is((Item)ModItems.PARALLEL_UPGRADE.get())) {
            if (!this.moveItemStackTo(stack, 4, 5, false)) {
               return ItemStack.EMPTY;
            }
         } else if (index < 32) {
            if (!this.moveItemStackTo(stack, 32, 41, false)) {
               return ItemStack.EMPTY;
            }
         } else if (!this.moveItemStackTo(stack, 5, 32, false)) {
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
      return stillValid(this.access, player, (Block)ModBlocks.ORE_SYNTHESIZER.get());
   }

   public record Compartment(Item item, List<ResourceLocation> dimensions) {
   }
}
