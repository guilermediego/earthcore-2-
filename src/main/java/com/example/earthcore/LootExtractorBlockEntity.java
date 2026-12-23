package com.example.earthcore;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

// Extrai loot de baús de estrutura sem abri-los.
//  Modo baú:    sobre um baú ainda fechado, sorteia 1 item a cada 1 minuto da tabela do baú.
//  Modo estrutura: sem baú, o jogador escolhe uma estrutura e entrega, uma única vez, os blocos dela
//                  (estruturas muito grandes pedem só 9%). Depois de ativada, a cada 2 minutos
//                  tem 50% de chance de gerar o loot do baú inteiro daquela estrutura.
public class LootExtractorBlockEntity extends BlockEntity implements UpgradeableMachine, MenuProvider {
    public static final int CHEST_TICKS = 1200;      // 1 minuto
    public static final int GENERATE_TICKS = 2400;   // 2 minutos
    public static final float SUCCESS_CHANCE = 0.5f;
    private static final int ROLL_ATTEMPTS = 5;
    private static final float GOLDEN_APPLE_CHANCE = 0.1F; // só 10% das maçãs douradas sorteadas são mantidas

    public static final int ROWS = 6;                // blocos faltantes mostrados na interface
    public static final int DATA_COUNT = 9 + ROWS * 3;

    public static final int STATUS_IDLE = 0;
    public static final int STATUS_CHEST = 1;
    public static final int STATUS_GENERATING = 2;
    public static final int STATUS_FULL = 3;
    public static final int STATUS_ACTIVATING = 4;

    private static final int MODE_NONE = 0;
    private static final int MODE_CHEST = 1;
    private static final int MODE_GENERATE = 2;

    private final ItemStackHandler input = new ItemStackHandler(1) {
        @Override protected void onContentsChanged(int slot) { setChanged(); }
        @Override public boolean isItemValid(int slot, ItemStack stack) { return stack.getItem() instanceof BlockItem; }
    };

    private final ItemStackHandler output = new ItemStackHandler(9) {
        @Override protected void onContentsChanged(int slot) { setChanged(); }
    };

