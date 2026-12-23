package com.example.earthcore;

import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;

@Mod(EarthCore.MODID)
public class EarthCore {
    public static final String MODID = "earthcore";

    public EarthCore(IEventBus modBus) {
        ModBlocks.BLOCKS.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modBus);
        ModMenus.MENUS.register(modBus);
        ModFluids.FLUID_TYPES.register(modBus);
        ModFluids.FLUIDS.register(modBus);
        modBus.addListener(this::registerCapabilities);
        modBus.addListener(this::addCreative);
    }

    // Permite que funis/tubos puxem os fragmentos do gerador (sem inserir).
    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                ModBlockEntities.CORE_GENERATOR.get(),
                (be, side) -> be.getOutputHandler());
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                ModBlockEntities.ORE_SYNTHESIZER.get(),
                (be, side) -> be.getAutomationHandler());
        event.registerBlockEntity(
                Capabilities.EnergyStorage.BLOCK,
                ModBlockEntities.ORE_SYNTHESIZER.get(),
                (be, side) -> be.getEnergy());
        event.registerBlockEntity(
                Capabilities.FluidHandler.BLOCK,
                ModBlockEntities.ORE_SYNTHESIZER.get(),
                (be, side) -> be.getTank());
        event.registerBlockEntity(
                Capabilities.EnergyStorage.BLOCK,
                ModBlockEntities.GEOTHERMAL_GENERATOR.get(),
                (be, side) -> be.getEnergy());
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                ModBlockEntities.GEOTHERMAL_GENERATOR.get(),
                (be, side) -> be.getAbrasiveInput());
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                ModBlockEntities.LOOT_EXTRACTOR.get(),
                (be, side) -> be.getAutomationHandler());
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(ModItems.CORE_GENERATOR_ITEM.get());
            event.accept(ModItems.ORE_SYNTHESIZER_ITEM.get());
            event.accept(ModItems.GEOTHERMAL_GENERATOR_ITEM.get());
            event.accept(ModItems.LOOT_EXTRACTOR_ITEM.get());
            event.accept(ModItems.CORE_GATE_ITEM.get());
        }
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(ModItems.CORE_SHARD.get());
            event.accept(ModItems.MAGMA_HEART.get());
            event.accept(ModItems.ABRASIVE.get());
            event.accept(ModItems.IRON_NICKEL_ALLOY_BUCKET.get());
            event.accept(ModItems.SPEED_UPGRADE.get());
            event.accept(ModItems.PRODUCTION_UPGRADE.get());
        }
    }
}
