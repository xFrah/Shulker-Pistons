package com.fdimo.shulkerpistons.compat;

import com.fdimo.shulkerpistons.Constants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import org.jetbrains.annotations.Nullable;

public final class VersionCompat {

    private VersionCompat() {
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, path);
    }

    public static BlockBehaviour.Properties blockProperties(String name) {
        return BlockBehaviour.Properties.of();
    }

    public static Item.Properties itemProperties(String name) {
        return new Item.Properties();
    }

    public static PushReaction immovablePushReaction() {
        return PushReaction.BLOCK;
    }

    public static boolean isIgnoredByPiston(Entity entity) {
        return entity.getPistonPushReaction() == PushReaction.IGNORE;
    }

    public static boolean isClientSide(Level level) {
        return level.isClientSide;
    }

    public static boolean isClientSide(BlockGetter level) {
        return level instanceof Level lvl && lvl.isClientSide;
    }

    public static void updateNeighbors(Level level, BlockPos pos, Block block) {
        level.updateNeighborsAt(pos, block);
    }

    public static void notifyNeighborChanged(Level level, BlockPos pos, Block block) {
        level.neighborChanged(pos, block, pos);
    }

    public static void writeBlockState(CompoundTag tag, String key, BlockState state) {
        tag.put(key, NbtUtils.writeBlockState(state));
    }

    public static BlockState readBlockState(@Nullable Level level, CompoundTag tag, String key) {
        HolderGetter<Block> blockLookup = level != null
                ? level.holderLookup(Registries.BLOCK)
                : BuiltInRegistries.BLOCK.asLookup();
        return NbtUtils.readBlockState(blockLookup, tag.getCompound(key));
    }
}
