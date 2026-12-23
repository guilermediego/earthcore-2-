package com.example.earthcore;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

public class OreSynthesizerBlockEntity extends BlockEntity implements UpgradeableMachine, MenuProvider {
    public static final int PROCESS_TIME = 100;          // ticks base por fragmento
    public static final int ENERGY_CAPACITY = 32000;     // FE
    public static final int TANK_CAPACITY = 4000;        // mB
    public static final int WATER_PER_OP = 250;          // mB por fragmento processado
    private static final int ENERGY_RECEIVE = 1000;      // FE/tick máximo de entrada
    private static final int BASE_ENERGY_PER_TICK = 40;  // FE/tick (x velocidade)
    private static final int ABRASIVE_USES = 8;          // fragmentos por unidade de abrasivo
    private static final int ROLL_ATTEMPTS = 32;

    public static final int DATA_COUNT = 7;
    public static final int STATUS_IDLE = 0;
    public static final int STATUS_WORKING = 1;
    public static final int STATUS_NO_ENERGY = 2;
    public static final int STATUS_NO_WATER = 3;
    public static final int STATUS_NO_ABRASIVE = 4;
    public static final int STATUS_OUTPUT_FULL = 5;

    // Uma tabela de sorteio por dimensão (data/earthcore/loot_table/machines/).
    private static final ResourceKey<LootTable> TABLE_OVERWORLD = tableKey("ore_synth");
    private static final ResourceKey<LootTable> TABLE_NETHER = tableKey("ore_synth_nether");
    private static final ResourceKey<LootTable> TABLE_END = tableKey("ore_synth_end");

    // Evita variantes duplicadas: nunca sai minério de ardósia, e minério do Nether só sai no Nether.
    private static final TagKey<Item> DEEPSLATE_ORES =
            TagKey.create(Registries.ITEM, ResourceLocation.parse("c:ores_in_ground/deepslate"));
    private static final TagKey<Item> NETHERRACK_ORES =
            TagKey.create(Registries.ITEM, ResourceLocation.parse("c:ores_in_ground/netherrack"));

    private static ResourceKey<LootTable> tableKey(String name) {
        return ResourceKey.create(Registries.LOOT_TABLE,
                ResourceLocation.fromNamespaceAndPath(EarthCore.MODID, "machines/" + name));
    }

    private final ItemStackHandler input = new ItemStackHandler(1) {
        @Override protected void onContentsChanged(int slot) { setChanged(); }
        @Override public boolean isItemValid(int slot, ItemStack stack) { return stack.is(ModItems.CORE_SHARD.get()); }
    };

    private final ItemStackHandler abrasive = new ItemStackHandler(1) {
        @Override protected void onContentsChanged(int slot) { setChanged(); }
        @Override public boolean isItemValid(int slot, ItemStack stack) { return stack.is(ModItems.ABRASIVE.get()); }
    };

    private final ItemStackHandler output = new ItemStackHandler(9) {
        @Override protected void onContentsChanged(int slot) { setChanged(); }
    };

    // Tanque só aceita água e só enche por fora (ninguém drena).
    private final FluidTank tank = new FluidTank(TANK_CAPACITY, fluid -> fluid.is(Fluids.WATER)) {
        @Override protected void onContentsChanged() { setChanged(); }
        @Override public FluidStack drain(int maxDrain, IFluidHandler.FluidAction action) { return FluidStack.EMPTY; }
        @Override public FluidStack drain(FluidStack resource, IFluidHandler.FluidAction action) { return FluidStack.EMPTY; }
    };

    private static class MachineEnergy extends EnergyStorage {
        MachineEnergy(int capacity, int maxReceive) { super(capacity, maxReceive, 0); }
        int consume(int amount) {
            int used = Math.min(energy, amount);
            energy -= used;
            return used;
        }
    }

    private final MachineEnergy energy = new MachineEnergy(ENERGY_CAPACITY, ENERGY_RECEIVE);

