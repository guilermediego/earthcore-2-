package com.example.earthcore;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.EventBusSubscriber.Bus;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.fluids.FluidType;

@EventBusSubscriber(
   modid = "earthcore",
   bus = Bus.MOD,
   value = {Dist.CLIENT}
)
public class ClientSetup {
   @SubscribeEvent
   public static void registerScreens(RegisterMenuScreensEvent event) {
      event.register((MenuType)ModMenus.ORE_SYNTHESIZER.get(), OreSynthesizerScreen::new);
      event.register((MenuType)ModMenus.CORE_GENERATOR.get(), CoreGeneratorScreen::new);
      event.register((MenuType)ModMenus.GEOTHERMAL_GENERATOR.get(), GeothermalGeneratorScreen::new);
      event.register((MenuType)ModMenus.LOOT_EXTRACTOR.get(), LootExtractorScreen::new);
      event.register((MenuType)ModMenus.CORE_REFINERY.get(), CoreRefineryScreen::new);
      if (MeteoriteContent.available()) {
         event.register(MeteoriteContent.MENU.get(), MeteoriteOreScreen::new);
      }
   }

   @SubscribeEvent
   public static void registerDimensionEffects(RegisterDimensionSpecialEffectsEvent event) {
      event.register(ResourceLocation.fromNamespaceAndPath("earthcore", "earth_core"), new EarthCoreEffects());
   }

   @SubscribeEvent
   public static void registerFluidAppearance(RegisterClientExtensionsEvent event) {
      final ResourceLocation still = ResourceLocation.fromNamespaceAndPath("earthcore", "block/iron_nickel_alloy_still");
      final ResourceLocation flow = ResourceLocation.fromNamespaceAndPath("earthcore", "block/iron_nickel_alloy_flow");
      event.registerFluidType(new IClientFluidTypeExtensions() {
         public ResourceLocation getStillTexture() {
            return still;
         }

         public ResourceLocation getFlowingTexture() {
            return flow;
         }

         public int getTintColor() {
            return -1;
         }
      }, new FluidType[]{(FluidType)ModFluids.IRON_NICKEL_ALLOY_TYPE.get()});
   }
}
