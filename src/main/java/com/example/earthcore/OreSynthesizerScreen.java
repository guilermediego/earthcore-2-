package com.example.earthcore;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

public class OreSynthesizerScreen extends AbstractContainerScreen<OreSynthesizerMenu> {
   private static final int BAR_Y = 18;
   private static final int BAR_ENERGY_X = 8;
   private static final int BAR_WATER_X = 22;
   private static final int GRID_X = 8;
   private static final int GRID_Y = 98;
   private static final int COLS = 9;
   private static final int ROWS = 2;
   private static final int PER_PAGE = 18;
   private int page;

   public OreSynthesizerScreen(OreSynthesizerMenu menu, Inventory inventory, Component title) {
      super(menu, inventory, title);
      this.imageWidth = 176;
      this.imageHeight = 222;
      this.inventoryLabelY = 129;
   }

   protected void init() {
      super.init();
      this.addRenderableWidget(Button.builder(Component.literal("<"), b -> this.turn(-1)).bounds(this.leftPos + 140, this.topPos + 85, 14, 11).build());
      this.addRenderableWidget(Button.builder(Component.literal(">"), b -> this.turn(1)).bounds(this.leftPos + 156, this.topPos + 85, 14, 11).build());
   }

   private int pages() {
      return Math.max(1, (((OreSynthesizerMenu)this.menu).getCompartments().size() + 18 - 1) / 18);
   }

   private void turn(int delta) {
      this.page = Math.floorMod(this.page + delta, this.pages());
   }

   protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
      int x = this.leftPos;
      int y = this.topPos;
      GuiUtil.panel(g, x, y, this.imageWidth, this.imageHeight);
      GuiUtil.slots(g, x, y, this.menu);
      GuiUtil.verticalBar(g, x + 8, y + 18, ((OreSynthesizerMenu)this.menu).getData(2), 32000, -2082257);
      GuiUtil.verticalBar(g, x + 22, y + 18, ((OreSynthesizerMenu)this.menu).getData(3), 4000, -12947488);
      GuiUtil.progressBar(g, x + 40, y + 62, 62, ((OreSynthesizerMenu)this.menu).getData(0), ((OreSynthesizerMenu)this.menu).getData(1));
      g.drawString(
         this.font,
         Component.translatable(
            "gui.earthcore.synth.parallel", new Object[]{((OreSynthesizerMenu)this.menu).getData(5), ((OreSynthesizerMenu)this.menu).getData(6)}
         ),
         x + 106,
         y + 22,
         -12566464,
         false
      );
      int status = ((OreSynthesizerMenu)this.menu).getData(4);
      Component statusText = Component.translatable("gui.earthcore.status." + status);
      int full = ((OreSynthesizerMenu)this.menu).getData(7) - 1;
      if (status == 5 && full >= 0 && full < ((OreSynthesizerMenu)this.menu).getCompartments().size()) {
         statusText = Component.translatable(
            "gui.earthcore.synth.full", new Object[]{new ItemStack(((OreSynthesizerMenu)this.menu).getCompartments().get(full).item()).getHoverName()}
         );
      }

      int color = status == 1 ? -14975190 : (status == 0 ? -12566464 : -5234656);
      g.drawString(this.font, this.font.plainSubstrByWidth(statusText.getString(), 160), x + 8, y + 76, color, false);
      g.drawString(
         this.font, Component.translatable("gui.earthcore.synth.compartments", new Object[]{this.page + 1, this.pages()}), x + 8, y + 87, -12566464, false
      );
      List<OreSynthesizerMenu.Compartment> list = ((OreSynthesizerMenu)this.menu).getCompartments();

