package com.example.earthcore.jei;

import com.example.earthcore.ModItems;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

public class GuideCategory implements IRecipeCategory<GuidePage> {
   public static final RecipeType<GuidePage> TYPE = RecipeType.create("earthcore", "guide", GuidePage.class);
   public static final int WIDTH = 170;
   public static final int HEIGHT = 128;
   public static final int TEXT_TOP = 24;
   public static final int LINE_HEIGHT = 10;
   public static final int LINES_PER_PAGE = 10;
   private final IDrawable icon;

   public GuideCategory(IGuiHelper gui) {
      this.icon = gui.createDrawableItemStack(new ItemStack((ItemLike)ModItems.CORE_SHARD.get()));
   }

   public RecipeType<GuidePage> getRecipeType() {
      return TYPE;
   }

   public Component getTitle() {
      return Component.translatable("jei.earthcore.guide");
   }

   public int getWidth() {
      return 170;
   }

   public int getHeight() {
      return 128;
   }

   public IDrawable getIcon() {
      return this.icon;
   }

   public void setRecipe(IRecipeLayoutBuilder builder, GuidePage page, IFocusGroup focuses) {
      builder.addSlot(RecipeIngredientRole.OUTPUT, 1, 1).setStandardSlotBackground().addItemStack(page.stack());
      builder.addInvisibleIngredients(RecipeIngredientRole.INPUT).addItemStack(page.stack());
      if (!page.related().isEmpty()) {
         builder.addInvisibleIngredients(RecipeIngredientRole.INPUT).addItemStacks(page.related());
      }
   }

   public void draw(GuidePage page, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
      Font font = Minecraft.getInstance().font;
      g.fill(0, 20, 170, 21, -7631989);
      Component name = page.stack().getHoverName().copy().withStyle(ChatFormatting.BOLD);
      g.drawString(font, font.plainSubstrByWidth(name.getString(), 120), 22, 2, -13948117, false);
      g.drawString(font, Component.translatable("jei.earthcore.guide.short"), 22, 11, -7710165, false);
      String counter = page.page() + "/" + page.pages();
      g.drawString(font, counter, 170 - font.width(counter), 2, -10461088, false);
      int y = 24;

      for (FormattedCharSequence line : page.lines()) {
         g.drawString(font, line, 0, y, -12566464, false);
         y += 10;
      }
   }
}
