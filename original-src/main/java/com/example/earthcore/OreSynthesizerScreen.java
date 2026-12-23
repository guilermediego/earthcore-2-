package com.example.earthcore;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class OreSynthesizerScreen extends AbstractContainerScreen<OreSynthesizerMenu> {
    private static final int BAR_Y = 18;
    private static final int BAR_ENERGY_X = 8;
    private static final int BAR_WATER_X = 22;

    public OreSynthesizerScreen(OreSynthesizerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 184;
        this.inventoryLabelY = 91;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;

        GuiUtil.panel(g, x, y, imageWidth, imageHeight);
        GuiUtil.slots(g, x, y, menu);
        GuiUtil.verticalBar(g, x + BAR_ENERGY_X, y + BAR_Y, menu.getData(2), OreSynthesizerBlockEntity.ENERGY_CAPACITY, 0xFFE03A2F);
        GuiUtil.verticalBar(g, x + BAR_WATER_X, y + BAR_Y, menu.getData(3), OreSynthesizerBlockEntity.TANK_CAPACITY, 0xFF3A6FE0);
        GuiUtil.progressBar(g, x + 68, y + 32, 30, menu.getData(0), menu.getData(1));

        int status = menu.getData(4);
        Component statusText = Component.translatable("gui.earthcore.status." + status);
        int color = status == OreSynthesizerBlockEntity.STATUS_WORKING ? 0xFF1B7F2A
                : status == OreSynthesizerBlockEntity.STATUS_IDLE ? 0xFF404040 : 0xFFB02020;
        g.drawString(font, statusText, x + 8, y + 76, color, false);
    }

    private boolean over(int mouseX, int mouseY, int bx) {
        int x = leftPos + bx;
        int y = topPos + BAR_Y;
        return mouseX >= x && mouseX < x + 10 && mouseY >= y && mouseY < y + 52;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
        if (over(mouseX, mouseY, BAR_ENERGY_X)) {
            g.renderTooltip(font, Component.translatable("gui.earthcore.energy",
                    menu.getData(2), OreSynthesizerBlockEntity.ENERGY_CAPACITY), mouseX, mouseY);
        } else if (over(mouseX, mouseY, BAR_WATER_X)) {
            g.renderTooltip(font, Component.translatable("gui.earthcore.water",
                    menu.getData(3), OreSynthesizerBlockEntity.TANK_CAPACITY), mouseX, mouseY);
        }
    }
}
