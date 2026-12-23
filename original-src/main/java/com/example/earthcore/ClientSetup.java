package com.example.earthcore;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@EventBusSubscriber(modid = EarthCore.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {
    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.ORE_SYNTHESIZER.get(), OreSynthesizerScreen::new);
        event.register(ModMenus.CORE_GENERATOR.get(), CoreGeneratorScreen::new);
        event.register(ModMenus.GEOTHERMAL_GENERATOR.get(), GeothermalGeneratorScreen::new);
        event.register(ModMenus.LOOT_EXTRACTOR.get(), LootExtractorScreen::new);
    }

    @SubscribeEvent
    public static void registerDimensionEffects(RegisterDimensionSpecialEffectsEvent event) {
        event.register(ResourceLocation.fromNamespaceAndPath(EarthCore.MODID, "earth_core"), new EarthCoreEffects());
    }

    @SubscribeEvent
    public static void registerFluidAppearance(RegisterClientExtensionsEvent event) {
        ResourceLocation still = ResourceLocation.fromNamespaceAndPath(EarthCore.MODID, "block/iron_nickel_alloy_still");
        ResourceLocation flow = ResourceLocation.fromNamespaceAndPath(EarthCore.MODID, "block/iron_nickel_alloy_flow");
        event.registerFluidType(new IClientFluidTypeExtensions() {
            @Override public ResourceLocation getStillTexture() { return still; }
            @Override public ResourceLocation getFlowingTexture() { return flow; }
            @Override public int getTintColor() { return 0xFFFFFFFF; }
        }, ModFluids.IRON_NICKEL_ALLOY_TYPE.get());
    }
}
