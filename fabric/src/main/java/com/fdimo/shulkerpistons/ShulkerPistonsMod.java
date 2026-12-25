package com.fdimo.shulkerpistons;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Items;

public class ShulkerPistonsMod implements ModInitializer {

    @Override
    public void onInitialize() {
        Registry.register(BuiltInRegistries.BLOCK, ModRegistry.SHULKER_PISTON_ID, ModRegistry.createShulkerPistonBlock());
        Registry.register(BuiltInRegistries.BLOCK, ModRegistry.STICKY_SHULKER_PISTON_ID, ModRegistry.createStickyShulkerPistonBlock());
        Registry.register(BuiltInRegistries.BLOCK, ModRegistry.OBSIDIAN_SHULKER_PISTON_ID, ModRegistry.createObsidianShulkerPistonBlock());
        Registry.register(BuiltInRegistries.BLOCK, ModRegistry.STICKY_OBSIDIAN_SHULKER_PISTON_ID, ModRegistry.createStickyObsidianShulkerPistonBlock());
        Registry.register(BuiltInRegistries.BLOCK, ModRegistry.SHULKER_PISTON_EXTENSION_ID, ModRegistry.createShulkerPistonExtensionBlock());
        Registry.register(BuiltInRegistries.BLOCK, ModRegistry.SHULKER_MOVING_BLOCK_ID, ModRegistry.createShulkerMovingBlock());
        Registry.register(BuiltInRegistries.ITEM, ModRegistry.SHULKER_PISTON_ID, ModRegistry.createShulkerPistonItem());
        Registry.register(BuiltInRegistries.ITEM, ModRegistry.STICKY_SHULKER_PISTON_ID, ModRegistry.createStickyShulkerPistonItem());
        Registry.register(BuiltInRegistries.ITEM, ModRegistry.OBSIDIAN_SHULKER_PISTON_ID, ModRegistry.createObsidianShulkerPistonItem());
        Registry.register(BuiltInRegistries.ITEM, ModRegistry.STICKY_OBSIDIAN_SHULKER_PISTON_ID, ModRegistry.createStickyObsidianShulkerPistonItem());
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, ModRegistry.SHULKER_PISTON_ID, ModRegistry.createShulkerPistonBlockEntityType());
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, ModRegistry.SHULKER_MOVING_BLOCK_ID, ModRegistry.createShulkerMovingBlockEntityType());

        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.REDSTONE_BLOCKS).register(entries -> {
            entries.addAfter(Items.STICKY_PISTON, ModRegistry.SHULKER_PISTON_ITEM);
            entries.addAfter(ModRegistry.SHULKER_PISTON_ITEM, ModRegistry.STICKY_SHULKER_PISTON_ITEM);
            entries.addAfter(ModRegistry.STICKY_SHULKER_PISTON_ITEM, ModRegistry.OBSIDIAN_SHULKER_PISTON_ITEM);
            entries.addAfter(ModRegistry.OBSIDIAN_SHULKER_PISTON_ITEM, ModRegistry.STICKY_OBSIDIAN_SHULKER_PISTON_ITEM);
        });

        CommonClass.init();
    }
}
