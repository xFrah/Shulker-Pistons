package com.fdimo.shulkerpistons.client;

import com.fdimo.shulkerpistons.block.entity.ShulkerMovingBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class ShulkerMovingBlockRenderer implements BlockEntityRenderer<ShulkerMovingBlockEntity, ShulkerMovingBlockRenderState> {

    public ShulkerMovingBlockRenderer(BlockEntityRendererProvider.Context context) {
    }

    public AABB getRenderBoundingBox(ShulkerMovingBlockEntity blockEntity) {
        return blockEntity.getRenderBoundingBox();
    }

    @Override
    public ShulkerMovingBlockRenderState createRenderState() {
        return new ShulkerMovingBlockRenderState();
    }

    @Override
    public void extractRenderState(
            ShulkerMovingBlockEntity blockEntity,
            ShulkerMovingBlockRenderState state,
            float partialTick,
            Vec3 cameraPos,
            @Nullable ModelFeatureRenderer.CrumblingOverlay breakProgress
    ) {
        BlockEntityRenderer.super.extractRenderState(blockEntity, state, partialTick, cameraPos, breakProgress);

        Level level = blockEntity.getLevel();
        BlockState movedState = blockEntity.getMovedState();
        if (level == null || movedState.isAir()) {
            state.movingBlock = null;
            return;
        }

        BlockPos pos = blockEntity.getBlockPos();
        Holder<Biome> biome = level.getBiome(pos);
        MovingBlockRenderState movingBlock = new MovingBlockRenderState();
        movingBlock.randomSeedPos = pos;
        movingBlock.blockPos = pos;
        movingBlock.blockState = movedState;
        movingBlock.biome = biome;
        if (level instanceof ClientLevel clientLevel) {
            movingBlock.cardinalLighting = clientLevel.cardinalLighting();
        }
        movingBlock.lightEngine = level.getLightEngine();

        state.movingBlock = movingBlock;
        state.xOffset = blockEntity.getXOff(partialTick);
        state.yOffset = blockEntity.getYOff(partialTick);
        state.zOffset = blockEntity.getZOff(partialTick);
    }

    @Override
    public void submit(
            ShulkerMovingBlockRenderState state,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            CameraRenderState cameraRenderState
    ) {
        if (state.movingBlock == null) {
            return;
        }

        poseStack.pushPose();
        poseStack.translate(state.xOffset, state.yOffset, state.zOffset);
        submitNodeCollector.submitMovingBlock(poseStack, state.movingBlock, 0);
        poseStack.popPose();
    }
}
