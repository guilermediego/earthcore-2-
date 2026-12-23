package com.example.earthcore;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class LootExtractorScreen extends AbstractContainerScreen<LootExtractorMenu> {
    private static final int CELL_X = 8;
    private static final int CELL_Y = 70;

    public LootExtractorScreen(LootExtractorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 196;
        this.inventoryLabelY = 102;
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(Button.builder(Component.literal("<"), button -> press(0))
                .bounds(leftPos + 8, topPos + 16, 14, 12).build());
        addRenderableWidget(Button.builder(Component.literal(">"), button -> press(1))
                .bounds(leftPos + 100, topPos + 16, 14, 12).build());
    }

    private void press(int id) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }

    private static String compact(int n) {
        if (n < 1000) return Integer.toString(n);
        if (n < 10000) return String.format("%.1fk", n / 1000.0);
        if (n < 1000000) return (n / 1000) + "k";
        return String.format("%.1fM", n / 1000000.0);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;

        GuiUtil.panel(g, x, y, imageWidth, imageHeight);
        GuiUtil.slots(g, x, y, menu);

        // Nome da estrutura escolhida
        String name = font.plainSubstrByWidth(menu.structureName().getString(), 72);
        g.drawString(font, name, x + 26, y + 18, 0xFF404040, false);

        int status = menu.getData(2);
        boolean activating = status == LootExtractorBlockEntity.STATUS_ACTIVATING;
        if (activating) {
            int required = Math.max(1, menu.getRequired());
            int scaled = (int) (1000L * Math.max(0, menu.getDelivered()) / required);
            GuiUtil.progressBar(g, x + 28, y + 36, 80, scaled, 1000);
        } else {
            GuiUtil.progressBar(g, x + 28, y + 36, 80, menu.getData(0), menu.getData(1));
        }

        // Blocos que ainda faltam (os 6 maiores)
        for (int r = 0; r < LootExtractorBlockEntity.ROWS; r++) {
            int cx = x + CELL_X + r * 18;
            int cy = y + CELL_Y;
            g.fill(cx - 1, cy - 1, cx + 17, cy + 17, 0xFF373737);
            g.fill(cx, cy, cx + 16, cy + 16, 0xFF8B8B8B);
            ItemStack stack = menu.rowStack(r);
            if (!stack.isEmpty()) {
                g.renderItem(stack, cx, cy);
                g.renderItemDecorations(font, stack, cx, cy, compact(menu.rowRemaining(r)));
            }
        }

        // Texto de estado
        if (activating) {
            int required = Math.max(1, menu.getRequired());
            String percent = String.format("%.1f", 100.0 * Math.max(0, menu.getDelivered()) / required);
            g.drawString(font, Component.translatable("gui.earthcore.loot.activating", percent), x + 8, y + 92, 0xFFB07A00, false);
        } else {
            int color = status == LootExtractorBlockEntity.STATUS_IDLE ? 0xFF404040
                    : status == LootExtractorBlockEntity.STATUS_FULL ? 0xFFB02020 : 0xFF1B7F2A;
            g.drawString(font, Component.translatable("gui.earthcore.loot.status." + status), x + 8, y + 92, color, false);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);

        for (int r = 0; r < LootExtractorBlockEntity.ROWS; r++) {
            int cx = leftPos + CELL_X + r * 18;
            int cy = topPos + CELL_Y;
            ItemStack stack = menu.rowStack(r);
            if (!stack.isEmpty() && mouseX >= cx && mouseX < cx + 16 && mouseY >= cy && mouseY < cy + 16) {
                g.renderComponentTooltip(font, List.of(stack.getHoverName(),
                        Component.translatable("gui.earthcore.loot.missing", menu.rowRemaining(r))), mouseX, mouseY);
            }
        }
        if (menu.getData(2) == LootExtractorBlockEntity.STATUS_ACTIVATING
                && mouseX >= leftPos + 28 && mouseX < leftPos + 108
                && mouseY >= topPos + 36 && mouseY < topPos + 46) {
            g.renderTooltip(font, Component.literal(String.format("%,d / %,d", menu.getDelivered(), menu.getRequired())), mouseX, mouseY);
        }
    }
}
