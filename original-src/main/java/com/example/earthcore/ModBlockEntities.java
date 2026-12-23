package com.example.earthcore;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, EarthCore.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CoreGeneratorBlockEntity>> CORE_GENERATOR =
            BLOCK_ENTITIES.register("core_generator", () ->
                    BlockEntityType.Builder.of(CoreGeneratorBlockEntity::new, ModBlocks.CORE_GENERATOR.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<OreSynthesizerBlockEntity>> ORE_SYNTHESIZER =
            BLOCK_ENTITIES.register("ore_synthesizer", () ->
                    BlockEntityType.Builder.of(OreSynthesizerBlockEntity::new, ModBlocks.ORE_SYNTHESIZER.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GeothermalGeneratorBlockEntity>> GEOTHERMAL_GENERATOR =
            BLOCK_ENTITIES.register("geothermal_generator", () ->
                    BlockEntityType.Builder.of(GeothermalGeneratorBlockEntity::new, ModBlocks.GEOTHERMAL_GENERATOR.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LootExtractorBlockEntity>> LOOT_EXTRACTOR =
            BLOCK_ENTITIES.register("loot_extractor", () ->
                    BlockEntityType.Builder.of(LootExtractorBlockEntity::new, ModBlocks.LOOT_EXTRACTOR.get()).build(null));
}
