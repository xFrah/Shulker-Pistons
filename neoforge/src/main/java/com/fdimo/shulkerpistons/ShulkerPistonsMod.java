package com.fdimo.shulkerpistons;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod(Constants.MOD_ID)
public class ShulkerPistonsMod {

    public ShulkerPistonsMod(IEventBus eventBus) {
        eventBus.addListener(this::onRegister);
        eventBus.addListener(this::onBuildCreativeTab);
        CommonClass.init();
    }

    private void onRegister(RegisterEvent event) {
        event.register(Registries.BLOCK, helper -> {
            helper.register(ModRegistry.SHULKER_PISTON_ID, ModRegistry.createShulkerPistonBlock());
            helper.register(ModRegistry.STICKY_SHULKER_PISTON_ID, ModRegistry.createStickyShulkerPistonBlock());
            helper.register(ModRegistry.OBSIDIAN_SHULKER_PISTON_ID, ModRegistry.createObsidianShulkerPistonBlock());
            helper.register(ModRegistry.STICKY_OBSIDIAN_SHULKER_PISTON_ID, ModRegistry.createStickyObsidianShulkerPistonBlock());
            helper.register(ModRegistry.SHULKER_PISTON_EXTENSION_ID, ModRegistry.createShulkerPistonExtensionBlock());
            helper.register(ModRegistry.SHULKER_MOVING_BLOCK_ID, ModRegistry.createShulkerMovingBlock());
        });
        event.register(Registries.ITEM, helper -> {
            helper.register(ModRegistry.SHULKER_PISTON_ID, ModRegistry.createShulkerPistonItem());
            helper.register(ModRegistry.STICKY_SHULKER_PISTON_ID, ModRegistry.createStickyShulkerPistonItem());
            helper.register(ModRegistry.OBSIDIAN_SHULKER_PISTON_ID, ModRegistry.createObsidianShulkerPistonItem());
            helper.register(ModRegistry.STICKY_OBSIDIAN_SHULKER_PISTON_ID, ModRegistry.createStickyObsidianShulkerPistonItem());
        });
        event.register(Registries.BLOCK_ENTITY_TYPE, helper -> {
            helper.register(ModRegistry.SHULKER_PISTON_ID, ModRegistry.createShulkerPistonBlockEntityType());
            helper.register(ModRegistry.SHULKER_MOVING_BLOCK_ID, ModRegistry.createShulkerMovingBlockEntityType());
        });
    }

    private void onBuildCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.REDSTONE_BLOCKS) {
            event.accept(ModRegistry.SHULKER_PISTON_ITEM);
            event.accept(ModRegistry.STICKY_SHULKER_PISTON_ITEM);
            event.accept(ModRegistry.OBSIDIAN_SHULKER_PISTON_ITEM);
            event.accept(ModRegistry.STICKY_OBSIDIAN_SHULKER_PISTON_ITEM);
        }
    }
}
