package com.example.earthcore;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;

final class GuiUtil {
    private GuiUtil() {}

    static void panel(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, 0xFF373737);
        g.fill(x + 2, y + 2, x + w - 2, y + h - 2, 0xFFC6C6C6);
    }

    // Desenha o fundo de todos os slots; slots de upgrade ganham borda colorida.
    static void slots(GuiGraphics g, int x, int y, AbstractContainerMenu menu) {
        for (Slot slot : menu.slots) {
            int border = 0xFF373737;
            if (slot instanceof UpgradeSlot upgrade) {
                border = upgrade.kind == 0 ? 0xFF3A6FE0 : 0xFF3FB950;
            }
            g.fill(x + slot.x - 1, y + slot.y - 1, x + slot.x + 17, y + slot.y + 17, border);
            g.fill(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, 0xFF8B8B8B);
        }
    }

    static void verticalBar(GuiGraphics g, int bx, int by, int value, int capacity, int color) {
        g.fill(bx, by, bx + 10, by + 52, 0xFF373737);
        g.fill(bx + 1, by + 1, bx + 9, by + 51, 0xFF1E1E1E);
        int h = 50 * Math.min(value, capacity) / capacity;
        g.fill(bx + 1, by + 51 - h, bx + 9, by + 51, color);
    }

    static void progressBar(GuiGraphics g, int bx, int by, int width, int value, int max) {
        int safeMax = Math.max(1, max);
        int fill = (width - 2) * Math.min(value, safeMax) / safeMax;
        g.fill(bx, by, bx + width, by + 10, 0xFF373737);
        g.fill(bx + 1, by + 1, bx + width - 1, by + 9, 0xFF8B8B8B);
        g.fill(bx + 1, by + 1, bx + 1 + fill, by + 9, 0xFF3FB950);
    }
}
