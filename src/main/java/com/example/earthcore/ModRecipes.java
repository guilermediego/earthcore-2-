package com.example.earthcore;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModRecipes {
   public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, "earthcore");
   public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, "earthcore");
   public static final DeferredHolder<RecipeType<?>, RecipeType<CoreRefineryRecipe>> CORE_REFINERY_TYPE = RECIPE_TYPES.register(
      "core_refinery", () -> RecipeType.simple(ResourceLocation.fromNamespaceAndPath("earthcore", "core_refinery"))
   );
   public static final DeferredHolder<RecipeSerializer<?>, CoreRefineryRecipe.Serializer> CORE_REFINERY_SERIALIZER = RECIPE_SERIALIZERS.register(
      "core_refinery", CoreRefineryRecipe.Serializer::new
   );
}
