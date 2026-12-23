package com.example.earthcore;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

public class CoreRefineryBlockEntity extends BlockEntity implements UpgradeableMachine, MenuProvider {
   public static final int ENERGY_CAPACITY = 32000;
   public static final int TANK_CAPACITY = 8000;
   public static final int OUTPUT_SLOTS = 4;
   private static final int ENERGY_RECEIVE = 2000;
   public static final int DATA_COUNT = 8;
   public static final int STATUS_NO_RECIPE = 0;
   public static final int STATUS_WORKING = 1;
   public static final int STATUS_NO_ENERGY = 2;
   public static final int STATUS_NO_WATER = 3;
   public static final int STATUS_NO_ALLOY = 4;
   public static final int STATUS_OUTPUT_FULL = 5;
   public static final int STATUS_NO_INGREDIENT = 6;
   private final ItemStackHandler input = new ItemStackHandler(1) {
      protected void onContentsChanged(int slot) {
         CoreRefineryBlockEntity.this.setChanged();
      }

      public boolean isItemValid(int slot, ItemStack stack) {
         return CoreRefineryBlockEntity.this.isRecipeIngredient(stack);
      }
   };
   private final ItemStackHandler output = new ItemStackHandler(4) {
      protected void onContentsChanged(int slot) {
         CoreRefineryBlockEntity.this.setChanged();
      }
   };
   private final FluidTank alloyTank = new FluidTank(8000, fluid -> fluid.getFluid().isSame((Fluid)ModFluids.IRON_NICKEL_ALLOY.get())) {
      protected void onContentsChanged() {
         CoreRefineryBlockEntity.this.setChanged();
      }
   };
   private final FluidTank waterTank = new FluidTank(8000, fluid -> fluid.is(Fluids.WATER)) {
      protected void onContentsChanged() {
         CoreRefineryBlockEntity.this.setChanged();
      }
   };
   private final IFluidHandler fluidHandler = new IFluidHandler() {
      public int getTanks() {
         return 2;
      }

      public FluidStack getFluidInTank(int tank) {
         return CoreRefineryBlockEntity.this.tankAt(tank).getFluid();
      }

      public int getTankCapacity(int tank) {
         return 8000;
      }

      public boolean isFluidValid(int tank, FluidStack stack) {
         return CoreRefineryBlockEntity.this.tankAt(tank).isFluidValid(stack);
      }

      public int fill(FluidStack resource, FluidAction action) {
         if (CoreRefineryBlockEntity.this.alloyTank.isFluidValid(resource)) {
            return CoreRefineryBlockEntity.this.alloyTank.fill(resource, action);
         } else {
            return CoreRefineryBlockEntity.this.waterTank.isFluidValid(resource) ? CoreRefineryBlockEntity.this.waterTank.fill(resource, action) : 0;
         }
      }

      public FluidStack drain(FluidStack resource, FluidAction action) {
         return FluidStack.EMPTY;
      }

      public FluidStack drain(int maxDrain, FluidAction action) {
         return FluidStack.EMPTY;
      }
   };
   private final CoreRefineryBlockEntity.MachineEnergy energy = new CoreRefineryBlockEntity.MachineEnergy(32000, 2000);
   private final IItemHandler automation = new IItemHandler() {
      public int getSlots() {
         return 5;
      }

      public ItemStack getStackInSlot(int slot) {
         return slot == 0 ? CoreRefineryBlockEntity.this.input.getStackInSlot(0) : CoreRefineryBlockEntity.this.output.getStackInSlot(slot - 1);
      }

      public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
         return slot == 0 ? CoreRefineryBlockEntity.this.input.insertItem(0, stack, simulate) : stack;
      }

      public ItemStack extractItem(int slot, int amount, boolean simulate) {
         return slot == 0 ? ItemStack.EMPTY : CoreRefineryBlockEntity.this.output.extractItem(slot - 1, amount, simulate);
      }

      public int getSlotLimit(int slot) {
         return slot == 0 ? CoreRefineryBlockEntity.this.input.getSlotLimit(0) : CoreRefineryBlockEntity.this.output.getSlotLimit(slot - 1);
      }

