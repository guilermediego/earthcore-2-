package com.example.earthcore;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModMenus {
   public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, "earthcore");
   public static final DeferredHolder<MenuType<?>, MenuType<OreSynthesizerMenu>> ORE_SYNTHESIZER = MENUS.register(
      "ore_synthesizer", () -> IMenuTypeExtension.create((id, inventory, buf) -> new OreSynthesizerMenu(id, inventory, buf))
   );
   public static final DeferredHolder<MenuType<?>, MenuType<CoreGeneratorMenu>> CORE_GENERATOR = MENUS.register(
      "core_generator", () -> IMenuTypeExtension.create((id, inventory, buf) -> new CoreGeneratorMenu(id, inventory, buf))
   );
   public static final DeferredHolder<MenuType<?>, MenuType<GeothermalGeneratorMenu>> GEOTHERMAL_GENERATOR = MENUS.register(
      "geothermal_generator", () -> IMenuTypeExtension.create((id, inventory, buf) -> new GeothermalGeneratorMenu(id, inventory, buf))
   );
   public static final DeferredHolder<MenuType<?>, MenuType<LootExtractorMenu>> LOOT_EXTRACTOR = MENUS.register(
      "loot_extractor", () -> IMenuTypeExtension.create((id, inventory, buf) -> new LootExtractorMenu(id, inventory, buf))
   );
   public static final DeferredHolder<MenuType<?>, MenuType<CoreRefineryMenu>> CORE_REFINERY = MENUS.register(
      "core_refinery", () -> IMenuTypeExtension.create((id, inventory, buf) -> new CoreRefineryMenu(id, inventory, buf))
   );
}