    // Visão para funis: slot 0 = fragmentos (insere), 1 = abrasivo (insere), 2-10 = saída (extrai).
    private final IItemHandler automation = new IItemHandler() {
        @Override public int getSlots() { return 11; }
        @Override public ItemStack getStackInSlot(int slot) {
            if (slot == 0) return input.getStackInSlot(0);
            if (slot == 1) return abrasive.getStackInSlot(0);
            return output.getStackInSlot(slot - 2);
        }
        @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (slot == 0) return input.insertItem(0, stack, simulate);
            if (slot == 1) return abrasive.insertItem(0, stack, simulate);
            return stack;
        }
        @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot < 2 ? ItemStack.EMPTY : output.extractItem(slot - 2, amount, simulate);
        }
        @Override public int getSlotLimit(int slot) {
            if (slot == 0) return input.getSlotLimit(0);
            if (slot == 1) return abrasive.getSlotLimit(0);
            return output.getSlotLimit(slot - 2);
        }
        @Override public boolean isItemValid(int slot, ItemStack stack) {
            if (slot == 0) return input.isItemValid(0, stack);
            if (slot == 1) return abrasive.isItemValid(0, stack);
            return false;
        }
    };

    private final Upgrades upgrades = new Upgrades(this::setChanged);
    private int progress;
    private int abrasiveCharges;
    private ItemStack pending = ItemStack.EMPTY;

    private final ContainerData dataAccess = new ContainerData() {
        @Override public int get(int index) {
            return switch (index) {
                case 0 -> progress;
                case 1 -> upgrades.scaleTicks(PROCESS_TIME);
                case 2 -> energy.getEnergyStored();
                case 3 -> tank.getFluidAmount();
                case 4 -> computeStatus();
                case 5 -> upgrades.speed();
                case 6 -> upgrades.production();
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public OreSynthesizerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ORE_SYNTHESIZER.get(), pos, state);
    }

    // ---- acesso ----
    public IItemHandler getAutomationHandler() { return automation; }
    public IEnergyStorage getEnergy() { return energy; }
    public IFluidHandler getTank() { return tank; }
    public ItemStackHandler getInput() { return input; }
    public ItemStackHandler getAbrasive() { return abrasive; }
    public ItemStackHandler getOutput() { return output; }
    public ContainerData getDataAccess() { return dataAccess; }

    @Override
    public Upgrades getUpgrades() { return upgrades; }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.earthcore.ore_synthesizer");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new OreSynthesizerMenu(id, inventory, this);
    }

    // ---- lógica ----
    private int energyPerTick() {
        return BASE_ENERGY_PER_TICK * (1 + upgrades.speed());
    }

    private boolean hasAbrasive() {
        return abrasiveCharges > 0 || !abrasive.getStackInSlot(0).isEmpty();
    }

    private int computeStatus() {
        if (!pending.isEmpty()) return STATUS_OUTPUT_FULL;
        if (input.getStackInSlot(0).isEmpty()) return STATUS_IDLE;
        if (!hasAbrasive()) return STATUS_NO_ABRASIVE;
        if (tank.getFluidAmount() < WATER_PER_OP) return STATUS_NO_WATER;
        if (energy.getEnergyStored() < energyPerTick()) return STATUS_NO_ENERGY;
        return STATUS_WORKING;
    }

    private void useConsumables() {
        if (abrasiveCharges <= 0) {
            abrasive.extractItem(0, 1, false);
            abrasiveCharges = ABRASIVE_USES;
        }
        abrasiveCharges--;
        FluidStack fluid = tank.getFluid();
        int left = fluid.getAmount() - WATER_PER_OP;
        tank.setFluid(left > 0 ? fluid.copyWithAmount(left) : FluidStack.EMPTY);
        setChanged();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, OreSynthesizerBlockEntity be) {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        if (be.pending.isEmpty()) {
            if (be.input.getStackInSlot(0).isEmpty()) {
                be.progress = 0;
                return;
            }
            if (be.computeStatus() != STATUS_WORKING) {
                return; // pausa sem perder o progresso
            }
            be.energy.consume(be.energyPerTick());
            be.progress++;
            be.setChanged();
            if (be.progress < be.upgrades.scaleTicks(PROCESS_TIME)) {
                return;
            }
            be.progress = 0;
            ItemStack rolled = be.rollOre(server);
            if (rolled.isEmpty()) {
                return; // nada na tabela: não gasta nada
            }
            be.input.extractItem(0, 1, false);
            be.useConsumables();
            if (be.upgrades.rollExtra(level.random) && rolled.getCount() < rolled.getMaxStackSize()) {
                rolled.grow(1);
            }
            be.pending = rolled;
        }
        be.pending = ItemHandlerHelper.insertItemStacked(be.output, be.pending, false);
        be.setChanged();
    }

    // Sorteia na tabela da dimensão em que a máquina está.
    private ItemStack rollOre(ServerLevel level) {
        ResourceKey<Level> dimension = level.dimension();
        ResourceKey<LootTable> key = dimension == Level.NETHER ? TABLE_NETHER
                : dimension == Level.END ? TABLE_END : TABLE_OVERWORLD;
        LootTable table = level.getServer().reloadableRegistries().getLootTable(key);
        LootParams params = new LootParams.Builder(level).create(LootContextParamSets.EMPTY);
        for (int i = 0; i < ROLL_ATTEMPTS; i++) {
            for (ItemStack stack : table.getRandomItems(params)) {
                if (!stack.isEmpty() && isAllowed(stack, dimension)) {
                    return stack;
                }
            }
        }
        return ItemStack.EMPTY;
    }

    private static boolean isAllowed(ItemStack stack, ResourceKey<Level> dimension) {
        if (stack.is(DEEPSLATE_ORES)) {
            return false;
        }
        boolean netherOre = stack.is(NETHERRACK_ORES);
        return dimension == Level.NETHER ? netherOre : !netherOre;
    }

    public void dropContents(Level level, BlockPos pos) {
        Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), input.getStackInSlot(0));
        Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), abrasive.getStackInSlot(0));
        for (int i = 0; i < output.getSlots(); i++) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), output.getStackInSlot(i));
        }
        Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), pending);
        upgrades.drop(level, pos);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Input", input.serializeNBT(registries));
        tag.put("Abrasive", abrasive.serializeNBT(registries));
        tag.put("Output", output.serializeNBT(registries));
        tag.put("Pending", pending.saveOptional(registries));
        tag.put("Tank", tank.writeToNBT(registries, new CompoundTag()));
        tag.put("Energy", energy.serializeNBT(registries));
        tag.putInt("Progress", progress);
        tag.putInt("AbrasiveCharges", abrasiveCharges);
        upgrades.save(tag, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        input.deserializeNBT(registries, tag.getCompound("Input"));
        abrasive.deserializeNBT(registries, tag.getCompound("Abrasive"));
        output.deserializeNBT(registries, tag.getCompound("Output"));
        pending = ItemStack.parseOptional(registries, tag.getCompound("Pending"));
        tank.readFromNBT(registries, tag.getCompound("Tank"));
        if (tag.contains("Energy")) {
            energy.deserializeNBT(registries, tag.get("Energy"));
        }
        progress = tag.getInt("Progress");
        abrasiveCharges = tag.getInt("AbrasiveCharges");
        upgrades.load(tag, registries);
    }
}
