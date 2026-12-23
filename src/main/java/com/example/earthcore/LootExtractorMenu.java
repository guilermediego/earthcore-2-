package com.example.earthcore;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;

import java.util.ArrayList;
import java.util.List;

public class LootExtractorMenu extends AbstractContainerMenu {
    private static final int SLOT_INPUT = 0;
    private static final int SLOT_SPEED = 1;
    private static final int SLOT_PRODUCTION = 2;
    private static final int PLAYER_START = 12;
    private static final int HOTBAR_START = 39;
    private static final int HOTBAR_END = 48;

    private final LootExtractorBlockEntity be;
    private final ContainerLevelAccess access;
    private final ContainerData data;
    private final List<String> structureIds;

    // Cliente: lê a posição e a lista de estruturas enviadas pelo servidor ao abrir.
    public LootExtractorMenu(int id, Inventory inventory, FriendlyByteBuf buf) {
        this(id, inventory,
                (LootExtractorBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()),
                new SimpleContainerData(LootExtractorBlockEntity.DATA_COUNT),
                readIds(buf));
    }

    // Servidor
    public LootExtractorMenu(int id, Inventory inventory, LootExtractorBlockEntity be) {
        this(id, inventory, be, be.getDataAccess(), be.structureIds());
    }

    private LootExtractorMenu(int id, Inventory inventory, LootExtractorBlockEntity be, ContainerData data, List<String> ids) {
        super(ModMenus.LOOT_EXTRACTOR.get(), id);
        this.be = be;
        this.data = data;
        this.structureIds = ids;
        this.access = ContainerLevelAccess.create(be.getLevel(), be.getBlockPos());

        addSlot(new SlotItemHandler(be.getInput(), 0, 8, 32));
        addSlot(new UpgradeSlot(be.getUpgrades().getSlots(), 0, 8, 52, 0));
        addSlot(new UpgradeSlot(be.getUpgrades().getSlots(), 1, 26, 52, 1));
        for (int i = 0; i < 9; i++) {
            addSlot(new OutputSlot(be.getOutput(), i, 116 + (i % 3) * 18, 32 + (i / 3) * 18));
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 114 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, 172));
        }
        addDataSlots(data);
    }

    private static List<String> readIds(FriendlyByteBuf buf) {
        int count = buf.readVarInt();
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            ids.add(buf.readUtf());
        }
        return ids;
    }

    public int getData(int index) {
        return data.get(index);
    }

    // Blocos já entregues / necessários da estrutura escolhida (32 bits enviados em duas partes de 16).
    public int getDelivered() {
        return ((data.get(6) & 0xFFFF) << 16) | (data.get(5) & 0xFFFF);
    }

    public int getRequired() {
        return ((data.get(8) & 0xFFFF) << 16) | (data.get(7) & 0xFFFF);
    }

    public Component structureName() {
        int index = data.get(3);
        if (index < 0 || index >= structureIds.size()) {
            return Component.translatable("gui.earthcore.loot.no_structure");
        }
        String id = structureIds.get(index);
        String path = id.substring(id.indexOf(':') + 1).replace('/', '.');
        return Component.translatableWithFallback("gui.earthcore.structure." + path, id);
    }

    public ItemStack rowStack(int row) {
        int id = data.get(9 + row * 3);
        return id <= 0 ? ItemStack.EMPTY : new ItemStack(BuiltInRegistries.ITEM.byId(id));
    }

    public int rowRemaining(int row) {
        return ((data.get(11 + row * 3) & 0xFFFF) << 16) | (data.get(10 + row * 3) & 0xFFFF);
    }

    // Botões da tela: 0 = estrutura anterior, 1 = próxima.
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == 0 || id == 1) {
            be.cycleStructure(id == 0 ? -1 : 1);
            return true;
        }
        return false;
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
        } else if (stack.getItem() instanceof BlockItem) {
            if (!moveItemStackTo(stack, SLOT_INPUT, SLOT_INPUT + 1, false)) {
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
        return stillValid(access, player, ModBlocks.LOOT_EXTRACTOR.get());
    }
}
