package com.example.earthcore;

import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

// Slot de upgrade. kind 0 = velocidade (azul), 1 = produção (verde).
public class UpgradeSlot extends SlotItemHandler {
    public final int kind;

    public UpgradeSlot(IItemHandler handler, int index, int x, int y, int kind) {
        super(handler, index, x, y);
        this.kind = kind;
    }
}
