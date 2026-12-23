package com.example.earthcore.jei;

import com.example.earthcore.ModItems;
import com.example.earthcore.ModRecipes;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.ItemLike;

@JeiPlugin
public class EarthCoreJeiPlugin implements IModPlugin {
   private static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath("earthcore", "jei_plugin");

   public ResourceLocation getPluginUid() {
      return UID;
   }

   public void registerCategories(IRecipeCategoryRegistration registration) {
      IGuiHelper gui = registration.getJeiHelpers().getGuiHelper();
      registration.addRecipeCategories(new IRecipeCategory[]{new GuideCategory(gui), new CoreRefineryCategory(gui)});
   }

   public void registerRecipes(IRecipeRegistration registration) {
      registration.addRecipes(GuideCategory.TYPE, GuideEntries.buildPages(Minecraft.getInstance().font));
      if (Minecraft.getInstance().level != null) {
         registration.addRecipes(
            CoreRefineryCategory.TYPE, Minecraft.getInstance().level.getRecipeManager().getAllRecipesFor((RecipeType)ModRecipes.CORE_REFINERY_TYPE.get())
         );
      }
   }

   public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
      registration.addRecipeCatalyst((ItemLike)ModItems.CORE_REFINERY_ITEM.get(), new mezz.jei.api.recipe.RecipeType[]{CoreRefineryCategory.TYPE});
   }
}
