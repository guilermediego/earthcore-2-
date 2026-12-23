package com.example.earthcore;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

// Minério de Meteorito: só é registrado se o AE2 ou o SCC estiver instalado.
public final class MeteoriteContent {
    public static DeferredBlock<MeteoriteOreBlock> BLOCK;
    public static DeferredItem<BlockItem> ITEM;
    public static DeferredHolder<BlockEntityType<?>, BlockEntityType<MeteoriteOreBlockEntity>> BLOCK_ENTITY;
    public static DeferredHolder<MenuType<?>, MenuType<MeteoriteOreMenu>> MENU;

    private MeteoriteContent() {}

    public static boolean available() {
        return ModList.get().isLoaded("ae2") || ModList.get().isLoaded("scc");
    }

    public static void register() {
        if (!available()) {
            return;
        }
        BLOCK = ModBlocks.BLOCKS.registerBlock("meteorite_ore", MeteoriteOreBlock::new,
                BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(5.0F, 6.0F).requiresCorrectToolForDrops());
        ITEM = ModItems.ITEMS.registerSimpleBlockItem(BLOCK);
        BLOCK_ENTITY = ModBlockEntities.BLOCK_ENTITIES.register("meteorite_ore",
                () -> BlockEntityType.Builder.of(MeteoriteOreBlockEntity::new, BLOCK.get()).build(null));
        MENU = ModMenus.MENUS.register("meteorite_ore", () -> IMenuTypeExtension.create(MeteoriteOreMenu::new));
    }
}