      public boolean isItemValid(int slot, ItemStack stack) {
         return slot == 0 && CoreRefineryBlockEntity.this.input.isItemValid(0, stack);
      }
   };
   private final Upgrades upgrades = new Upgrades(this::setChanged);
   private CoreRefineryRecipe.Mode mode = CoreRefineryRecipe.Mode.IRON_NICKEL;
   private int progress;
   private int status = 6;
   private ResourceLocation currentRecipe;
   private int currentTicks;
   private int currentEnergy;
   private final ContainerData dataAccess = new ContainerData() {
      public int get(int index) {
         return switch (index) {
            case 0 -> CoreRefineryBlockEntity.this.progress;
            case 1 -> CoreRefineryBlockEntity.this.currentTicks;
            case 2 -> CoreRefineryBlockEntity.this.energy.getEnergyStored();
            case 3 -> CoreRefineryBlockEntity.this.alloyTank.getFluidAmount();
            case 4 -> CoreRefineryBlockEntity.this.waterTank.getFluidAmount();
            case 5 -> CoreRefineryBlockEntity.this.mode.ordinal();
            case 6 -> CoreRefineryBlockEntity.this.status;
            case 7 -> CoreRefineryBlockEntity.this.currentEnergy;
            default -> 0;
         };
      }

      public void set(int index, int value) {
      }

      public int getCount() {
         return 8;
      }
   };

   public CoreRefineryBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ModBlockEntities.CORE_REFINERY.get(), pos, state);
   }

   public IItemHandler getAutomationHandler() {
      return this.automation;
   }

   public IEnergyStorage getEnergy() {
      return this.energy;
   }

   public IFluidHandler getFluidHandler() {
      return this.fluidHandler;
   }

   public ItemStackHandler getInput() {
      return this.input;
   }

   public ItemStackHandler getOutput() {
      return this.output;
   }

   public ContainerData getDataAccess() {
      return this.dataAccess;
   }

   public CoreRefineryRecipe.Mode getMode() {
      return this.mode;
   }

   @Override
   public Upgrades getUpgrades() {
      return this.upgrades;
   }

   public Component getDisplayName() {
      return Component.translatable("block.earthcore.core_refinery");
   }

   public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
      return new CoreRefineryMenu(id, inventory, this);
   }

   private FluidTank tankAt(int tank) {
      return tank == 0 ? this.alloyTank : this.waterTank;
   }

   public void toggleMode() {
      this.mode = this.mode.next();
      this.progress = 0;
      this.currentRecipe = null;
      this.setChanged();
   }

   private boolean isRecipeIngredient(ItemStack stack) {
      if (this.level == null) {
         return true;
      } else {
         for (RecipeHolder<CoreRefineryRecipe> holder : this.level.getRecipeManager().getAllRecipesFor(ModRecipes.CORE_REFINERY_TYPE.get())) {
            if (((CoreRefineryRecipe)holder.value()).ingredient().test(stack)) {
               return true;
            }
         }

         return false;
      }
   }

   private Optional<RecipeHolder<CoreRefineryRecipe>> findRecipe(Level level) {
      SingleRecipeInput recipeInput = new SingleRecipeInput(this.input.getStackInSlot(0));

      for (RecipeHolder<CoreRefineryRecipe> holder : level.getRecipeManager().getAllRecipesFor(ModRecipes.CORE_REFINERY_TYPE.get())) {
         if (((CoreRefineryRecipe)holder.value()).mode() == this.mode && ((CoreRefineryRecipe)holder.value()).matches(recipeInput, level)) {
            return Optional.of(holder);
         }
      }

      return Optional.empty();
   }

   private boolean hasSpaceFor(CoreRefineryRecipe recipe) {
      ItemStackHandler copy = new ItemStackHandler(4);

      for (int i = 0; i < 4; i++) {
         copy.setStackInSlot(i, this.output.getStackInSlot(i).copy());
      }

      int extra = this.upgrades.production() > 0 ? 1 : 0;

      for (ItemStack result : recipe.results()) {
         ItemStack rest = result.copyWithCount(result.getCount() + extra);

         for (int i = 0; i < 4 && !rest.isEmpty(); i++) {
            rest = copy.insertItem(i, rest, false);
         }

         if (!rest.isEmpty()) {
            return false;
         }
      }

      return true;
   }

   public static void serverTick(Level level, BlockPos pos, BlockState state, CoreRefineryBlockEntity be) {
      if (!level.isClientSide) {
         Optional<RecipeHolder<CoreRefineryRecipe>> found = be.findRecipe(level);
         if (found.isEmpty()) {
            be.status = be.input.getStackInSlot(0).isEmpty() ? 6 : 0;
         } else {
            RecipeHolder<CoreRefineryRecipe> holder = found.get();
            CoreRefineryRecipe recipe = (CoreRefineryRecipe)holder.value();
            if (!holder.id().equals(be.currentRecipe)) {
               be.currentRecipe = holder.id();
               be.progress = 0;
            }

            be.currentTicks = be.upgrades.scaleTicks(recipe.time());
            be.currentEnergy = recipe.energyPerTick() * (1 + be.upgrades.speed());
            if (be.alloyTank.getFluidAmount() < recipe.alloy()) {
               be.status = 4;
            } else if (be.waterTank.getFluidAmount() < recipe.water()) {
               be.status = 3;
            } else if (!be.hasSpaceFor(recipe)) {
               be.status = 5;
            } else if (be.energy.getEnergyStored() < be.currentEnergy) {
               be.status = 2;
            } else {
               be.status = 1;
               be.energy.consume(be.currentEnergy);
               be.progress++;
               be.setChanged();
               if (be.progress >= be.currentTicks) {
                  be.progress = 0;
                  be.craft(level, recipe);
               }
            }
         }
      }
   }

   private void craft(Level level, CoreRefineryRecipe recipe) {
      this.alloyTank.drain(recipe.alloy(), FluidAction.EXECUTE);
      this.waterTank.drain(recipe.water(), FluidAction.EXECUTE);
      this.input.extractItem(0, recipe.ingredientCount(), false);

      for (ItemStack result : recipe.results()) {
         ItemStack stack = result.copy();
         if (this.upgrades.rollExtra(level.random)) {
            stack.grow(1);
         }

         for (int i = 0; i < 4 && !stack.isEmpty(); i++) {
            stack = this.output.insertItem(i, stack, false);
         }

         if (!stack.isEmpty()) {
            Containers.dropItemStack(level, this.worldPosition.getX(), this.worldPosition.getY() + 1, this.worldPosition.getZ(), stack);
         }
      }

      this.setChanged();
   }

   public void dropContents(Level level, BlockPos pos) {
      List<ItemStack> drops = new ArrayList<>();
      drops.add(this.input.getStackInSlot(0));

      for (int i = 0; i < 4; i++) {
         drops.add(this.output.getStackInSlot(i));
      }

      for (ItemStack stack : drops) {
         Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
      }

      this.upgrades.drop(level, pos);
   }

   protected void saveAdditional(CompoundTag tag, Provider registries) {
      super.saveAdditional(tag, registries);
      tag.put("Input", this.input.serializeNBT(registries));
      tag.put("Output", this.output.serializeNBT(registries));
      tag.put("Alloy", this.alloyTank.writeToNBT(registries, new CompoundTag()));
      tag.put("Water", this.waterTank.writeToNBT(registries, new CompoundTag()));
      tag.put("Energy", this.energy.serializeNBT(registries));
      tag.putInt("Progress", this.progress);
      tag.putString("Mode", this.mode.getSerializedName());
      if (this.currentRecipe != null) {
         tag.putString("Recipe", this.currentRecipe.toString());
      }

      this.upgrades.save(tag, registries);
   }

   protected void loadAdditional(CompoundTag tag, Provider registries) {
      super.loadAdditional(tag, registries);
      this.input.deserializeNBT(registries, tag.getCompound("Input"));
      this.output.deserializeNBT(registries, tag.getCompound("Output"));
      this.alloyTank.readFromNBT(registries, tag.getCompound("Alloy"));
      this.waterTank.readFromNBT(registries, tag.getCompound("Water"));
      if (tag.contains("Energy")) {
         this.energy.deserializeNBT(registries, tag.get("Energy"));
      }

      this.progress = tag.getInt("Progress");
      this.mode = CoreRefineryRecipe.Mode.byName(tag.getString("Mode"));
      this.currentRecipe = tag.contains("Recipe") ? ResourceLocation.tryParse(tag.getString("Recipe")) : null;
      this.upgrades.load(tag, registries);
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
            CoreRefineryBlockEntity.this.setChanged();
         }

         return received;
      }
   }
}
