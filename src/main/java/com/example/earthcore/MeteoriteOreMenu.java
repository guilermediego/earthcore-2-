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

public class MeteoriteOreMenu extends AbstractContainerMenu {
    private static final int SLOT_SPEED = 9;
    private static final int SLOT_PRODUCTION = 10;
    private static final int SLOT_PARALLEL = 11;
    private static final int PLAYER_START = 12;
    private static final int PLAYER_END = 48;

    private final ContainerLevelAccess access;
    private final ContainerData data;

    // Cliente
    public MeteoriteOreMenu(int id, Inventory inventory, FriendlyByteBuf buf) {
        this(id, inventory,
                (MeteoriteOreBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()),
                new SimpleContainerData(MeteoriteOreBlockEntity.DATA_COUNT));
    }

    // Servidor
    public MeteoriteOreMenu(int id, Inventory inventory, MeteoriteOreBlockEntity be) {
        this(id, inventory, be, be.getDataAccess());
    }

    private MeteoriteOreMenu(int id, Inventory inventory, MeteoriteOreBlockEntity be, ContainerData data) {
        super(MeteoriteContent.MENU.get(), id);
        this.data = data;
        this.access = ContainerLevelAccess.create(be.getLevel(), be.getBlockPos());

        for (int i = 0; i < MeteoriteOreBlockEntity.OUTPUT_SLOTS; i++) {
            addSlot(new OutputSlot(be.getOutput(), i, 114 + (i % 3) * 18, 18 + (i / 3) * 18));
        }
        addSlot(new UpgradeSlot(be.getUpgrades().getSlots(), 0, 26, 50, 0));
        addSlot(new UpgradeSlot(be.getUpgrades().getSlots(), 1, 44, 50, 1));
        addSlot(new UpgradeSlot(be.getParallel(), 0, 62, 50, 2));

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
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();

        if (index < PLAYER_START) {
            if (!moveItemStackTo(stack, PLAYER_START, PLAYER_END, true)) {
                return ItemStack.EMPTY;
            }
        } else {
            int target = stack.is(ModItems.SPEED_UPGRADE.get()) ? SLOT_SPEED
                    : stack.is(ModItems.PRODUCTION_UPGRADE.get()) ? SLOT_PRODUCTION
                    : stack.is(ModItems.PARALLEL_UPGRADE.get()) ? SLOT_PARALLEL : -1;
            if (target < 0 || !moveItemStackTo(stack, target, target + 1, false)) {
                return ItemStack.EMPTY;
            }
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
        return stillValid(access, player, MeteoriteContent.BLOCK.get());
    }
}
