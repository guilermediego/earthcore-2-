package com.example.earthcore;

import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.ItemLike;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage;
import net.neoforged.neoforge.capabilities.Capabilities.FluidHandler;
import net.neoforged.neoforge.capabilities.Capabilities.ItemHandler;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;

@Mod("earthcore")
public class EarthCore {
   public static final String MODID = "earthcore";

   public EarthCore(IEventBus modBus) {
      MeteoriteContent.register();
      ModBlocks.BLOCKS.register(modBus);
      ModItems.ITEMS.register(modBus);
      ModBlockEntities.BLOCK_ENTITIES.register(modBus);
      ModMenus.MENUS.register(modBus);
      ModCreativeTabs.TABS.register(modBus);
      ModFluids.FLUID_TYPES.register(modBus);
      ModFluids.FLUIDS.register(modBus);
      ModRecipes.RECIPE_TYPES.register(modBus);
      ModRecipes.RECIPE_SERIALIZERS.register(modBus);
      modBus.addListener(this::registerCapabilities);
      modBus.addListener(this::registerMeteorite);
      modBus.addListener(this::addCreative);
   }

   private void registerCapabilities(RegisterCapabilitiesEvent event) {
      event.registerBlockEntity(ItemHandler.BLOCK, ModBlockEntities.CORE_GENERATOR.get(), (be, side) -> be.getOutputHandler());
      event.registerBlockEntity(ItemHandler.BLOCK, ModBlockEntities.ORE_SYNTHESIZER.get(), (be, side) -> be.getAutomationHandler());
      event.registerBlockEntity(EnergyStorage.BLOCK, ModBlockEntities.ORE_SYNTHESIZER.get(), (be, side) -> be.getEnergy());
      event.registerBlockEntity(FluidHandler.BLOCK, ModBlockEntities.ORE_SYNTHESIZER.get(), (be, side) -> be.getTank());
      event.registerBlockEntity(EnergyStorage.BLOCK, ModBlockEntities.GEOTHERMAL_GENERATOR.get(), (be, side) -> be.getEnergy());
      event.registerBlockEntity(ItemHandler.BLOCK, ModBlockEntities.GEOTHERMAL_GENERATOR.get(), (be, side) -> be.getAbrasiveInput());
      event.registerBlockEntity(ItemHandler.BLOCK, ModBlockEntities.LOOT_EXTRACTOR.get(), (be, side) -> be.getAutomationHandler());
      event.registerBlockEntity(ItemHandler.BLOCK, ModBlockEntities.CORE_REFINERY.get(), (be, side) -> be.getAutomationHandler());
      event.registerBlockEntity(EnergyStorage.BLOCK, ModBlockEntities.CORE_REFINERY.get(), (be, side) -> be.getEnergy());
      event.registerBlockEntity(FluidHandler.BLOCK, ModBlockEntities.CORE_REFINERY.get(), (be, side) -> be.getFluidHandler());
   }

   private void registerMeteorite(RegisterCapabilitiesEvent event) {
      if (MeteoriteContent.available()) {
         event.registerBlockEntity(ItemHandler.BLOCK, MeteoriteContent.BLOCK_ENTITY.get(), (be, side) -> be.getAutomationHandler());
      }
   }

   private void addCreative(BuildCreativeModeTabContentsEvent event) {
      if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
         event.accept((ItemLike)ModItems.CORE_GENERATOR_ITEM.get());
         event.accept((ItemLike)ModItems.ORE_SYNTHESIZER_ITEM.get());
         event.accept((ItemLike)ModItems.GEOTHERMAL_GENERATOR_ITEM.get());
         event.accept((ItemLike)ModItems.LOOT_EXTRACTOR_ITEM.get());
         event.accept((ItemLike)ModItems.CORE_REFINERY_ITEM.get());
         event.accept((ItemLike)ModItems.CORE_GATE_ITEM.get());
         if (MeteoriteContent.available()) {
            event.accept(MeteoriteContent.ITEM.get());
         }
      }

      if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
         event.accept((ItemLike)ModItems.CORE_SHARD.get());
         event.accept((ItemLike)ModItems.MAGMA_HEART.get());
         event.accept((ItemLike)ModItems.ABRASIVE.get());
         event.accept((ItemLike)ModItems.IRON_NICKEL_ALLOY_BUCKET.get());
         event.accept((ItemLike)ModItems.SPEED_UPGRADE.get());
         event.accept((ItemLike)ModItems.PRODUCTION_UPGRADE.get());
         event.accept((ItemLike)ModItems.PARALLEL_UPGRADE.get());
         event.accept((ItemLike)ModItems.REFINED_CORE_IRON.get());
         event.accept((ItemLike)ModItems.REFINED_CORE_NICKEL.get());
         event.accept((ItemLike)ModItems.NIFE_INGOT.get());
      }
   }
}
