package com.example.earthcore;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

public class CoreGeneratorBlockEntity extends BlockEntity implements UpgradeableMachine, MenuProvider {
    public static final int BASE_INTERVAL = 200;  // ticks (10s) por fragmento
    public static final int DATA_COUNT = 5;

    private final ItemStackHandler inventory = new ItemStackHandler(1) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    // Visão de saída: funis podem extrair, ninguém consegue inserir.
    private final IItemHandler output = new IItemHandler() {
        @Override public int getSlots() { return 1; }
        @Override public ItemStack getStackInSlot(int slot) { return inventory.getStackInSlot(slot); }
        @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) { return stack; }
        @Override public ItemStack extractItem(int slot, int amount, boolean simulate) { return inventory.extractItem(slot, amount, simulate); }
        @Override public int getSlotLimit(int slot) { return inventory.getSlotLimit(slot); }
        @Override public boolean isItemValid(int slot, ItemStack stack) { return false; }
    };

    private final Upgrades upgrades = new Upgrades(this::setChanged);
    private int progress;

    private final ContainerData dataAccess = new ContainerData() {
        @Override public int get(int index) {
            return switch (index) {
                case 0 -> progress;
                case 1 -> upgrades.scaleTicks(BASE_INTERVAL);
                case 2 -> isFull() ? 1 : 0;
                case 3 -> upgrades.speed();
                case 4 -> upgrades.production();
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public CoreGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CORE_GENERATOR.get(), pos, state);
    }

    public IItemHandler getOutputHandler() { return output; }
    public ItemStackHandler getInventory() { return inventory; }
    public ContainerData getDataAccess() { return dataAccess; }

    @Override
    public Upgrades getUpgrades() { return upgrades; }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.earthcore.core_generator");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new CoreGeneratorMenu(id, inventory, this);
    }

    private boolean isFull() {
        return inventory.getStackInSlot(0).getCount() >= ModItems.CORE_SHARD.get().getDefaultMaxStackSize();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CoreGeneratorBlockEntity be) {
        if (be.isFull()) {
            return;
        }
        be.progress++;
        if (be.progress >= be.upgrades.scaleTicks(BASE_INTERVAL)) {
            be.progress = 0;
            int amount = be.upgrades.rollExtra(level.random) ? 2 : 1;
            int max = ModItems.CORE_SHARD.get().getDefaultMaxStackSize();
            ItemStack current = be.inventory.getStackInSlot(0);
            be.inventory.setStackInSlot(0, new ItemStack(ModItems.CORE_SHARD.get(), Math.min(max, current.getCount() + amount)));
        }
        be.setChanged();
    }

    public void dropContents(Level level, BlockPos pos) {
        Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), inventory.getStackInSlot(0));
        upgrades.drop(level, pos);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Inventory", inventory.serializeNBT(registries));
        tag.putInt("Progress", progress);
        upgrades.save(tag, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        inventory.deserializeNBT(registries, tag.getCompound("Inventory"));
        progress = tag.getInt("Progress");
        upgrades.load(tag, registries);
    }
}
