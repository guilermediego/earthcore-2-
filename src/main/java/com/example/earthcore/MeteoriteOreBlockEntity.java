package com.example.earthcore;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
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
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.ArrayList;
import java.util.List;

public class MeteoriteOreBlockEntity extends BlockEntity implements UpgradeableMachine, MenuProvider {
    public static final int BASE_TICKS = 12000; // 10 minutos por unidade
    public static final int OUTPUT_SLOTS = 9;
    public static final int MAX_PARALLEL = 8;
    public static final int DATA_COUNT = 2;

    private final ItemStackHandler output = new ItemStackHandler(OUTPUT_SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    private final ItemStackHandler parallel = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.is(ModItems.PARALLEL_UPGRADE.get());
        }

        @Override
        public int getSlotLimit(int slot) {
            return MAX_PARALLEL;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    // Funis e tubos só extraem.
    private final IItemHandler automation = new IItemHandler() {
        @Override public int getSlots() { return OUTPUT_SLOTS; }
        @Override public ItemStack getStackInSlot(int slot) { return output.getStackInSlot(slot); }
        @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) { return stack; }
        @Override public ItemStack extractItem(int slot, int amount, boolean simulate) { return output.extractItem(slot, amount, simulate); }
        @Override public int getSlotLimit(int slot) { return output.getSlotLimit(slot); }
        @Override public boolean isItemValid(int slot, ItemStack stack) { return false; }
    };

    private final Upgrades upgrades = new Upgrades(this::setChanged);
    private final List<ItemStack> pending = new ArrayList<>(); // o que não coube na saída
    private int progress;

    private final ContainerData dataAccess = new ContainerData() {
        @Override public int get(int index) {
            return index == 0 ? progress : upgrades.scaleTicks(BASE_TICKS);
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public MeteoriteOreBlockEntity(BlockPos pos, BlockState state) {
        super(MeteoriteContent.BLOCK_ENTITY.get(), pos, state);
    }

    public IItemHandler getAutomationHandler() { return automation; }
    public ItemStackHandler getOutput() { return output; }
    public ItemStackHandler getParallel() { return parallel; }
    public ContainerData getDataAccess() { return dataAccess; }

    @Override
    public Upgrades getUpgrades() { return upgrades; }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.earthcore.meteorite_ore");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new MeteoriteOreMenu(id, inventory, this);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, MeteoriteOreBlockEntity be) {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        if (!be.pending.isEmpty()) {
            be.flushPending();
            return;
        }
        if (++be.progress >= be.upgrades.scaleTicks(BASE_TICKS)) {
            be.progress = 0;
            be.produce(server);
        }
        be.setChanged();
    }

    private void produce(ServerLevel level) {
        int units = 1 + parallel.getStackInSlot(0).getCount();
        for (int i = 0; i < units; i++) {
            ItemStack stack = roll(level);
            if (!stack.isEmpty()) {
                if (upgrades.rollExtra(level.random)) {
                    stack.grow(1);
                }
                pending.add(stack);
            }
        }
        flushPending();
    }

    private void flushPending() {
        List<ItemStack> remaining = new ArrayList<>();
        for (ItemStack stack : pending) {
            ItemStack rest = ItemHandlerHelper.insertItemStacked(output, stack, false);
            if (!rest.isEmpty()) {
                remaining.add(rest);
            }
        }
        pending.clear();
        pending.addAll(remaining);
        setChanged();
    }

    private ItemStack roll(ServerLevel level) {
        boolean ae2 = ModList.get().isLoaded("ae2");
        boolean scc = ModList.get().isLoaded("scc");
        if (ae2 && (!scc || level.random.nextBoolean())) {
            return item(level.random.nextBoolean() ? "ae2:sky_stone_block" : "ae2:certus_quartz_crystal");
        }
        return scc ? item("scc:star_shard") : ItemStack.EMPTY;
    }

    private static ItemStack item(String id) {
        return BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(id)).map(ItemStack::new).orElse(ItemStack.EMPTY);
    }

    public void dropContents(Level level, BlockPos pos) {
        for (int i = 0; i < output.getSlots(); i++) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), output.getStackInSlot(i));
        }
        for (ItemStack stack : pending) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
        }
        Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), parallel.getStackInSlot(0));
        upgrades.drop(level, pos);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Output", output.serializeNBT(registries));
        tag.put("Parallel", parallel.serializeNBT(registries));
        tag.putInt("Progress", progress);
        ListTag list = new ListTag();
        for (ItemStack stack : pending) {
            list.add(stack.save(registries));
        }
        tag.put("Pending", list);
        upgrades.save(tag, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        output.deserializeNBT(registries, tag.getCompound("Output"));
        parallel.deserializeNBT(registries, tag.getCompound("Parallel"));
        progress = tag.getInt("Progress");
        pending.clear();
        for (Tag entry : tag.getList("Pending", Tag.TAG_COMPOUND)) {
            ItemStack.parse(registries, entry).ifPresent(pending::add);
        }
        upgrades.load(tag, registries);
    }
}
