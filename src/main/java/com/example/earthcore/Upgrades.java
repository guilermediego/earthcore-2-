package com.example.earthcore;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.ItemStackHandler;

// Dois slots de upgrade: 0 = velocidade, 1 = produção. O nível é a quantidade de itens no slot (máx. 4).
public class Upgrades {
    public static final int MAX_LEVEL = 4;
    private static final float EXTRA_CHANCE_PER_LEVEL = 0.25f;

    private final ItemStackHandler slots;

    public Upgrades(Runnable onChange) {
        this.slots = new ItemStackHandler(2) {
            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return slot == 0 ? stack.is(ModItems.SPEED_UPGRADE.get()) : stack.is(ModItems.PRODUCTION_UPGRADE.get());
            }

            @Override
            public int getSlotLimit(int slot) {
                return MAX_LEVEL;
            }

            @Override
            protected void onContentsChanged(int slot) {
                onChange.run();
            }
        };
    }

    public ItemStackHandler getSlots() {
        return slots;
    }

    public int speed() {
        return slots.getStackInSlot(0).getCount();
    }

    public int production() {
        return slots.getStackInSlot(1).getCount();
    }

    // Cada nível de velocidade corta 20% do tempo base (nível 4 = 5x mais rápido).
    public int scaleTicks(int base) {
        return Math.max(10, base * (MAX_LEVEL + 1 - speed()) / (MAX_LEVEL + 1));
    }

    // Cada nível de produção dá +25% de chance de um item extra (nível 4 = sempre dobra).
    public boolean rollExtra(RandomSource random) {
        int level = production();
        return level > 0 && random.nextFloat() < EXTRA_CHANCE_PER_LEVEL * level;
    }

    public void drop(Level level, BlockPos pos) {
        for (int i = 0; i < slots.getSlots(); i++) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), slots.getStackInSlot(i));
        }
    }

    public void save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put("UpgradeSlots", slots.serializeNBT(registries));
    }

    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        slots.deserializeNBT(registries, tag.getCompound("UpgradeSlots"));
    }
}
