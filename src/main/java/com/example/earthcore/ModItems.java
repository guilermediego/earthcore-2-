package com.example.earthcore;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredRegister.Items;

public class ModItems {
   public static final Items ITEMS = DeferredRegister.createItems("earthcore");
   public static final DeferredItem<BlockItem> CORE_GENERATOR_ITEM = ITEMS.registerSimpleBlockItem(ModBlocks.CORE_GENERATOR);
   public static final DeferredItem<BlockItem> ORE_SYNTHESIZER_ITEM = ITEMS.registerSimpleBlockItem(ModBlocks.ORE_SYNTHESIZER);
   public static final DeferredItem<BlockItem> GEOTHERMAL_GENERATOR_ITEM = ITEMS.registerSimpleBlockItem(ModBlocks.GEOTHERMAL_GENERATOR);
   public static final DeferredItem<BlockItem> LOOT_EXTRACTOR_ITEM = ITEMS.registerSimpleBlockItem(ModBlocks.LOOT_EXTRACTOR);
   public static final DeferredItem<BlockItem> CORE_REFINERY_ITEM = ITEMS.registerSimpleBlockItem(ModBlocks.CORE_REFINERY);
   public static final DeferredItem<BlockItem> CORE_GATE_ITEM = ITEMS.registerSimpleBlockItem(ModBlocks.CORE_GATE);
   public static final DeferredItem<BucketItem> IRON_NICKEL_ALLOY_BUCKET = ITEMS.registerItem(
      "iron_nickel_alloy_bucket",
      props -> new BucketItem((Fluid)ModFluids.IRON_NICKEL_ALLOY.get(), props.craftRemainder(net.minecraft.world.item.Items.BUCKET).stacksTo(1))
   );
   public static final DeferredItem<Item> CORE_SHARD = ITEMS.registerSimpleItem("core_shard", new Properties().fireResistant());
   public static final DeferredItem<Item> ABRASIVE = ITEMS.registerSimpleItem("abrasive");
   public static final DeferredItem<Item> SPEED_UPGRADE = ITEMS.registerSimpleItem("speed_upgrade");
   public static final DeferredItem<Item> PRODUCTION_UPGRADE = ITEMS.registerSimpleItem("production_upgrade");
   public static final DeferredItem<Item> MAGMA_HEART = ITEMS.registerSimpleItem("magma_heart", new Properties().fireResistant());
   public static final DeferredItem<Item> PARALLEL_UPGRADE = ITEMS.registerSimpleItem("parallel_upgrade");
   public static final DeferredItem<Item> REFINED_CORE_IRON = ITEMS.registerSimpleItem("refined_core_iron", new Properties().fireResistant());
   public static final DeferredItem<Item> REFINED_CORE_NICKEL = ITEMS.registerSimpleItem("refined_core_nickel", new Properties().fireResistant());
   public static final DeferredItem<Item> NIFE_INGOT = ITEMS.registerSimpleItem("nife_ingot", new Properties().fireResistant());
}
