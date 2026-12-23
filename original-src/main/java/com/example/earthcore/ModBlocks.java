package com.example.earthcore;

import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EarthCore.MODID);

    public static final DeferredBlock<CoreGeneratorBlock> CORE_GENERATOR = BLOCKS.registerBlock(
            "core_generator",
            CoreGeneratorBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(5.0f, 6.0f)
                    .requiresCorrectToolForDrops()
                    .lightLevel(state -> 10));

    public static final DeferredBlock<OreSynthesizerBlock> ORE_SYNTHESIZER = BLOCKS.registerBlock(
            "ore_synthesizer",
            OreSynthesizerBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(5.0f, 6.0f)
                    .requiresCorrectToolForDrops());

    public static final DeferredBlock<GeothermalGeneratorBlock> GEOTHERMAL_GENERATOR = BLOCKS.registerBlock(
            "geothermal_generator",
            GeothermalGeneratorBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_RED)
                    .strength(5.0f, 6.0f)
                    .requiresCorrectToolForDrops()
                    .lightLevel(state -> 7));

    public static final DeferredBlock<LootExtractorBlock> LOOT_EXTRACTOR = BLOCKS.registerBlock(
            "loot_extractor",
            LootExtractorBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(4.0f, 6.0f)
                    .requiresCorrectToolForDrops());

    // Bloco do fluido Liga de Ferro e Níquel
    public static final DeferredBlock<LiquidBlock> IRON_NICKEL_ALLOY = BLOCKS.register(
            "iron_nickel_alloy",
            () -> new LiquidBlock(ModFluids.IRON_NICKEL_ALLOY.get(), BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .replaceable()
                    .noCollission()
                    .strength(100.0f)
                    .pushReaction(PushReaction.DESTROY)
                    .noLootTable()
                    .liquid()
                    .lightLevel(state -> 12)));

    // Portão do Núcleo: entrada e saída da dimensão
    public static final DeferredBlock<CoreGateBlock> CORE_GATE = BLOCKS.registerBlock(
            "core_gate",
            CoreGateBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(30.0f, 1200.0f)
                    .requiresCorrectToolForDrops()
                    .lightLevel(state -> 8));
}
