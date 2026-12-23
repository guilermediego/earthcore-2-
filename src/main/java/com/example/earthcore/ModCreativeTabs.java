package com.example.earthcore;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

// Aba própria do Earth Core no inventário Criativo.
public class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, EarthCore.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> EARTH_CORE = TABS.register("earth_core",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.earthcore"))
                    .icon(() -> new ItemStack(ModItems.MAGMA_HEART.get()))
                    .withTabsBefore(CreativeModeTabs.SPAWN_EGGS)
                    .displayItems((parameters, output) -> {
                        // Máquinas
                        output.accept(ModItems.CORE_GENERATOR_ITEM.get());
                        output.accept(ModItems.GEOTHERMAL_GENERATOR_ITEM.get());
                        output.accept(ModItems.ORE_SYNTHESIZER_ITEM.get());
                        output.accept(ModItems.CORE_REFINERY_ITEM.get());
                        output.accept(ModItems.LOOT_EXTRACTOR_ITEM.get());
                        if (MeteoriteContent.available()) {
                            output.accept(MeteoriteContent.ITEM.get());
                        }
                        // Portão
                        output.accept(ModItems.CORE_GATE_ITEM.get());
                        // Materiais
                        output.accept(ModItems.CORE_SHARD.get());
                        output.accept(ModItems.MAGMA_HEART.get());
                        output.accept(ModItems.ABRASIVE.get());
                        output.accept(ModItems.REFINED_CORE_IRON.get());
                        output.accept(ModItems.REFINED_CORE_NICKEL.get());
                        output.accept(ModItems.NIFE_INGOT.get());
                        output.accept(ModItems.IRON_NICKEL_ALLOY_BUCKET.get());
                        // Upgrades
                        output.accept(ModItems.SPEED_UPGRADE.get());
                        output.accept(ModItems.PRODUCTION_UPGRADE.get());
                        output.accept(ModItems.PARALLEL_UPGRADE.get());
                    })
                    .build());
}
