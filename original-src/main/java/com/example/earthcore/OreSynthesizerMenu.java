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
import net.neoforged.neoforge.items.SlotItemHandler;

public class OreSynthesizerMenu extends AbstractContainerMenu {
    private static final int SLOT_INPUT = 0;
    private static final int SLOT_ABRASIVE = 1;
    private static final int SLOT_SPEED = 2;
    private static final int SLOT_PRODUCTION = 3;
    private static final int PLAYER_START = 13;
    private static final int HOTBAR_START = 40;
    private static final int HOTBAR_END = 49;

    private final ContainerLevelAccess access;
    private final ContainerData data;

    // Cliente
    public OreSynthesizerMenu(int id, Inventory inventory, FriendlyByteBuf buf) {
        this(id, inventory,
                (OreSynthesizerBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()),
                new SimpleContainerData(OreSynthesizerBlockEntity.DATA_COUNT));
    }

    // Servidor
    public OreSynthesizerMenu(int id, Inventory inventory, OreSynthesizerBlockEntity be) {
        this(id, inventory, be, be.getDataAccess());
    }

    private OreSynthesizerMenu(int id, Inventory inventory, OreSynthesizerBlockEntity be, ContainerData data) {
        super(ModMenus.ORE_SYNTHESIZER.get(), id);
        this.data = data;
        this.access = ContainerLevelAccess.create(be.getLevel(), be.getBlockPos());

        addSlot(new SlotItemHandler(be.getInput(), 0, 46, 24));
        addSlot(new SlotItemHandler(be.getAbrasive(), 0, 46, 48));
        addSlot(new UpgradeSlot(be.getUpgrades().getSlots(), 0, 66, 50, 0));
        addSlot(new UpgradeSlot(be.getUpgrades().getSlots(), 1, 84, 50, 1));
        for (int i = 0; i < 9; i++) {
            addSlot(new OutputSlot(be.getOutput(), i, 104 + (i % 3) * 18, 18 + (i / 3) * 18));
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 102 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, 160));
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
        } else if (stack.is(ModItems.CORE_SHARD.get())) {
            if (!moveItemStackTo(stack, SLOT_INPUT, SLOT_INPUT + 1, false)) {
                return ItemStack.EMPTY;
            }
        } else if (stack.is(ModItems.ABRASIVE.get())) {
            if (!moveItemStackTo(stack, SLOT_ABRASIVE, SLOT_ABRASIVE + 1, false)) {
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
        return stillValid(access, player, ModBlocks.ORE_SYNTHESIZER.get());
    }
}