    // Funis: slot 0 = blocos (insere), 1-9 = saída (extrai).
    private final IItemHandler automation = new IItemHandler() {
        @Override public int getSlots() { return 10; }
        @Override public ItemStack getStackInSlot(int slot) {
            return slot == 0 ? input.getStackInSlot(0) : output.getStackInSlot(slot - 1);
        }
        @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return slot == 0 ? input.insertItem(0, stack, simulate) : stack;
        }
        @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot == 0 ? ItemStack.EMPTY : output.extractItem(slot - 1, amount, simulate);
        }
        @Override public int getSlotLimit(int slot) {
            return slot == 0 ? input.getSlotLimit(0) : output.getSlotLimit(slot - 1);
        }
        @Override public boolean isItemValid(int slot, ItemStack stack) {
            return slot == 0 && input.isItemValid(0, stack);
        }
    };

    private final Upgrades upgrades = new Upgrades(this::setChanged);

    private int progress;
    private int mode = MODE_NONE;
    private int status = STATUS_IDLE;

    private String selected = "";                                        // id da estrutura escolhida
    private final Map<String, Map<String, Integer>> delivered = new HashMap<>(); // estrutura -> item -> entregues
    private final Set<String> activated = new HashSet<>();               // estruturas já desbloqueadas
    private final List<ItemStack> pending = new ArrayList<>();           // loot esperando espaço na saída

    // Dados enviados para a interface (calculados só quando algo muda).
    private final int[] rows = new int[ROWS * 3];
    private int deliveredTotal;
    private int requiredTotal;
    private int selectedIndex;
    private boolean selectedActivated;
    private boolean dirty = true;

    private final ContainerData dataAccess = new ContainerData() {
        @Override public int get(int index) {
            return switch (index) {
                case 0 -> progress;
                case 1 -> maxTicks();
                case 2 -> status;
                case 3 -> selectedIndex;
                case 4 -> selectedActivated ? 1 : 0;
                case 5 -> deliveredTotal & 0xFFFF;   // o menu só sincroniza 16 bits por valor
                case 6 -> deliveredTotal >>> 16;
                case 7 -> requiredTotal & 0xFFFF;
                case 8 -> requiredTotal >>> 16;
                default -> {
                    int r = index - 9;
                    yield r >= 0 && r < rows.length ? rows[r] : 0;
                }
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public LootExtractorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.LOOT_EXTRACTOR.get(), pos, state);
    }

    public IItemHandler getAutomationHandler() { return automation; }
    public ItemStackHandler getInput() { return input; }
    public ItemStackHandler getOutput() { return output; }
    public ContainerData getDataAccess() { return dataAccess; }

    @Override
    public Upgrades getUpgrades() { return upgrades; }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.earthcore.loot_extractor");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new LootExtractorMenu(id, inventory, this);
    }

    // Lista de estruturas disponíveis (enviada ao cliente ao abrir a interface, para mostrar os nomes).
    public List<String> structureIds() {
        List<String> ids = new ArrayList<>();
        if (level instanceof ServerLevel server) {
            for (StructureSources.Source source : StructureSources.get(server.getServer())) {
                ids.add(source.id().toString());
            }
        }
        return ids;
    }

    // Botões < > da interface.
    public void cycleStructure(int delta) {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        List<StructureSources.Source> list = StructureSources.get(server.getServer());
        if (list.isEmpty()) {
            return;
        }
        int index = 0;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id().toString().equals(selected)) {
                index = i;
            }
        }
        selected = list.get(Math.floorMod(index + delta, list.size())).id().toString();
        progress = 0;
        dirty = true;
        setChanged();
    }

    private int maxTicks() {
        return upgrades.scaleTicks(mode == MODE_GENERATE ? GENERATE_TICKS : CHEST_TICKS);
    }

    private static String key(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).toString();
    }

    private StructureSources.Source selectedSource(List<StructureSources.Source> list) {
        if (list.isEmpty()) {
            return null;
        }
        for (StructureSources.Source source : list) {
            if (source.id().toString().equals(selected)) {
                return source;
            }
        }
        selected = list.get(0).id().toString();
        dirty = true;
        return list.get(0);
    }

    // Recalcula o que a interface mostra: totais e os blocos que mais faltam.
    private void refresh(ServerLevel server) {
        List<StructureSources.Source> list = StructureSources.get(server.getServer());
        StructureSources.Source source = selectedSource(list);
        Arrays.fill(rows, 0);
        deliveredTotal = 0;
        requiredTotal = 0;
        selectedIndex = 0;
        selectedActivated = false;
        dirty = false;
        if (source == null) {
            return;
        }
        selectedIndex = list.indexOf(source);
        String id = source.id().toString();
        selectedActivated = activated.contains(id);
        Map<String, Integer> got = delivered.getOrDefault(id, Map.of());

        List<Map.Entry<Item, Integer>> missing = new ArrayList<>();
        for (Map.Entry<Item, Integer> need : source.needs().entrySet()) {
            int required = need.getValue();
            int have = selectedActivated ? required : Math.min(required, got.getOrDefault(key(need.getKey()), 0));
            requiredTotal += required;
            deliveredTotal += have;
            if (required - have > 0) {
                missing.add(Map.entry(need.getKey(), required - have));
            }
        }
        missing.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));
        for (int i = 0; i < Math.min(ROWS, missing.size()); i++) {
            int remaining = missing.get(i).getValue();
            rows[i * 3] = BuiltInRegistries.ITEM.getId(missing.get(i).getKey());
            rows[i * 3 + 1] = remaining & 0xFFFF;
            rows[i * 3 + 2] = remaining >>> 16;
        }
    }

    // Absorve do slot os blocos que a estrutura escolhida ainda precisa.
    private void absorb(StructureSources.Source source) {
        ItemStack in = input.getStackInSlot(0);
        if (in.isEmpty()) {
            return;
        }
        String id = source.id().toString();
        Map<String, Integer> got = delivered.computeIfAbsent(id, k -> new HashMap<>());
        int need = source.needs().getOrDefault(in.getItem(), 0);
        int have = got.getOrDefault(key(in.getItem()), 0);
        int take = Math.min(in.getCount(), need - have);
        if (take <= 0) {
            return; // bloco que a estrutura não pede (ou já completo): fica no slot
        }
        String itemKey = key(in.getItem());
        input.extractItem(0, take, false);
        got.put(itemKey, have + take);
        boolean complete = true;
        for (Map.Entry<Item, Integer> entry : source.needs().entrySet()) {
            if (got.getOrDefault(key(entry.getKey()), 0) < entry.getValue()) {
                complete = false;
                break;
            }
        }
        if (complete) {
            activated.add(id);
        }
        dirty = true;
        setChanged();
    }

    // Tabela de loot do baú logo abaixo, se ele ainda não foi aberto.
    private ResourceKey<LootTable> chestTableBelow(Level level) {
        if (level.getBlockEntity(worldPosition.below()) instanceof RandomizableContainer container) {
            return container.getLootTable();
        }
        return null;
    }

    private boolean hasEmptyOutputSlot() {
        for (int i = 0; i < output.getSlots(); i++) {
            if (output.getStackInSlot(i).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private LootParams chestParams(ServerLevel level) {
        return new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(worldPosition))
                .create(LootContextParamSets.CHEST);
    }

    private static boolean isBlocked(ItemStack stack) {
        Item item = stack.getItem();
        return stack.is(Tags.Items.TOOLS) || stack.is(Tags.Items.ARMORS)
                || item instanceof TieredItem || item instanceof ArmorItem // ArmorItem inclui armaduras de cavalo
                || stack.has(DataComponents.JUKEBOX_PLAYABLE)
                || stack.is(Items.ENCHANTED_BOOK);
    }

    private static boolean isGoldenApple(ItemStack stack) {
        return stack.is(Items.GOLDEN_APPLE) || stack.is(Items.ENCHANTED_GOLDEN_APPLE);
    }

    private static boolean allowLoot(ServerLevel level, ItemStack stack) {
        return !stack.isEmpty() && !isBlocked(stack)
                && (!isGoldenApple(stack) || level.random.nextFloat() < GOLDEN_APPLE_CHANCE);
    }

    // Sorteia a tabela e escolhe 1 item entre os que saíram.
    private ItemStack rollOne(ServerLevel level, ResourceKey<LootTable> key) {
        LootTable table = level.getServer().reloadableRegistries().getLootTable(key);
        LootParams params = chestParams(level);
        for (int i = 0; i < ROLL_ATTEMPTS; i++) {
            List<ItemStack> items = new ArrayList<>();
            for (ItemStack stack : table.getRandomItems(params)) {
                if (allowLoot(level, stack)) {
                    items.add(stack);
                }
            }
            if (!items.isEmpty()) {
                return items.get(level.random.nextInt(items.size())).copy();
            }
        }
        return ItemStack.EMPTY;
    }

    // Sorteia o baú inteiro.
    private List<ItemStack> rollAll(ServerLevel level, ResourceKey<LootTable> key) {
        LootTable table = level.getServer().reloadableRegistries().getLootTable(key);
        List<ItemStack> result = new ArrayList<>();
        for (ItemStack stack : table.getRandomItems(chestParams(level))) {
            if (allowLoot(level, stack)) {
                result.add(stack.copy());
            }
        }
        return result;
    }

    private void deliver(ServerLevel level, ItemStack loot) {
        if (!isGoldenApple(loot) && upgrades.rollExtra(level.random) && loot.getCount() < loot.getMaxStackSize()) {
            loot.grow(1);
        }
        ItemHandlerHelper.insertItemStacked(output, loot, false);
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

    public static void serverTick(Level level, BlockPos pos, BlockState state, LootExtractorBlockEntity be) {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        if (be.dirty) {
            be.refresh(server);
        }

        // Loot que não coube na saída tem prioridade.
        if (!be.pending.isEmpty()) {
            be.flushPending();
            if (!be.pending.isEmpty()) {
                be.status = STATUS_FULL;
                return;
            }
        }

        ResourceKey<LootTable> table = be.chestTableBelow(level);
        int mode;
        if (table != null) {
            mode = MODE_CHEST;
        } else {
            StructureSources.Source source = be.selectedSource(StructureSources.get(server.getServer()));
            if (source == null) {
                be.mode = MODE_NONE;
                be.progress = 0;
                be.status = STATUS_IDLE;
                return;
            }
            if (!be.activated.contains(source.id().toString())) {
                be.absorb(source);
                be.mode = MODE_NONE;
                be.progress = 0;
                be.status = STATUS_ACTIVATING;
                return;
            }
            table = source.lootTable();
            mode = MODE_GENERATE;
        }

        if (mode != be.mode) {
            be.mode = mode;
            be.progress = 0;
        }
        if (mode == MODE_CHEST && !be.hasEmptyOutputSlot()) {
            be.status = STATUS_FULL;
            return;
        }
        be.status = mode == MODE_CHEST ? STATUS_CHEST : STATUS_GENERATING;

        be.progress++;
        be.setChanged();
        if (be.progress < be.maxTicks()) {
            return;
        }
        be.progress = 0;

        if (mode == MODE_CHEST) {
            ItemStack loot = be.rollOne(server, table);
            if (!loot.isEmpty()) {
                be.deliver(server, loot);
            }
        } else if (level.random.nextFloat() < SUCCESS_CHANCE) {
            // Estrutura já desbloqueada: 50% de chance de gerar o loot do baú inteiro.
            be.pending.addAll(be.rollAll(server, table));
            if (be.upgrades.rollExtra(level.random)) {
                be.pending.addAll(be.rollAll(server, table)); // upgrade de produção: chance de um segundo baú
            }
            be.flushPending();
        }
    }

    public void dropContents(Level level, BlockPos pos) {
        Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), input.getStackInSlot(0));
        for (int i = 0; i < output.getSlots(); i++) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), output.getStackInSlot(i));
        }
        for (ItemStack stack : pending) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
        }
        upgrades.drop(level, pos);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Input", input.serializeNBT(registries));
        tag.put("Output", output.serializeNBT(registries));
        tag.putInt("Progress", progress);
        tag.putString("Selected", selected);

        CompoundTag deliveredTag = new CompoundTag();
        for (Map.Entry<String, Map<String, Integer>> structure : delivered.entrySet()) {
            CompoundTag items = new CompoundTag();
            for (Map.Entry<String, Integer> item : structure.getValue().entrySet()) {
                items.putInt(item.getKey(), item.getValue());
            }
            deliveredTag.put(structure.getKey(), items);
        }
        tag.put("Delivered", deliveredTag);

        ListTag activatedTag = new ListTag();
        for (String id : activated) {
            activatedTag.add(StringTag.valueOf(id));
        }
        tag.put("Activated", activatedTag);

        ListTag pendingTag = new ListTag();
        for (ItemStack stack : pending) {
            pendingTag.add(stack.saveOptional(registries));
        }
        tag.put("Pending", pendingTag);
        upgrades.save(tag, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        input.deserializeNBT(registries, tag.getCompound("Input"));
        output.deserializeNBT(registries, tag.getCompound("Output"));
        progress = tag.getInt("Progress");
        selected = tag.getString("Selected");

        delivered.clear();
        CompoundTag deliveredTag = tag.getCompound("Delivered");
        for (String structure : deliveredTag.getAllKeys()) {
            CompoundTag items = deliveredTag.getCompound(structure);
            Map<String, Integer> map = new HashMap<>();
            for (String item : items.getAllKeys()) {
                map.put(item, items.getInt(item));
            }
            delivered.put(structure, map);
        }

        activated.clear();
        ListTag activatedTag = tag.getList("Activated", Tag.TAG_STRING);
        for (int i = 0; i < activatedTag.size(); i++) {
            activated.add(activatedTag.getString(i));
        }

        pending.clear();
        ListTag pendingTag = tag.getList("Pending", Tag.TAG_COMPOUND);
        for (int i = 0; i < pendingTag.size(); i++) {
            ItemStack stack = ItemStack.parseOptional(registries, pendingTag.getCompound(i));
            if (!stack.isEmpty()) {
                pending.add(stack);
            }
        }
        upgrades.load(tag, registries);
        dirty = true;
    }
}
