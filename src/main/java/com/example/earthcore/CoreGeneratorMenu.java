package com.example.earthcore;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class CoreGeneratorMenu extends AbstractContainerMenu {
    private static final int SLOT_SPEED = 1;
    private static final int SLOT_PRODUCTION = 2;
    private static final int PLAYER_START = 3;
    private static final int HOTBAR_START = 30;
    private static final int HOTBAR_END = 39;

    private final ContainerLevelAccess access;
    private final ContainerData data;

    // Cliente
    public CoreGeneratorMenu(int id, Inventory inventory, FriendlyByteBuf buf) {
        this(id, inventory,
                (CoreGeneratorBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()),
                new SimpleContainerData(CoreGeneratorBlockEntity.DATA_COUNT));
    }

    // Servidor
    public CoreGeneratorMenu(int id, Inventory inventory, CoreGeneratorBlockEntity be) {
        this(id, inventory, be, be.getDataAccess());
    }

    private CoreGeneratorMenu(int id, Inventory inventory, CoreGeneratorBlockEntity be, ContainerData data) {
        super(ModMenus.CORE_GENERATOR.get(), id);
        this.data = data;
        this.access = ContainerLevelAccess.create(be.getLevel(), be.getBlockPos());

        addSlot(new OutputSlot(be.getInventory(), 0, 122, 20));
        addSlot(new UpgradeSlot(be.getUpgrades().getSlots(), 0, 30, 44, 0));
        addSlot(new UpgradeSlot(be.getUpgrades().getSlots(), 1, 48, 44, 1));

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, 142));
        }
        addDataSlots(data);
    }

    public int getData(int index) {
        return data.get(index);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();

        if (index < PLAYER_START) {
            if (!moveItemStackTo(stack, PLAYER_START, HOTBAR_END, true)) {
                return ItemStack.EMPTY;
            }
        } else if (stack.is(ModItems.SPEED_UPGRADE.get())) {
            if (!moveItemStackTo(stack, SLOT_SPEED, SLOT_SPEED + 1, false)) {
                return ItemStack.EMPTY;
            }
        } else if (stack.is(ModItems.PRODUCTION_UPGRADE.get())) {
            if (!moveItemStackTo(stack, SLOT_PRODUCTION, SLOT_PRODUCTION + 1, false)) {
                return ItemStack.EMPTY;
            }
        } else if (index < HOTBAR_START) {
            if (!moveItemStackTo(stack, HOTBAR_START, HOTBAR_END, false)) {
                return ItemStack.EMPTY;
            }
        } else if (!moveItemStackTo(stack, PLAYER_START, HOTBAR_START, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == copy.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ModBlocks.CORE_GENERATOR.get());
    }
}
