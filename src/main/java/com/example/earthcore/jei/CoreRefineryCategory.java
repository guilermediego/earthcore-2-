package com.example.earthcore.jei;

import com.example.earthcore.CoreRefineryRecipe;
import com.example.earthcore.ModFluids;
import com.example.earthcore.ModItems;
import java.util.ArrayList;
import java.util.List;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.drawable.IDrawableStatic;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

public class CoreRefineryCategory implements IRecipeCategory<RecipeHolder<CoreRefineryRecipe>> {
   public static final RecipeType<RecipeHolder<CoreRefineryRecipe>> TYPE = RecipeType.createRecipeHolderType(
      ResourceLocation.fromNamespaceAndPath("earthcore", "core_refinery")
   );
   private static final int WIDTH = 160;
   private static final int HEIGHT = 74;
   private final IDrawable icon;
   private final IDrawableStatic arrow;

   public CoreRefineryCategory(IGuiHelper gui) {
      this.icon = gui.createDrawableItemStack(new ItemStack((ItemLike)ModItems.CORE_REFINERY_ITEM.get()));
      this.arrow = gui.getRecipeArrow();
   }

   public RecipeType<RecipeHolder<CoreRefineryRecipe>> getRecipeType() {
      return TYPE;
   }

   public Component getTitle() {
      return Component.translatable("block.earthcore.core_refinery");
   }

   public int getWidth() {
      return 160;
   }

   public int getHeight() {
      return 74;
   }

   public IDrawable getIcon() {
      return this.icon;
   }

   public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<CoreRefineryRecipe> holder, IFocusGroup focuses) {
      CoreRefineryRecipe recipe = (CoreRefineryRecipe)holder.value();
      builder.addSlot(RecipeIngredientRole.INPUT, 1, 1)
         .setFluidRenderer(8000L, false, 12, 48)
         .addFluidStack((Fluid)ModFluids.IRON_NICKEL_ALLOY.get(), recipe.alloy());
      builder.addSlot(RecipeIngredientRole.INPUT, 17, 1).setFluidRenderer(8000L, false, 12, 48).addFluidStack(Fluids.WATER, recipe.water());
      List<ItemStack> inputs = new ArrayList<>();

      for (ItemStack stack : recipe.ingredient().getItems()) {
         inputs.add(stack.copyWithCount(recipe.ingredientCount()));
      }

      builder.addSlot(RecipeIngredientRole.INPUT, 38, 17).setStandardSlotBackground().addItemStacks(inputs);
      int x = 100;

      for (ItemStack result : recipe.results()) {
         builder.addSlot(RecipeIngredientRole.OUTPUT, x, 17).setOutputSlotBackground().addItemStack(result);
         x += 26;
      }
   }

   public void draw(RecipeHolder<CoreRefineryRecipe> holder, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
      CoreRefineryRecipe recipe = (CoreRefineryRecipe)holder.value();
      Font font = Minecraft.getInstance().font;
      g.fill(0, 0, 14, 50, -13158601);
      g.fill(16, 0, 30, 50, -13158601);
      this.arrow.draw(g, 64, 17);
      Component mode = Component.translatable(
         "gui.earthcore.refinery.mode", new Object[]{Component.translatable("gui.earthcore.refinery.mode." + recipe.mode().getSerializedName())}
      );
      g.drawString(font, mode, 38, 0, -12566464, false);
      g.drawString(
         font,
         Component.translatable("jei.earthcore.refinery.energy", new Object[]{recipe.energyPerTick(), recipe.energyPerTick() * recipe.time()}),
         0,
         54,
         -12566464,
         false
      );
      g.drawString(font, Component.translatable("jei.earthcore.refinery.time", new Object[]{recipe.time() / 20.0F}), 0, 64, -12566464, false);
   }
}
