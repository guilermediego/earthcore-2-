package com.example.earthcore;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootTable;
import org.slf4j.Logger;

import java.io.InputStream;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

// Lê data/<namespace>/loot_structures/*.json (qualquer mod ou datapack pode adicionar estruturas).
// Cada arquivo diz qual tabela de loot usar e quais blocos a estrutura tem:
//   "templates": modelos NBT de estrutura do jogo (a contagem de blocos é feita automaticamente)
//   "fallback_blocks": contagem estimada, usada se os modelos não forem encontrados
//   "fraction": parte da estrutura que precisa ser entregue (1.0 = tudo; 0.09 = 9%)
public final class StructureSources {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Set<String> IGNORED = Set.of(
            "minecraft:air", "minecraft:cave_air", "minecraft:void_air",
            "minecraft:structure_void", "minecraft:jigsaw", "minecraft:structure_block");

    public record Source(ResourceLocation id, ResourceKey<LootTable> lootTable, Map<Item, Integer> needs) {}

    private static MinecraftServer cachedServer;
    private static List<Source> cache = List.of();

    private StructureSources() {}

    public static synchronized List<Source> get(MinecraftServer server) {
        if (server != cachedServer) {
            cache = load(server.getResourceManager());
            cachedServer = server;
        }
        return cache;
    }

    private static List<Source> load(ResourceManager resources) {
        List<Source> result = new ArrayList<>();
        Map<ResourceLocation, Resource> files = resources.listResources("loot_structures", id -> id.getPath().endsWith(".json"));
        for (Map.Entry<ResourceLocation, Resource> entry : files.entrySet()) {
            ResourceLocation file = entry.getKey();
            String path = file.getPath().substring("loot_structures/".length(), file.getPath().length() - ".json".length());
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(file.getNamespace(), path);
            try (Reader reader = entry.getValue().openAsReader()) {
                Source source = parse(resources, id, JsonParser.parseReader(reader).getAsJsonObject());
                if (source != null) {
                    result.add(source);
                }
            } catch (Exception e) {
                LOGGER.warn("[earthcore] Não foi possível ler a estrutura {}: {}", file, e.toString());
            }
        }
        result.sort(Comparator.comparing(source -> source.id().toString()));
        return result;
    }

    private static Source parse(ResourceManager resources, ResourceLocation id, JsonObject json) {
        double fraction = json.has("fraction") ? json.get("fraction").getAsDouble() : 1.0;

        Map<String, Integer> counts = new LinkedHashMap<>();
        if (json.has("templates")) {
            for (JsonElement template : json.getAsJsonArray("templates")) {
                countTemplate(resources, ResourceLocation.parse(template.getAsString()), counts);
            }
        }
        if (counts.isEmpty() && json.has("fallback_blocks")) {
            for (Map.Entry<String, JsonElement> block : json.getAsJsonObject("fallback_blocks").entrySet()) {
                counts.merge(block.getKey(), block.getValue().getAsInt(), Integer::sum);
            }
        }

        Map<Item, Integer> needs = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            ResourceLocation blockId = ResourceLocation.parse(entry.getKey());
            if (!BuiltInRegistries.BLOCK.containsKey(blockId)) {
                continue;
            }
            Item item = BuiltInRegistries.BLOCK.get(blockId).asItem();
            if (item == Items.AIR) {
                continue; // água, fogo etc. não viram item
            }
            needs.merge(item, Math.max(1, (int) Math.ceil(entry.getValue() * fraction)), Integer::sum);
        }
        if (needs.isEmpty()) {
            return null;
        }
        return new Source(id, ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.parse(json.get("loot_table").getAsString())), needs);
    }

    // Conta os blocos de um modelo de estrutura do jogo (arquivo .nbt).
    private static void countTemplate(ResourceManager resources, ResourceLocation template, Map<String, Integer> counts) {
        ResourceLocation file = template.withPath("structure/" + template.getPath() + ".nbt");
        Optional<Resource> resource = resources.getResource(file);
        if (resource.isEmpty()) {
            LOGGER.debug("[earthcore] Modelo de estrutura não encontrado: {}", file);
            return;
        }
        try (InputStream in = resource.get().open()) {
            CompoundTag root = NbtIo.readCompressed(in, NbtAccounter.unlimitedHeap());
            ListTag palette = root.getList("palette", Tag.TAG_COMPOUND);
            if (palette.isEmpty() && root.contains("palettes", Tag.TAG_LIST)) {
                ListTag palettes = root.getList("palettes", Tag.TAG_LIST);
                if (!palettes.isEmpty()) {
                    palette = palettes.getList(0);
                }
            }
            ListTag blocks = root.getList("blocks", Tag.TAG_COMPOUND);
            for (int i = 0; i < blocks.size(); i++) {
                int state = blocks.getCompound(i).getInt("state");
                if (state < 0 || state >= palette.size()) {
                    continue;
                }
                String name = palette.getCompound(state).getString("Name");
                if (!name.isEmpty() && !IGNORED.contains(name)) {
                    counts.merge(name, 1, Integer::sum);
                }
            }
        } catch (Exception e) {
            LOGGER.warn("[earthcore] Erro ao ler o modelo {}: {}", file, e.toString());
        }
    }
}
