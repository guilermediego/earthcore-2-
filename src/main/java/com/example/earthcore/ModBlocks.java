package com.example.earthcore;

import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredRegister.Blocks;

public class ModBlocks {
   public static final Blocks BLOCKS = DeferredRegister.createBlocks("earthcore");
   public static final DeferredBlock<CoreGeneratorBlock> CORE_GENERATOR = BLOCKS.registerBlock(
      "core_generator",
      CoreGeneratorBlock::new,
      Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(5.0F, 6.0F).requiresCorrectToolForDrops().lightLevel(state -> 10)
   );
   public static final DeferredBlock<OreSynthesizerBlock> ORE_SYNTHESIZER = BLOCKS.registerBlock(
      "ore_synthesizer", OreSynthesizerBlock::new, Properties.of().mapColor(MapColor.METAL).strength(5.0F, 6.0F).requiresCorrectToolForDrops()
   );
   public static final DeferredBlock<GeothermalGeneratorBlock> GEOTHERMAL_GENERATOR = BLOCKS.registerBlock(
      "geothermal_generator",
      GeothermalGeneratorBlock::new,
      Properties.of().mapColor(MapColor.COLOR_RED).strength(5.0F, 6.0F).requiresCorrectToolForDrops().lightLevel(state -> 7)
   );
   public static final DeferredBlock<LootExtractorBlock> LOOT_EXTRACTOR = BLOCKS.registerBlock(
      "loot_extractor", LootExtractorBlock::new, Properties.of().mapColor(MapColor.WOOD).strength(4.0F, 6.0F).requiresCorrectToolForDrops()
   );
   public static final DeferredBlock<CoreRefineryBlock> CORE_REFINERY = BLOCKS.registerBlock(
      "core_refinery",
      CoreRefineryBlock::new,
      Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(5.0F, 6.0F).requiresCorrectToolForDrops().lightLevel(state -> 6)
   );
   public static final DeferredBlock<LiquidBlock> IRON_NICKEL_ALLOY = BLOCKS.register(
      "iron_nickel_alloy",
      () -> new LiquidBlock(
         (FlowingFluid)ModFluids.IRON_NICKEL_ALLOY.get(),
         Properties.of()
            .mapColor(MapColor.METAL)
            .replaceable()
            .noCollission()
            .strength(100.0F)
            .pushReaction(PushReaction.DESTROY)
            .noLootTable()
            .liquid()
            .lightLevel(state -> 12)
      )
   );
   public static final DeferredBlock<CoreGateBlock> CORE_GATE = BLOCKS.registerBlock(
      "core_gate",
      CoreGateBlock::new,
      Properties.of().mapColor(MapColor.COLOR_BLACK).strength(30.0F, 1200.0F).requiresCorrectToolForDrops().lightLevel(state -> 8)
   );
}
