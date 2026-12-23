package com.example.earthcore;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityType.Builder;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModBlockEntities {
   public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, "earthcore");
   public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CoreGeneratorBlockEntity>> CORE_GENERATOR = BLOCK_ENTITIES.register(
      "core_generator", () -> Builder.of(CoreGeneratorBlockEntity::new, new Block[]{(Block)ModBlocks.CORE_GENERATOR.get()}).build(null)
   );
   public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<OreSynthesizerBlockEntity>> ORE_SYNTHESIZER = BLOCK_ENTITIES.register(
      "ore_synthesizer", () -> Builder.of(OreSynthesizerBlockEntity::new, new Block[]{(Block)ModBlocks.ORE_SYNTHESIZER.get()}).build(null)
   );
   public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GeothermalGeneratorBlockEntity>> GEOTHERMAL_GENERATOR = BLOCK_ENTITIES.register(
      "geothermal_generator", () -> Builder.of(GeothermalGeneratorBlockEntity::new, new Block[]{(Block)ModBlocks.GEOTHERMAL_GENERATOR.get()}).build(null)
   );
   public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LootExtractorBlockEntity>> LOOT_EXTRACTOR = BLOCK_ENTITIES.register(
      "loot_extractor", () -> Builder.of(LootExtractorBlockEntity::new, new Block[]{(Block)ModBlocks.LOOT_EXTRACTOR.get()}).build(null)
   );
   public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CoreRefineryBlockEntity>> CORE_REFINERY = BLOCK_ENTITIES.register(
      "core_refinery", () -> Builder.of(CoreRefineryBlockEntity::new, new Block[]{(Block)ModBlocks.CORE_REFINERY.get()}).build(null)
   );
}
