package com.example.earthcore;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.fml.ModList;

public final class OreCatalog {
   private static final ResourceKey<LootTable> TABLE_OVERWORLD = tableKey("ore_synth");
   private static final ResourceKey<LootTable> TABLE_NETHER = tableKey("ore_synth_nether");
   private static final ResourceKey<LootTable> TABLE_END = tableKey("ore_synth_end");
   private static final TagKey<Item> ORES = TagKey.create(Registries.ITEM, ResourceLocation.parse("c:ores"));
   private static final TagKey<Block> ORE_BLOCKS = TagKey.create(Registries.BLOCK, ResourceLocation.parse("c:ores"));
   private static final TagKey<Item> DEEPSLATE_ORES = TagKey.create(Registries.ITEM, ResourceLocation.parse("c:ores_in_ground/deepslate"));
   private static final TagKey<Item> NETHERRACK_ORES = TagKey.create(Registries.ITEM, ResourceLocation.parse("c:ores_in_ground/netherrack"));
   private static final TagKey<Item> ORIGIN_OVERWORLD = originTag("allthemodium");
   private static final TagKey<Item> ORIGIN_NETHER = originTag("vibranium");
   private static final TagKey<Item> ORIGIN_END = originTag("unobtainium");
   private static final Map<ResourceKey<Level>, List<Item>> CACHE = new HashMap<>();
   private static final Map<Item, List<ResourceLocation>> DIMENSIONS = new HashMap<>();
   private static Object cacheOwner;

   private OreCatalog() {
   }

   private static ResourceKey<LootTable> tableKey(String name) {
      return ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath("earthcore", "machines/" + name));
   }

   private static TagKey<Item> originTag(String name) {
      return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("earthcore", "synth/" + name));
   }

   public static ResourceKey<LootTable> tableFor(MinecraftServer server, ResourceKey<Level> dimension) {
      ResourceLocation id = dimension.location();
      ResourceKey<LootTable> custom = tableKey("ore_synth/" + id.getNamespace() + "/" + id.getPath());
      if (server.reloadableRegistries().getLootTable(custom) != LootTable.EMPTY) {
         return custom;
      } else {
         // Sem tabela própria, uma dimensão desconhecida não herda os minérios do Overworld.
         return dimension == Level.OVERWORLD ? TABLE_OVERWORLD
            : (dimension == Level.NETHER ? TABLE_NETHER : (dimension == Level.END ? TABLE_END : custom));
      }
   }

   public static synchronized List<Item> oresFor(MinecraftServer server, ResourceKey<Level> dimension) {
      refreshIfReloaded(server);
      return CACHE.computeIfAbsent(dimension, dim -> scan(server, (ResourceKey<Level>)dim));
   }

   public static synchronized List<ResourceLocation> dimensionsOf(MinecraftServer server, Item item) {
      refreshIfReloaded(server);
      if (DIMENSIONS.isEmpty()) {
         for (ResourceKey<Level> dim : server.levelKeys()) {
            for (Item ore : oresFor(server, dim)) {
               DIMENSIONS.computeIfAbsent(ore, k -> new ArrayList<>()).add(dim.location());
            }
         }
      }

      return DIMENSIONS.getOrDefault(item, List.of());
   }

   public static boolean isAllowed(ItemStack stack, ResourceKey<Level> dimension) {
      if (dimension == Level.OVERWORLD || dimension == Level.NETHER || dimension == Level.END) {
         // Origem conhecida (Allthemodium) vale mais que as tags genéricas.
         ResourceKey<Level> origin = stack.is(ORIGIN_OVERWORLD) ? Level.OVERWORLD
            : stack.is(ORIGIN_NETHER) ? Level.NETHER : stack.is(ORIGIN_END) ? Level.END : null;
         if (origin != null) {
            return dimension == origin;
         }
      }

      if (stack.is(DEEPSLATE_ORES)) {
         return false;
      } else {
         boolean netherOre = stack.is(NETHERRACK_ORES);
         return dimension == Level.NETHER ? netherOre : !netherOre;
      }
   }

   public static boolean isOre(Item item) {
      return item.builtInRegistryHolder().is(ORES) ? true : item instanceof BlockItem blockItem && blockItem.getBlock().builtInRegistryHolder().is(ORE_BLOCKS);
   }

   public static String modId(Item item) {
      return BuiltInRegistries.ITEM.getKey(item).getNamespace();
   }

   public static String modName(String modId) {
      return ModList.get().getModContainerById(modId).map(container -> container.getModInfo().getDisplayName()).orElse(modId);
   }

   private static void refreshIfReloaded(MinecraftServer server) {
      Object owner = server.reloadableRegistries();
      if (owner != cacheOwner) {
         cacheOwner = owner;
         CACHE.clear();
         DIMENSIONS.clear();
      }
   }

   private static List<Item> scan(MinecraftServer server, ResourceKey<Level> dimension) {
      LootTable table = server.reloadableRegistries().getLootTable(tableFor(server, dimension));
      Set<Item> found = new LinkedHashSet<>();
      LootTable.DIRECT_CODEC
         .encodeStart(server.registryAccess().createSerializationContext(JsonOps.INSTANCE), table)
         .result()
         .ifPresent(json -> collect(json, found, dimension));
      return List.copyOf(found);
   }

   private static void collect(JsonElement json, Set<Item> found, ResourceKey<Level> dimension) {
      if (json instanceof JsonArray array) {
         array.forEach(element -> collect(element, found, dimension));
      } else if (json instanceof JsonObject object) {
         String type = object.has("type") && object.get("type").isJsonPrimitive() ? object.get("type").getAsString() : "";
         String name = object.has("name") && object.get("name").isJsonPrimitive() ? object.get("name").getAsString() : null;
         if (name != null && type.equals("minecraft:item")) {
            ResourceLocation id = ResourceLocation.tryParse(name);
            if (id != null) {
               BuiltInRegistries.ITEM.getOptional(id).ifPresent(item -> add(item, found, dimension, true));
            }
         } else if (name != null && type.equals("minecraft:tag")) {
            ResourceLocation id = ResourceLocation.tryParse(name);
            if (id != null) {
               TagKey<Item> tag = TagKey.create(Registries.ITEM, id);

               for (Holder<Item> holder : BuiltInRegistries.ITEM.getTagOrEmpty(tag)) {
                  add((Item)holder.value(), found, dimension, false);
               }
            }
         }

         for (Entry<String, JsonElement> entry : object.entrySet()) {
            JsonElement value = entry.getValue();
            if (value.isJsonArray() || value.isJsonObject()) {
               collect(value, found, dimension);
            }
         }
      }
   }

   private static void add(Item item, Set<Item> found, ResourceKey<Level> dimension, boolean explicit) {
      if (item != null && item != Items.AIR) {
         if ((explicit || isOre(item)) && isAllowed(new ItemStack(item), dimension)) {
            found.add(item);
         }
      }
   }
}
