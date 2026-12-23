package com.example.earthcore;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

// Perfura "virtualmente" até o núcleo da Terra (não quebra nenhum bloco do mundo).
// Quanto mais fundo, mais energia: base 100 FE/t, x1,5 a cada 100 blocos.
public class GeothermalGeneratorBlockEntity extends BlockEntity implements UpgradeableMachine, MenuProvider {
    public static final int MAX_DEPTH = 1000;            // profundidade máxima (blocos)
    public static final int BLOCKS_PER_TIER = 100;       // a cada 100 blocos sobe um nível
    public static final double TIER_MULTIPLIER = 1.5;    // multiplicador de FE por nível
    public static final int BASE_FE_PER_TICK = 100;      // FE/t na superfície
    public static final int BASE_TICKS_PER_BLOCK = 100;  // 5 s por bloco
    public static final int ABRASIVE_BLOCKS = 20;        // blocos acelerados por abrasivo
    public static final int BUFFER = 32000;              // FE guardados
    private static final int MAX_PUSH = 10000;           // FE/t empurrados para cada vizinho
    public static final int DATA_COUNT = 6;

    public static final int STATUS_DIGGING = 0;
    public static final int STATUS_MAX_DEPTH = 1;
    public static final int STATUS_BUFFER_FULL = 2;

    private static class GeoEnergy extends EnergyStorage {
        GeoEnergy() { super(BUFFER, 0, BUFFER); } // só sai energia, nada entra
        int generate(int amount) {
            int added = Math.min(capacity - energy, amount);
            energy += added;
            return added;
        }
        int consume(int amount) {
            int used = Math.min(energy, amount);
            energy -= used;
            return used;
        }
    }

    private final GeoEnergy energy = new GeoEnergy();

    private final ItemStackHandler abrasive = new ItemStackHandler(1) {
        @Override protected void onContentsChanged(int slot) { setChanged(); }
        @Override public boolean isItemValid(int slot, ItemStack stack) { return stack.is(ModItems.ABRASIVE.get()); }
    };

    // Funis/tubos só podem inserir abrasivo.
    private final IItemHandler abrasiveInput = new IItemHandler() {
        @Override public int getSlots() { return 1; }
        @Override public ItemStack getStackInSlot(int slot) { return abrasive.getStackInSlot(0); }
        @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) { return abrasive.insertItem(0, stack, simulate); }
        @Override public ItemStack extractItem(int slot, int amount, boolean simulate) { return ItemStack.EMPTY; }
        @Override public int getSlotLimit(int slot) { return abrasive.getSlotLimit(0); }
        @Override public boolean isItemValid(int slot, ItemStack stack) { return abrasive.isItemValid(0, stack); }
    };

    private final Upgrades upgrades = new Upgrades(this::setChanged);
    private int depth;
    private int digProgress;
    private int abrasiveBlocksLeft;

    private final ContainerData dataAccess = new ContainerData() {
        @Override public int get(int index) {
            return switch (index) {
                case 0 -> depth;
                case 1 -> digProgress;
                case 2 -> digTicksPerBlock();
                case 3 -> energy.getEnergyStored();
                case 4 -> currentOutput();
                case 5 -> computeStatus();
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public GeothermalGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GEOTHERMAL_GENERATOR.get(), pos, state);
    }

    public IEnergyStorage getEnergy() { return energy; }
    public IItemHandler getAbrasiveInput() { return abrasiveInput; }
    public ItemStackHandler getAbrasive() { return abrasive; }
    public ContainerData getDataAccess() { return dataAccess; }

    @Override
    public Upgrades getUpgrades() { return upgrades; }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.earthcore.geothermal_generator");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new GeothermalGeneratorMenu(id, inventory, this);
    }

    // FE/t: base x 1,5 por nível de profundidade, +25% por upgrade de produção.
    private int currentOutput() {
        int tier = depth / BLOCKS_PER_TIER;
        double multiplier = Math.pow(TIER_MULTIPLIER, tier);
        double bonus = 1.0 + 0.25 * upgrades.production();
        return (int) Math.min(BUFFER, BASE_FE_PER_TICK * multiplier * bonus);
    }

    // Ticks por bloco: 100 (5 s); upgrade de velocidade encurta; abrasivo acelera 1,5x.
    private int digTicksPerBlock() {
        int ticks = upgrades.scaleTicks(BASE_TICKS_PER_BLOCK);
        if (abrasiveBlocksLeft > 0) {
            ticks = Math.max(5, ticks * 2 / 3);
        }
        return ticks;
    }

    private int computeStatus() {
        if (energy.getEnergyStored() >= BUFFER) return STATUS_BUFFER_FULL;
        if (depth >= MAX_DEPTH) return STATUS_MAX_DEPTH;
        return STATUS_DIGGING;
    }

    private void pushEnergy(Level level, BlockPos pos) {
        for (Direction dir : Direction.values()) {
            if (energy.getEnergyStored() <= 0) {
                return;
            }
            IEnergyStorage target = level.getCapability(Capabilities.EnergyStorage.BLOCK, pos.relative(dir), dir.getOpposite());
            if (target != null && target.canReceive()) {
                int accepted = target.receiveEnergy(Math.min(energy.getEnergyStored(), MAX_PUSH), false);
                energy.consume(accepted);
            }
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, GeothermalGeneratorBlockEntity be) {
        be.energy.generate(be.currentOutput());
        be.pushEnergy(level, pos);

        if (be.depth < MAX_DEPTH) {
            if (be.abrasiveBlocksLeft <= 0 && !be.abrasive.getStackInSlot(0).isEmpty()) {
                be.abrasive.extractItem(0, 1, false);
                be.abrasiveBlocksLeft = ABRASIVE_BLOCKS;
            }
            be.digProgress++;
            if (be.digProgress >= be.digTicksPerBlock()) {
                be.digProgress = 0;
                be.depth++;
                if (be.abrasiveBlocksLeft > 0) {
                    be.abrasiveBlocksLeft--;
                }
            }
        }
        be.setChanged();
    }

    public void dropContents(Level level, BlockPos pos) {
        Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), abrasive.getStackInSlot(0));
        upgrades.drop(level, pos);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Abrasive", abrasive.serializeNBT(registries));
        tag.put("Energy", energy.serializeNBT(registries));
        tag.putInt("Depth", depth);
        tag.putInt("DigProgress", digProgress);
        tag.putInt("AbrasiveBlocksLeft", abrasiveBlocksLeft);
        upgrades.save(tag, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        abrasive.deserializeNBT(registries, tag.getCompound("Abrasive"));
        if (tag.contains("Energy")) {
            energy.deserializeNBT(registries, tag.get("Energy"));
        }
        depth = Math.min(MAX_DEPTH, tag.getInt("Depth"));
        digProgress = tag.getInt("DigProgress");
        abrasiveBlocksLeft = tag.getInt("AbrasiveBlocksLeft");
        upgrades.load(tag, registries);
    }
}
