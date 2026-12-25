package com.fdimo.shulkerpistons;

import com.fdimo.shulkerpistons.block.ShulkerMovingBlock;
import com.fdimo.shulkerpistons.block.ShulkerPistonBlock;
import com.fdimo.shulkerpistons.block.ShulkerPistonExtensionBlock;
import com.fdimo.shulkerpistons.block.entity.ShulkerMovingBlockEntity;
import com.fdimo.shulkerpistons.block.entity.ShulkerPistonBlockEntity;
import com.fdimo.shulkerpistons.compat.VersionCompat;
import com.fdimo.shulkerpistons.platform.Services;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

public final class ModRegistry {

    public static final Identifier SHULKER_PISTON_ID = VersionCompat.id("shulker_piston");
    public static final Identifier STICKY_SHULKER_PISTON_ID = VersionCompat.id("sticky_shulker_piston");
    public static final Identifier OBSIDIAN_SHULKER_PISTON_ID = VersionCompat.id("obsidian_shulker_piston");
    public static final Identifier STICKY_OBSIDIAN_SHULKER_PISTON_ID = VersionCompat.id("sticky_obsidian_shulker_piston");
    public static final Identifier SHULKER_PISTON_EXTENSION_ID = VersionCompat.id("shulker_piston_extension");
    public static final Identifier SHULKER_MOVING_BLOCK_ID = VersionCompat.id("shulker_moving_block");

    public static ShulkerPistonBlock SHULKER_PISTON_BLOCK;
    public static ShulkerPistonBlock STICKY_SHULKER_PISTON_BLOCK;
    public static ShulkerPistonBlock OBSIDIAN_SHULKER_PISTON_BLOCK;
    public static ShulkerPistonBlock STICKY_OBSIDIAN_SHULKER_PISTON_BLOCK;
    public static ShulkerPistonExtensionBlock SHULKER_PISTON_EXTENSION_BLOCK;
    public static ShulkerMovingBlock SHULKER_MOVING_BLOCK;
    public static BlockItem SHULKER_PISTON_ITEM;
    public static BlockItem STICKY_SHULKER_PISTON_ITEM;
    public static BlockItem OBSIDIAN_SHULKER_PISTON_ITEM;
    public static BlockItem STICKY_OBSIDIAN_SHULKER_PISTON_ITEM;
    public static BlockEntityType<ShulkerPistonBlockEntity> SHULKER_PISTON_BLOCK_ENTITY;
    public static BlockEntityType<ShulkerMovingBlockEntity> SHULKER_MOVING_BLOCK_ENTITY;

    private ModRegistry() {
    }

    private static BlockBehaviour.Properties createPistonProperties(String name, MapColor mapColor) {
        BlockBehaviour.StatePredicate closedPredicate = (state, level, pos) ->
                !(level.getBlockEntity(pos) instanceof ShulkerPistonBlockEntity be) || be.isClosed();

        return VersionCompat.blockProperties(name)
                .mapColor(mapColor)
                .strength(1.5F)
                .dynamicShape()
                .noOcclusion()
                .isRedstoneConductor((state, level, pos) -> false)
                .isSuffocating(closedPredicate)
                .isViewBlocking((state, level, pos, aabb) -> closedPredicate.test(state, level, pos))
                .pushReaction(VersionCompat.immovablePushReaction());
    }

    public static ShulkerPistonBlock createShulkerPistonBlock() {
        SHULKER_PISTON_BLOCK = new ShulkerPistonBlock(false, 1, createPistonProperties("shulker_piston", MapColor.SAND));
        return SHULKER_PISTON_BLOCK;
    }

    public static ShulkerPistonBlock createStickyShulkerPistonBlock() {
        STICKY_SHULKER_PISTON_BLOCK = new ShulkerPistonBlock(true, 1, createPistonProperties("sticky_shulker_piston", MapColor.SAND));
        return STICKY_SHULKER_PISTON_BLOCK;
    }

    public static ShulkerPistonBlock createObsidianShulkerPistonBlock() {
        OBSIDIAN_SHULKER_PISTON_BLOCK = new ShulkerPistonBlock(false, 2, createPistonProperties("obsidian_shulker_piston", MapColor.COLOR_BLACK));
        return OBSIDIAN_SHULKER_PISTON_BLOCK;
    }