      for (int i = 0; i < 18; i++) {
         int cx = x + 8 + i % 9 * 18;
         int cy = y + 98 + i / 9 * 18;
         int index = this.page * 18 + i;
         boolean isFull = index < list.size() && ((OreSynthesizerMenu)this.menu).countAt(index) >= 512;
         g.fill(cx - 1, cy - 1, cx + 17, cy + 17, isFull ? -5234656 : -13158601);
         g.fill(cx, cy, cx + 16, cy + 16, -7631989);
         if (index < list.size()) {
            int count = ((OreSynthesizerMenu)this.menu).countAt(index);
            ItemStack stack = new ItemStack(list.get(index).item());
            g.renderItem(stack, cx, cy);
            g.pose().pushPose();
            g.pose().translate(0.0F, 0.0F, 200.0F);
            g.pose().scale(0.5F, 0.5F, 1.0F);
            String text = String.valueOf(count);
            g.drawString(this.font, text, (cx + 17) * 2 - this.font.width(text) - 1, (cy + 12) * 2, isFull ? -43691 : -1, true);
            g.pose().popPose();
         }
      }
   }

   private int cellAt(double mouseX, double mouseY) {
      int col = (int)Math.floor((mouseX - this.leftPos - 8.0 + 1.0) / 18.0);
      int row = (int)Math.floor((mouseY - this.topPos - 98.0 + 1.0) / 18.0);
      if (col >= 0 && col < 9 && row >= 0 && row < 2) {
         int index = this.page * 18 + row * 9 + col;
         return index < ((OreSynthesizerMenu)this.menu).getCompartments().size() ? index : -1;
      } else {
         return -1;
      }
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      int index = this.cellAt(mouseX, mouseY);
      if (index >= 0 && button == 0 && this.minecraft != null && this.minecraft.gameMode != null) {
         this.minecraft.gameMode.handleInventoryButtonClick(((OreSynthesizerMenu)this.menu).containerId, index * 2 + (Screen.hasShiftDown() ? 1 : 0));
         return true;
      } else {
         return super.mouseClicked(mouseX, mouseY, button);
      }
   }

   private boolean over(int mouseX, int mouseY, int bx) {
      int x = this.leftPos + bx;
      int y = this.topPos + 18;
      return mouseX >= x && mouseX < x + 10 && mouseY >= y && mouseY < y + 52;
   }

   public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      super.render(g, mouseX, mouseY, partialTick);
      this.renderTooltip(g, mouseX, mouseY);
      int index = this.cellAt(mouseX, mouseY);
      if (index >= 0) {
         OreSynthesizerMenu.Compartment c = ((OreSynthesizerMenu)this.menu).getCompartments().get(index);
         String modId = OreCatalog.modId(c.item());
         List<Component> lines = new ArrayList<>();
         lines.add(new ItemStack(c.item()).getHoverName());
         lines.add(
            Component.translatable("gui.earthcore.synth.count", new Object[]{((OreSynthesizerMenu)this.menu).countAt(index), 512})
               .withStyle(ChatFormatting.GRAY)
         );
         lines.add(Component.translatable("gui.earthcore.synth.mod", new Object[]{OreCatalog.modName(modId), modId}).withStyle(ChatFormatting.BLUE));
         List<String> dims = new ArrayList<>();

         for (ResourceLocation dim : c.dimensions()) {
            dims.add(dim.toString());
         }

         lines.add(
            Component.translatable("gui.earthcore.synth.dimensions", new Object[]{dims.isEmpty() ? "-" : String.join(", ", dims)})
               .withStyle(ChatFormatting.DARK_GREEN)
         );
         lines.add(Component.translatable("gui.earthcore.synth.take").withStyle(ChatFormatting.DARK_GRAY));
         g.renderComponentTooltip(this.font, lines, mouseX, mouseY);
      } else if (this.over(mouseX, mouseY, 8)) {
         g.renderTooltip(
            this.font, Component.translatable("gui.earthcore.energy", new Object[]{((OreSynthesizerMenu)this.menu).getData(2), 32000}), mouseX, mouseY
         );
      } else if (this.over(mouseX, mouseY, 22)) {
         g.renderTooltip(
            this.font, Component.translatable("gui.earthcore.water", new Object[]{((OreSynthesizerMenu)this.menu).getData(3), 4000}), mouseX, mouseY
         );
      }
   }
}
