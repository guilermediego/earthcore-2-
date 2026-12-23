package com.example.earthcore;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class GeothermalGeneratorScreen extends AbstractContainerScreen<GeothermalGeneratorMenu> {
    private static final int BAR_X = 8;
    private static final int BAR_Y = 18;

    public GeothermalGeneratorScreen(GeothermalGeneratorMenu menu, Inventory inventory, Component title) {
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
        GuiUtil.verticalBar(g, x + BAR_X, y + BAR_Y, menu.getData(3), GeothermalGeneratorBlockEntity.BUFFER, 0xFFE03A2F);
        GuiUtil.progressBar(g, x + 52, y + 28, 70, menu.getData(1), menu.getData(2));

        int status = menu.getData(5);
        int color = status == GeothermalGeneratorBlockEntity.STATUS_DIGGING ? 0xFF1B7F2A
                : status == GeothermalGeneratorBlockEntity.STATUS_MAX_DEPTH ? 0xFFB07A00 : 0xFFB02020;
        g.drawString(font, Component.translatable("gui.earthcore.geo.status." + status), x + 72, y + 42, color, false);
        g.drawString(font, Component.translatable("gui.earthcore.geo.depth", menu.getData(0)), x + 72, y + 52, 0xFF404040, false);
        g.drawString(font, Component.translatable("gui.earthcore.geo.output", menu.getData(4)), x + 72, y + 62, 0xFF404040, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
        int bx = leftPos + BAR_X;
        int by = topPos + BAR_Y;
        if (mouseX >= bx && mouseX < bx + 10 && mouseY >= by && mouseY < by + 52) {
            g.renderTooltip(font, Component.translatable("gui.earthcore.energy",
                    menu.getData(3), GeothermalGeneratorBlockEntity.BUFFER), mouseX, mouseY);
        }
    }
}
