package com.example.earthcore;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

// Viagem entre o Overworld e o Núcleo da Terra pelo Portão do Núcleo.
// Não existe nenhum portal vanilla que leve a esta dimensão.
public final class CoreDimension {
    public static final ResourceKey<Level> EARTH_CORE = ResourceKey.create(Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath(EarthCore.MODID, "earth_core"));

    private static final int SEA_LEVEL = 84;
    private static final int MAX_SCAN_Y = 215;
    private static final int GATE_SEARCH = 4;

    private CoreDimension() {}

    public static void travel(ServerPlayer player, BlockPos gatePos) {
        MinecraftServer server = player.server;
        boolean inCore = player.level().dimension().equals(EARTH_CORE);
        ServerLevel target = server.getLevel(inCore ? Level.OVERWORLD : EARTH_CORE);
        if (target == null) {
            player.displayClientMessage(Component.translatable("message.earthcore.gate_unavailable"), true);
            return;
        }

        BlockPos gate = findGate(target, gatePos);
        BlockPos arrival;
        if (gate == null) {
            gate = inCore ? gateInOverworld(target, gatePos) : gateInCore(target, gatePos);
            arrival = gate.above();
        } else {
            arrival = arrivalAt(target, gate);
            if (arrival == null) {
                player.displayClientMessage(Component.translatable("message.earthcore.gate_blocked"), true);
                return;
            }
        }
        player.teleportTo(target, arrival.getX() + 0.5, arrival.getY(), arrival.getZ() + 0.5,
                player.getYRot(), player.getXRot());
        target.playSound(null, gate, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0f, 0.6f);
    }

    // Portão já existente perto das mesmas coordenadas X/Z (o mais próximo; entre iguais, o mais alto).
    private static BlockPos findGate(ServerLevel level, BlockPos from) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        BlockPos best = null;
        int bestDistance = Integer.MAX_VALUE;
        for (int dx = -GATE_SEARCH; dx <= GATE_SEARCH; dx++) {
            for (int dz = -GATE_SEARCH; dz <= GATE_SEARCH; dz++) {
                int distance = dx * dx + dz * dz;
                if (distance >= bestDistance) {
                    continue;
                }
                for (int y = level.getMaxBuildHeight() - 1; y >= level.getMinBuildHeight(); y--) {
                    pos.set(from.getX() + dx, y, from.getZ() + dz);
                    if (level.getBlockState(pos).is(ModBlocks.CORE_GATE.get())) {
                        best = pos.immutable();
                        bestDistance = distance;
                        break;
                    }
                }
            }
        }
        return best;
    }

    // Ponto de chegada livre em cima ou ao lado do portão, sem alterar nenhum bloco.
    private static BlockPos arrivalAt(ServerLevel level, BlockPos gate) {
        if (isFree(level, gate.above())) {
            return gate.above();
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos pos = gate.relative(side);
            if (isFree(level, pos) && level.getBlockState(pos.below()).blocksMotion()) {
                return pos;
            }
        }
        return null;
    }

    private static boolean isFree(ServerLevel level, BlockPos feet) {
        for (BlockPos pos : new BlockPos[] {feet, feet.above()}) {
            BlockState state = level.getBlockState(pos);
            if (state.blocksMotion() || !state.getFluidState().isEmpty()) {
                return false;
            }
        }
        return true;
    }

    // Volta ao Overworld: portão de chegada no topo do terreno, nas mesmas coordenadas X/Z.
    private static BlockPos gateInOverworld(ServerLevel level, BlockPos from) {
        int x = from.getX();
        int z = from.getZ();
        level.getChunk(x >> 4, z >> 4);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        BlockPos pos = new BlockPos(x, y, z);
        level.setBlockAndUpdate(pos, ModBlocks.CORE_GATE.get().defaultBlockState());
        return pos;
    }

    // Ida ao Núcleo: plataforma de pedra negra (não queima) com o portão de volta no centro.
    private static BlockPos gateInCore(ServerLevel level, BlockPos from) {
        int x = from.getX();
        int z = from.getZ();
        level.getChunk(x >> 4, z >> 4);
        int floorY = findFloor(level, x, z);

        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                level.setBlockAndUpdate(new BlockPos(x + dx, floorY, z + dz), Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
                for (int dy = 1; dy <= 4; dy++) {
                    level.setBlockAndUpdate(new BlockPos(x + dx, floorY + dy, z + dz), Blocks.AIR.defaultBlockState());
                }
            }
        }
        BlockPos gate = new BlockPos(x, floorY + 1, z);
        level.setBlockAndUpdate(gate, ModBlocks.CORE_GATE.get().defaultBlockState());
        return gate;
    }

    // Procura, de cima para baixo, o topo de uma massa sólida com 3 blocos de ar acima.
    private static int findFloor(ServerLevel level, int x, int z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = MAX_SCAN_Y; y > 10; y--) {
            pos.set(x, y, z);
            BlockState floor = level.getBlockState(pos);
            if (floor.isAir() || !floor.getFluidState().isEmpty() || !floor.blocksMotion()) {
                continue;
            }
            if (level.getBlockState(pos.above()).isAir()
                    && level.getBlockState(pos.above(2)).isAir()
                    && level.getBlockState(pos.above(3)).isAir()) {
                return y;
            }
        }
        return SEA_LEVEL + 8; // sem chão firme nesta coluna (oceano): plataforma suspensa acima da liga
    }
}
