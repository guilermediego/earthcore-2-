package com.example.earthcore;

import it.unimi.dsi.fastutil.objects.ObjectListIterator;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.LootParams.Builder;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

public class OreSynthesizerBlockEntity extends BlockEntity implements UpgradeableMachine, MenuProvider {
   public static final int PROCESS_TIME = 100;
   public static final int ENERGY_CAPACITY = 32000;
   public static final int TANK_CAPACITY = 4000;
   public static final int WATER_PER_OP = 250;
   public static final int COMPARTMENT_CAPACITY = 512;
   public static final int MAX_PARALLEL = 8;
   public static final int MAX_COMPARTMENTS = 256;
   private static final int ENERGY_RECEIVE = 2000;
   private static final int BASE_ENERGY_PER_TICK = 40;
   private static final int ABRASIVE_USES = 8;
   private static final int ROLL_ATTEMPTS = 32;
   public static final int STATUS_IDLE = 0;
   public static final int STATUS_WORKING = 1;
   public static final int STATUS_NO_ENERGY = 2;
   public static final int STATUS_NO_WATER = 3;
   public static final int STATUS_NO_ABRASIVE = 4;
   public static final int STATUS_STORAGE_FULL = 5;
   public static final int STATUS_NO_ORES = 6;
   private final ItemStackHandler input = new ItemStackHandler(1) {
      protected void onContentsChanged(int slot) {
         OreSynthesizerBlockEntity.this.setChanged();
      }

      public boolean isItemValid(int slot, ItemStack stack) {
         return stack.is((Item)ModItems.CORE_SHARD.get());
      }
   };
   private final ItemStackHandler abrasive = new ItemStackHandler(1) {
      protected void onContentsChanged(int slot) {
         OreSynthesizerBlockEntity.this.setChanged();
      }

      public boolean isItemValid(int slot, ItemStack stack) {
         return stack.is((Item)ModItems.ABRASIVE.get());
      }
   };
   private final ItemStackHandler parallel = new ItemStackHandler(1) {
      protected void onContentsChanged(int slot) {
         OreSynthesizerBlockEntity.this.setChanged();
      }

      public boolean isItemValid(int slot, ItemStack stack) {
         return stack.is((Item)ModItems.PARALLEL_UPGRADE.get());
      }

      public int getSlotLimit(int slot) {
         return 8;
      }
   };
   private final FluidTank tank = new FluidTank(4000, fluid -> fluid.is(Fluids.WATER)) {
      protected void onContentsChanged() {
         OreSynthesizerBlockEntity.this.setChanged();
      }

      public FluidStack drain(int maxDrain, FluidAction action) {
         return FluidStack.EMPTY;
      }

      public FluidStack drain(FluidStack resource, FluidAction action) {
         return FluidStack.EMPTY;
      }
   };
   private final OreSynthesizerBlockEntity.MachineEnergy energy = new OreSynthesizerBlockEntity.MachineEnergy(32000, 2000);
   private final Map<Item, Integer> storage = new LinkedHashMap<>();
   private final List<OreSynthesizerBlockEntity.Job> jobs = new ArrayList<>();
   private final Upgrades upgrades = new Upgrades(this::setChanged);
   private int abrasiveCharges;
   private int status = 0;
   private final IItemHandler automation = new IItemHandler() {
      public int getSlots() {
         return 2 + OreSynthesizerBlockEntity.this.storage.size();
      }

      public ItemStack getStackInSlot(int slot) {
         if (slot == 0) {
            return OreSynthesizerBlockEntity.this.input.getStackInSlot(0);
         } else if (slot == 1) {
            return OreSynthesizerBlockEntity.this.abrasive.getStackInSlot(0);
         } else {
            Item item = OreSynthesizerBlockEntity.this.compartmentAt(slot - 2);
            if (item == null) {
               return ItemStack.EMPTY;
            } else {
               int count = Math.min(OreSynthesizerBlockEntity.this.count(item), item.getDefaultMaxStackSize());
               return count <= 0 ? ItemStack.EMPTY : new ItemStack(item, count);
            }
         }
      }

      public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
         if (slot == 0) {
            return OreSynthesizerBlockEntity.this.input.insertItem(0, stack, simulate);
         } else {
            return slot == 1 ? OreSynthesizerBlockEntity.this.abrasive.insertItem(0, stack, simulate) : stack;
         }
      }

