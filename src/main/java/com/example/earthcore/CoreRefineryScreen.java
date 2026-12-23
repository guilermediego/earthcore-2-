package com.example.earthcore;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

public class CoreRefineryScreen extends AbstractContainerScreen<CoreRefineryMenu> {
   private static final int BAR_Y = 18;
   private static final int BAR_ALLOY_X = 8;
   private static final int BAR_WATER_X = 22;
   private static final int BAR_ENERGY_X = 36;
   private static final int PROGRESS_X = 78;
   private static final int PROGRESS_Y = 22;
   private static final int PROGRESS_W = 46;
   private Button modeButton;

   public CoreRefineryScreen(CoreRefineryMenu menu, Inventory inventory, Component title) {
      super(menu, inventory, title);
      this.imageWidth = 176;
      this.imageHeight = 194;
      this.inventoryLabelY = 101;
   }

   protected void init() {
      super.init();
      this.modeButton = (Button)this.addRenderableWidget(Button.builder(this.modeLabel(), button -> {
         if (this.minecraft != null && this.minecraft.gameMode != null) {
            this.minecraft.gameMode.handleInventoryButtonClick(((CoreRefineryMenu)this.menu).containerId, 0);
         }
      }).bounds(this.leftPos + 50, this.topPos + 74, 118, 14).build());
   }

   private Component modeLabel() {
      return Component.translatable(
         "gui.earthcore.refinery.mode",
         new Object[]{Component.translatable("gui.earthcore.refinery.mode." + ((CoreRefineryMenu)this.menu).getMode().getSerializedName())}
      );
   }

   protected void containerTick() {
      super.containerTick();
      this.modeButton.setMessage(this.modeLabel());
   }

   protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
      int x = this.leftPos;
      int y = this.topPos;
      GuiUtil.panel(g, x, y, this.imageWidth, this.imageHeight);
      GuiUtil.slots(g, x, y, this.menu);
      GuiUtil.verticalBar(g, x + 8, y + 18, ((CoreRefineryMenu)this.menu).getData(3), 8000, -2522581);
      GuiUtil.verticalBar(g, x + 22, y + 18, ((CoreRefineryMenu)this.menu).getData(4), 8000, -12947488);
      GuiUtil.verticalBar(g, x + 36, y + 18, ((CoreRefineryMenu)this.menu).getData(2), 32000, -2082257);
      GuiUtil.progressBar(g, x + 78, y + 22, 46, ((CoreRefineryMenu)this.menu).getData(0), ((CoreRefineryMenu)this.menu).getData(1));
      boolean nife = ((CoreRefineryMenu)this.menu).getMode() == CoreRefineryRecipe.Mode.NIFE;
      g.fill(x + 78 - 1, y + 37, x + 78 + 46 + 1, y + 57, nife ? -10589362 : -7710165);
      if (nife) {
         g.renderItem(new ItemStack((ItemLike)ModItems.NIFE_INGOT.get()), x + 78 + 15, y + 39);
      } else {
         g.renderItem(new ItemStack((ItemLike)ModItems.REFINED_CORE_IRON.get()), x + 78 + 4, y + 39);
         g.renderItem(new ItemStack((ItemLike)ModItems.REFINED_CORE_NICKEL.get()), x + 78 + 26, y + 39);
      }

      int status = ((CoreRefineryMenu)this.menu).getData(6);
      int color = status == 1 ? -14975190 : -5234656;
      g.drawString(this.font, Component.translatable("gui.earthcore.refinery.status." + status), x + 8, y + 91, color, false);
   }

   private boolean overBar(int mouseX, int mouseY, int bx) {
      int x = this.leftPos + bx;
      int y = this.topPos + 18;
      return mouseX >= x && mouseX < x + 10 && mouseY >= y && mouseY < y + 52;
   }

   public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      super.render(g, mouseX, mouseY, partialTick);
      this.renderTooltip(g, mouseX, mouseY);
      if (this.overBar(mouseX, mouseY, 8)) {
         g.renderTooltip(this.font, Component.translatable("gui.earthcore.alloy", new Object[]{((CoreRefineryMenu)this.menu).getData(3), 8000}), mouseX, mouseY);
      } else if (this.overBar(mouseX, mouseY, 22)) {
         g.renderTooltip(this.font, Component.translatable("gui.earthcore.water", new Object[]{((CoreRefineryMenu)this.menu).getData(4), 8000}), mouseX, mouseY);
      } else if (this.overBar(mouseX, mouseY, 36)) {
         g.renderTooltip(
            this.font, Component.translatable("gui.earthcore.energy", new Object[]{((CoreRefineryMenu)this.menu).getData(2), 32000}), mouseX, mouseY
         );
      } else if (mouseX >= this.leftPos + 78 && mouseX < this.leftPos + 78 + 46 && mouseY >= this.topPos + 22 && mouseY < this.topPos + 22 + 10) {
         g.renderTooltip(
            this.font,
            Component.translatable(
               "gui.earthcore.refinery.progress",
               new Object[]{((CoreRefineryMenu)this.menu).getData(0), ((CoreRefineryMenu)this.menu).getData(1), ((CoreRefineryMenu)this.menu).getData(7)}
            ),
            mouseX,
            mouseY
         );
      }
   }
}
