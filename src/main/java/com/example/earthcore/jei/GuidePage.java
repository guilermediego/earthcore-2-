package com.example.earthcore.jei;

import java.util.List;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

public record GuidePage(ItemStack stack, List<ItemStack> related, int page, int pages, List<FormattedCharSequence> lines) {
}