      public ItemStack extractItem(int slot, int amount, boolean simulate) {
         if (slot < 2) {
            return ItemStack.EMPTY;
         } else {
            Item item = OreSynthesizerBlockEntity.this.compartmentAt(slot - 2);
            if (item == null) {
               return ItemStack.EMPTY;
            } else {
               int taken = OreSynthesizerBlockEntity.this.extract(item, Math.min(amount, item.getDefaultMaxStackSize()), simulate);
               return taken <= 0 ? ItemStack.EMPTY : new ItemStack(item, taken);
            }
         }
      }

      public int getSlotLimit(int slot) {
         if (slot == 0) {
            return OreSynthesizerBlockEntity.this.input.getSlotLimit(0);
         } else {
            return slot == 1 ? OreSynthesizerBlockEntity.this.abrasive.getSlotLimit(0) : 512;
         }
      }

      public boolean isItemValid(int slot, ItemStack stack) {
         if (slot == 0) {
            return OreSynthesizerBlockEntity.this.input.isItemValid(0, stack);
         } else {
            return slot == 1 ? OreSynthesizerBlockEntity.this.abrasive.isItemValid(0, stack) : false;
         }
      }
   };

   public OreSynthesizerBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ModBlockEntities.ORE_SYNTHESIZER.get(), pos, state);
   }

   public IItemHandler getAutomationHandler() {
      return this.automation;
   }

   public IEnergyStorage getEnergy() {
      return this.energy;
   }

   public IFluidHandler getTank() {
      return this.tank;
   }

   public ItemStackHandler getInput() {
      return this.input;
   }

   public ItemStackHandler getAbrasive() {
      return this.abrasive;
   }

   public ItemStackHandler getParallel() {
      return this.parallel;
   }

   @Override
   public Upgrades getUpgrades() {
      return this.upgrades;
   }

   public Component getDisplayName() {
      return Component.translatable("block.earthcore.ore_synthesizer");
   }

   public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
      return new OreSynthesizerMenu(id, inventory, this, this.compartments());
   }

   public int count(Item item) {
      return this.storage.getOrDefault(item, 0);
   }

   private Item compartmentAt(int index) {
      int i = 0;

      for (Item item : this.storage.keySet()) {
         if (i++ == index) {
            return item;
         }
      }

      return null;
   }

   public int extract(Item item, int amount, boolean simulate) {
      int taken = Math.min(this.count(item), Math.max(0, amount));
      if (!simulate && taken > 0) {
         this.storage.put(item, this.count(item) - taken);
         this.setChanged();
      }

      return taken;
   }

   public List<Item> compartments() {
      List<Item> list = new ArrayList<>();
      if (this.level instanceof ServerLevel server) {
         list.addAll(OreCatalog.oresFor(server.getServer(), server.dimension()));
      }

      for (Item item : this.storage.keySet()) {
         if (!list.contains(item)) {
            list.add(item);
         }
      }

      return (List<Item>)(list.size() > 256 ? new ArrayList<>(list.subList(0, 256)) : list);
   }

   public Item fullCompartment() {
      for (Entry<Item, Integer> entry : this.storage.entrySet()) {
         if (entry.getValue() >= 512) {
            return entry.getKey();
         }
      }

      return null;
   }

   private int reserved(Item item) {
      int total = this.count(item);

      for (OreSynthesizerBlockEntity.Job job : this.jobs) {
         if (job.result.is(item)) {
            total += job.result.getCount();
         }
      }

      return total;
   }

   public int maxJobs() {
      return 1 + this.parallel.getStackInSlot(0).getCount();
   }

   public int activeJobs() {
      return this.jobs.size();
   }

   public int status() {
      return this.status;
   }

   public int progress() {
      int best = 0;

      for (OreSynthesizerBlockEntity.Job job : this.jobs) {
         best = Math.max(best, job.progress);
      }

      return best;
   }

   public int processTicks() {
      return this.upgrades.scaleTicks(100);
   }

   public int energyStored() {
      return this.energy.getEnergyStored();
   }

   public int water() {
      return this.tank.getFluidAmount();
   }

   private int energyPerJob() {
      return 40 * (1 + this.upgrades.speed());
   }

   private boolean hasAbrasive() {
      return this.abrasiveCharges > 0 || !this.abrasive.getStackInSlot(0).isEmpty();
   }

   private int startBlocker() {
      if (this.input.getStackInSlot(0).isEmpty()) {
         return 0;
      } else if (!this.hasAbrasive()) {
         return 4;
      } else {
         return this.tank.getFluidAmount() < 250 ? 3 : 1;
      }
   }

   private void useConsumables() {
      this.input.extractItem(0, 1, false);
      if (this.abrasiveCharges <= 0) {
         this.abrasive.extractItem(0, 1, false);
         this.abrasiveCharges = 8;
      }

      this.abrasiveCharges--;
      FluidStack fluid = this.tank.getFluid();
      int left = fluid.getAmount() - 250;
      this.tank.setFluid(left > 0 ? fluid.copyWithAmount(left) : FluidStack.EMPTY);
   }

   public static void serverTick(Level level, BlockPos pos, BlockState state, OreSynthesizerBlockEntity be) {
      if (level instanceof ServerLevel server) {
         if (be.fullCompartment() != null) {
            be.status = 5;
         } else {
            int blocker = 1;

            while (be.jobs.size() < be.maxJobs()) {
               blocker = be.startBlocker();
               if (blocker != 1) {
                  break;
               }

               if (!be.tryStartJob(server)) {
                  blocker = be.jobs.isEmpty() ? 6 : 1;
                  break;
               }
            }

            if (be.jobs.isEmpty()) {
               be.status = blocker;
            } else {
               int cost = be.energyPerJob();
               int ticks = be.processTicks();
               boolean starved = false;

               for (OreSynthesizerBlockEntity.Job job : be.jobs) {
                  if (be.energy.getEnergyStored() < cost) {
                     starved = true;
                     break;
                  }

                  be.energy.consume(cost);
                  job.progress++;
               }

               be.status = starved ? 2 : 1;
               Iterator<OreSynthesizerBlockEntity.Job> it = be.jobs.iterator();

               while (it.hasNext()) {
                  OreSynthesizerBlockEntity.Job job = it.next();
                  if (job.progress >= ticks) {
                     be.storage.merge(job.result.getItem(), job.result.getCount(), Integer::sum);
                     it.remove();
                  }
               }

               be.setChanged();
            }
         }
      }
   }

   private boolean tryStartJob(ServerLevel level) {
      ItemStack rolled = this.rollOre(level);
      if (rolled.isEmpty()) {
         return false;
      } else {
         Item item = rolled.getItem();
         int space = 512 - this.reserved(item);
         if (space <= 0) {
            return false;
         } else {
            int amount = 1;
            if (this.upgrades.rollExtra(level.random)) {
               amount++;
            }

            this.useConsumables();
            this.jobs.add(new OreSynthesizerBlockEntity.Job(new ItemStack(item, Math.min(amount, space)), 0));
            this.storage.putIfAbsent(item, 0);
            this.setChanged();
            return true;
         }
      }
   }

   private ItemStack rollOre(ServerLevel level) {
      List<Item> allowed = OreCatalog.oresFor(level.getServer(), level.dimension());
      if (allowed.isEmpty()) {
         return ItemStack.EMPTY;
      } else {
         LootTable table = level.getServer().reloadableRegistries().getLootTable(OreCatalog.tableFor(level.getServer(), level.dimension()));
         LootParams params = new Builder(level).create(LootContextParamSets.EMPTY);

         for (int i = 0; i < 32; i++) {
            ObjectListIterator var6 = table.getRandomItems(params).iterator();

            while (var6.hasNext()) {
               ItemStack stack = (ItemStack)var6.next();
               if (!stack.isEmpty() && allowed.contains(stack.getItem())) {
                  return stack;
               }
            }
         }

         return ItemStack.EMPTY;
      }
   }

   public void dropContents(Level level, BlockPos pos) {
      Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), this.input.getStackInSlot(0));
      Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), this.abrasive.getStackInSlot(0));
      Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), this.parallel.getStackInSlot(0));
      if (!this.jobs.isEmpty()) {
         Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), new ItemStack((ItemLike)ModItems.CORE_SHARD.get(), this.jobs.size()));
      }

      for (Entry<Item, Integer> entry : this.storage.entrySet()) {
         int left = entry.getValue();
         int max = entry.getKey().getDefaultMaxStackSize();

         while (left > 0) {
            int n = Math.min(left, max);
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), new ItemStack((ItemLike)entry.getKey(), n));
            left -= n;
         }
      }

      this.upgrades.drop(level, pos);
   }

   protected void saveAdditional(CompoundTag tag, Provider registries) {
      super.saveAdditional(tag, registries);
      tag.put("Input", this.input.serializeNBT(registries));
      tag.put("Abrasive", this.abrasive.serializeNBT(registries));
      tag.put("Parallel", this.parallel.serializeNBT(registries));
      tag.put("Tank", this.tank.writeToNBT(registries, new CompoundTag()));
      tag.put("Energy", this.energy.serializeNBT(registries));
      tag.putInt("AbrasiveCharges", this.abrasiveCharges);
      ListTag stored = new ListTag();

      for (Entry<Item, Integer> entry : this.storage.entrySet()) {
         CompoundTag e = new CompoundTag();
         e.putString("id", BuiltInRegistries.ITEM.getKey(entry.getKey()).toString());
         e.putInt("count", entry.getValue());
         stored.add(e);
      }

      tag.put("Storage", stored);
      ListTag running = new ListTag();

      for (OreSynthesizerBlockEntity.Job job : this.jobs) {
         CompoundTag e = new CompoundTag();
         e.putString("id", BuiltInRegistries.ITEM.getKey(job.result.getItem()).toString());
         e.putInt("count", job.result.getCount());
         e.putInt("progress", job.progress);
         running.add(e);
      }

      tag.put("Jobs", running);
      this.upgrades.save(tag, registries);
   }

   protected void loadAdditional(CompoundTag tag, Provider registries) {
      super.loadAdditional(tag, registries);
      this.input.deserializeNBT(registries, tag.getCompound("Input"));
      this.abrasive.deserializeNBT(registries, tag.getCompound("Abrasive"));
      if (tag.contains("Parallel")) {
         this.parallel.deserializeNBT(registries, tag.getCompound("Parallel"));
      }

      this.tank.readFromNBT(registries, tag.getCompound("Tank"));
      if (tag.contains("Energy")) {
         this.energy.deserializeNBT(registries, tag.get("Energy"));
      }

      this.abrasiveCharges = tag.getInt("AbrasiveCharges");
      this.storage.clear();

      for (Tag t : tag.getList("Storage", 10)) {
         CompoundTag e = (CompoundTag)t;
         Item item = itemById(e.getString("id"));
         if (item != null) {
            this.storage.merge(item, e.getInt("count"), Integer::sum);
         }
      }

      this.jobs.clear();

      for (Tag tx : tag.getList("Jobs", 10)) {
         CompoundTag e = (CompoundTag)tx;
         Item item = itemById(e.getString("id"));
         if (item != null) {
            this.jobs.add(new OreSynthesizerBlockEntity.Job(new ItemStack(item, Math.max(1, e.getInt("count"))), e.getInt("progress")));
         }
      }

      this.migrateLegacyOutput(tag, registries);
      this.upgrades.load(tag, registries);
   }

   private void migrateLegacyOutput(CompoundTag tag, Provider registries) {
      if (tag.contains("Output")) {
         ItemStackHandler legacy = new ItemStackHandler(9);
         legacy.deserializeNBT(registries, tag.getCompound("Output"));

         for (int i = 0; i < legacy.getSlots(); i++) {
            ItemStack stack = legacy.getStackInSlot(i);
            if (!stack.isEmpty()) {
               this.storage.merge(stack.getItem(), stack.getCount(), Integer::sum);
            }
         }
      }

      if (tag.contains("Pending")) {
         ItemStack pending = ItemStack.parseOptional(registries, tag.getCompound("Pending"));
         if (!pending.isEmpty()) {
            this.storage.merge(pending.getItem(), pending.getCount(), Integer::sum);
         }
      }
   }

   private static Item itemById(String id) {
      ResourceLocation key = ResourceLocation.tryParse(id);
      return key == null ? null : (Item)BuiltInRegistries.ITEM.getOptional(key).orElse(null);
   }

   private static final class Job {
      final ItemStack result;
      int progress;

      Job(ItemStack result, int progress) {
         this.result = result;
         this.progress = progress;
      }
   }

   private class MachineEnergy extends EnergyStorage {
      MachineEnergy(int capacity, int maxReceive) {
         super(capacity, maxReceive, 0);
      }

      void consume(int amount) {
         this.energy = Math.max(0, this.energy - amount);
      }

      public int receiveEnergy(int toReceive, boolean simulate) {
         int received = super.receiveEnergy(toReceive, simulate);
         if (received > 0 && !simulate) {
            OreSynthesizerBlockEntity.this.setChanged();
         }

         return received;
      }
   }
}