    public static ShulkerPistonBlock createStickyObsidianShulkerPistonBlock() {
        STICKY_OBSIDIAN_SHULKER_PISTON_BLOCK = new ShulkerPistonBlock(true, 2, createPistonProperties("sticky_obsidian_shulker_piston", MapColor.COLOR_BLACK));
        return STICKY_OBSIDIAN_SHULKER_PISTON_BLOCK;
    }

    public static ShulkerPistonExtensionBlock createShulkerPistonExtensionBlock() {
        BlockBehaviour.Properties properties = VersionCompat.blockProperties("shulker_piston_extension")
                .mapColor(MapColor.COLOR_PURPLE)
                .strength(1.5F)
                .dynamicShape()
                .noOcclusion()
                .noLootTable()
                .isRedstoneConductor((state, level, pos) -> false)
                .isSuffocating((state, level, pos) -> false)
                .isViewBlocking((state, level, pos, aabb) -> false)
                .pushReaction(VersionCompat.immovablePushReaction());

        SHULKER_PISTON_EXTENSION_BLOCK = new ShulkerPistonExtensionBlock(properties);
        return SHULKER_PISTON_EXTENSION_BLOCK;
    }

    public static ShulkerMovingBlock createShulkerMovingBlock() {
        BlockBehaviour.Properties properties = VersionCompat.blockProperties("shulker_moving_block")
                .mapColor(MapColor.STONE)
                .forceSolidOn()
                .strength(-1.0F)
                .dynamicShape()
                .noLootTable()
                .noOcclusion()
                .isRedstoneConductor((state, level, pos) -> false)
                .isSuffocating((state, level, pos) -> false)
                .isViewBlocking((state, level, pos, aabb) -> false)
                .pushReaction(VersionCompat.immovablePushReaction());

        SHULKER_MOVING_BLOCK = new ShulkerMovingBlock(properties);
        return SHULKER_MOVING_BLOCK;
    }

    public static BlockItem createShulkerPistonItem() {
        SHULKER_PISTON_ITEM = Services.PLATFORM.createShulkerPistonBlockItem(SHULKER_PISTON_BLOCK, VersionCompat.itemProperties("shulker_piston"));
        return SHULKER_PISTON_ITEM;
    }

    public static BlockItem createStickyShulkerPistonItem() {
        STICKY_SHULKER_PISTON_ITEM = Services.PLATFORM.createShulkerPistonBlockItem(STICKY_SHULKER_PISTON_BLOCK, VersionCompat.itemProperties("sticky_shulker_piston"));
        return STICKY_SHULKER_PISTON_ITEM;
    }

    public static BlockItem createObsidianShulkerPistonItem() {
        OBSIDIAN_SHULKER_PISTON_ITEM = Services.PLATFORM.createShulkerPistonBlockItem(OBSIDIAN_SHULKER_PISTON_BLOCK, VersionCompat.itemProperties("obsidian_shulker_piston"));
        return OBSIDIAN_SHULKER_PISTON_ITEM;
    }

    public static BlockItem createStickyObsidianShulkerPistonItem() {
        STICKY_OBSIDIAN_SHULKER_PISTON_ITEM = Services.PLATFORM.createShulkerPistonBlockItem(STICKY_OBSIDIAN_SHULKER_PISTON_BLOCK, VersionCompat.itemProperties("sticky_obsidian_shulker_piston"));
        return STICKY_OBSIDIAN_SHULKER_PISTON_ITEM;
    }

    public static BlockEntityType<ShulkerPistonBlockEntity> createShulkerPistonBlockEntityType() {
        SHULKER_PISTON_BLOCK_ENTITY = Services.PLATFORM.createBlockEntityType(
                ShulkerPistonBlockEntity::new,
                SHULKER_PISTON_BLOCK,
                STICKY_SHULKER_PISTON_BLOCK,
                OBSIDIAN_SHULKER_PISTON_BLOCK,
                STICKY_OBSIDIAN_SHULKER_PISTON_BLOCK
        );
        return SHULKER_PISTON_BLOCK_ENTITY;
    }

    public static BlockEntityType<ShulkerMovingBlockEntity> createShulkerMovingBlockEntityType() {
        SHULKER_MOVING_BLOCK_ENTITY = Services.PLATFORM.createBlockEntityType(ShulkerMovingBlockEntity::new, SHULKER_MOVING_BLOCK);
        return SHULKER_MOVING_BLOCK_ENTITY;
    }
}
