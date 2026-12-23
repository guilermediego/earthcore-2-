package com.example.earthcore;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class CoreGeneratorScreen extends AbstractContainerScreen<CoreGeneratorMenu> {
    public CoreGeneratorScreen(CoreGeneratorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;

        GuiUtil.panel(g, x, y, imageWidth, imageHeight);
        GuiUtil.slots(g, x, y, menu);
        GuiUtil.progressBar(g, x + 30, y + 24, 72, menu.getData(0), menu.getData(1));

        boolean full = menu.getData(2) == 1;
        Component status = Component.translatable("gui.earthcore.gen_status." + (full ? 1 : 0));
        g.drawString(font, status, x + 72, y + 46, full ? 0xFFB02020 : 0xFF1B7F2A, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
    }
}
