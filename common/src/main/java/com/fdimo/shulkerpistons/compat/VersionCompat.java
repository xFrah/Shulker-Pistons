package com.fdimo.shulkerpistons.compat;

import com.fdimo.shulkerpistons.Constants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class VersionCompat {

    private VersionCompat() {
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(Constants.MOD_ID, path);
    }

    public static BlockBehaviour.Properties blockProperties(String name) {
        return BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, id(name)));
    }

    public static Item.Properties itemProperties(String name) {
        return new Item.Properties()
                .setId(ResourceKey.create(Registries.ITEM, id(name)))
                .useBlockDescriptionPrefix();
    }

    public static PushReaction immovablePushReaction() {
        return PushReaction.IMMOVEABLE;
    }

    public static boolean isNormalPushReaction(BlockState state) {
        return state.getPistonPushReaction() == PushReaction.PUSH_PULL;
    }

    public static boolean isIgnoredByPiston(Entity entity) {
        return entity.getPistonPushReaction() == PushReaction.IGNORE_ENTITY;
    }

    public static void markVelocityDirty(Entity entity) {
        entity.needsSync = true;
    }

    public static boolean isClientSide(Level level) {
        return level.isClientSide();
    }

    public static boolean isClientSide(BlockGetter level) {
        return level instanceof Level lvl && lvl.isClientSide();
    }

    public static void updateNeighbors(Level level, BlockPos pos, Block block) {
        level.updateNeighborsAt(pos, block);
    }

    public static void notifyNeighborChanged(Level level, BlockPos pos, Block block) {
        level.neighborChanged(pos, block, null);
    }

    public static void writeBlockState(ValueOutput output, String key, BlockState state) {
        output.store(key, BlockState.CODEC, state);
    }

    public static BlockState readBlockState(ValueInput input, String key) {
        return input.read(key, BlockState.CODEC).orElse(Blocks.AIR.defaultBlockState());
    }
}
