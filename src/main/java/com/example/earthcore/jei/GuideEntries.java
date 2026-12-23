package com.example.earthcore.jei;

import com.example.earthcore.ModItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

final class GuideEntries {
   private static final List<String> ITEM_SECTIONS = List.of("description", "function", "obtain", "usage", "machines", "recipes", "notes");
   private static final List<String> MACHINE_SECTIONS = List.of("description", "function", "energy", "inputs", "outputs", "upgrades", "notes");
   private static final List<String> REFINERY_SECTIONS = List.of("description", "function", "modes", "energy", "inputs", "outputs", "upgrades", "notes");

   private GuideEntries() {
   }

   private static List<GuideEntries.Entry> entries() {
      return List.of(
         new GuideEntries.Entry(
            (ItemLike)ModItems.CORE_SHARD.get(),
            ITEM_SECTIONS,
            List.of((ItemLike)ModItems.CORE_GENERATOR_ITEM.get(), (ItemLike)ModItems.ORE_SYNTHESIZER_ITEM.get())
         ),
         new GuideEntries.Entry((ItemLike)ModItems.MAGMA_HEART.get(), ITEM_SECTIONS, List.of(Items.MAGMA_BLOCK, Items.BLAZE_ROD, Items.ENDER_PEARL)),
         new GuideEntries.Entry(
            (ItemLike)ModItems.ABRASIVE.get(),
            ITEM_SECTIONS,
            List.of((ItemLike)ModItems.ORE_SYNTHESIZER_ITEM.get(), (ItemLike)ModItems.GEOTHERMAL_GENERATOR_ITEM.get())
         ),
         new GuideEntries.Entry((ItemLike)ModItems.SPEED_UPGRADE.get(), ITEM_SECTIONS, List.of()),
         new GuideEntries.Entry((ItemLike)ModItems.PRODUCTION_UPGRADE.get(), ITEM_SECTIONS, List.of()),
         new GuideEntries.Entry((ItemLike)ModItems.PARALLEL_UPGRADE.get(), ITEM_SECTIONS, List.of((ItemLike)ModItems.ORE_SYNTHESIZER_ITEM.get())),
         new GuideEntries.Entry((ItemLike)ModItems.REFINED_CORE_IRON.get(), ITEM_SECTIONS, List.of((ItemLike)ModItems.CORE_REFINERY_ITEM.get())),
         new GuideEntries.Entry((ItemLike)ModItems.REFINED_CORE_NICKEL.get(), ITEM_SECTIONS, List.of((ItemLike)ModItems.CORE_REFINERY_ITEM.get())),
         new GuideEntries.Entry((ItemLike)ModItems.NIFE_INGOT.get(), ITEM_SECTIONS, List.of((ItemLike)ModItems.CORE_REFINERY_ITEM.get())),
         new GuideEntries.Entry(
            (ItemLike)ModItems.IRON_NICKEL_ALLOY_BUCKET.get(),
            ITEM_SECTIONS,
            List.of((ItemLike)ModItems.CORE_REFINERY_ITEM.get(), (ItemLike)ModItems.CORE_GATE_ITEM.get())
         ),
         new GuideEntries.Entry((ItemLike)ModItems.CORE_GATE_ITEM.get(), ITEM_SECTIONS, List.of((ItemLike)ModItems.MAGMA_HEART.get())),
         new GuideEntries.Entry((ItemLike)ModItems.CORE_GENERATOR_ITEM.get(), MACHINE_SECTIONS, List.of((ItemLike)ModItems.CORE_SHARD.get())),
         new GuideEntries.Entry(
            (ItemLike)ModItems.ORE_SYNTHESIZER_ITEM.get(),
            MACHINE_SECTIONS,
            List.of((ItemLike)ModItems.CORE_SHARD.get(), (ItemLike)ModItems.ABRASIVE.get(), (ItemLike)ModItems.PARALLEL_UPGRADE.get())
         ),
         new GuideEntries.Entry((ItemLike)ModItems.GEOTHERMAL_GENERATOR_ITEM.get(), MACHINE_SECTIONS, List.of((ItemLike)ModItems.ABRASIVE.get())),
         new GuideEntries.Entry((ItemLike)ModItems.LOOT_EXTRACTOR_ITEM.get(), MACHINE_SECTIONS, List.of()),
         new GuideEntries.Entry(
            (ItemLike)ModItems.CORE_REFINERY_ITEM.get(),
            REFINERY_SECTIONS,
            List.of(
               Items.NETHERITE_INGOT,
               (ItemLike)ModItems.IRON_NICKEL_ALLOY_BUCKET.get(),
               (ItemLike)ModItems.REFINED_CORE_IRON.get(),
               (ItemLike)ModItems.REFINED_CORE_NICKEL.get(),
               (ItemLike)ModItems.NIFE_INGOT.get()
            )
         )
      );
   }

   static List<GuidePage> buildPages(Font font) {
      List<GuidePage> pages = new ArrayList<>();

      for (GuideEntries.Entry entry : entries()) {
         String id = BuiltInRegistries.ITEM.getKey(entry.item().asItem()).getPath();
         List<FormattedCharSequence> lines = new ArrayList<>();

         for (String section : entry.sections()) {
            if (!lines.isEmpty()) {
               lines.add(FormattedCharSequence.EMPTY);
            }

            lines.add(
               Component.translatable("guide.earthcore.heading." + section)
                  .withStyle(new ChatFormatting[]{ChatFormatting.DARK_RED, ChatFormatting.BOLD})
                  .getVisualOrderText()
            );
            lines.addAll(font.split(Component.translatable("guide.earthcore." + id + "." + section), 170));
         }

         List<List<FormattedCharSequence>> chunks = new ArrayList<>();
         List<FormattedCharSequence> current = new ArrayList<>();

         for (FormattedCharSequence line : lines) {
            if (!current.isEmpty() || line != FormattedCharSequence.EMPTY) {
               current.add(line);
               if (current.size() == 10) {
                  chunks.add(current);
                  current = new ArrayList<>();
               }
            }
         }

         if (!current.isEmpty()) {
            chunks.add(current);
         }

         List<ItemStack> related = entry.related().stream().<ItemStack>map(ItemStack::new).toList();
         ItemStack stack = new ItemStack(entry.item());

         for (int i = 0; i < chunks.size(); i++) {
            pages.add(new GuidePage(stack, related, i + 1, chunks.size(), chunks.get(i)));
         }
      }

      return pages;
   }

   private record Entry(ItemLike item, List<String> sections, List<ItemLike> related) {
   }
}
