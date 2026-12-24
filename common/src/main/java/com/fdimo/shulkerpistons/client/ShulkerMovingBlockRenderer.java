package com.fdimo.shulkerpistons.client;

import com.fdimo.shulkerpistons.block.entity.ShulkerMovingBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class ShulkerMovingBlockRenderer implements BlockEntityRenderer<ShulkerMovingBlockEntity> {

    private final BlockRenderDispatcher blockRenderer;

    public ShulkerMovingBlockRenderer(BlockEntityRendererProvider.Context context) {
        this.blockRenderer = context.getBlockRenderDispatcher();
    }

    public AABB getRenderBoundingBox(ShulkerMovingBlockEntity blockEntity) {
        return blockEntity.getRenderBoundingBox();
    }

    @Override
    public void render(
            ShulkerMovingBlockEntity blockEntity,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay
    ) {
        Level level = blockEntity.getLevel();
        if (level == null) {
            return;
        }
        BlockState movedState = blockEntity.getMovedState();
        if (movedState.isAir()) {
            return;
        }

        poseStack.pushPose();
        poseStack.translate(
                blockEntity.getXOff(partialTick),
                blockEntity.getYOff(partialTick),
                blockEntity.getZOff(partialTick)
        );
        ClientVersionCompat.renderMovingBlock(
                this.blockRenderer,
                level,
                blockEntity.getBlockPos(),
                movedState,
                poseStack,
                bufferSource,
                packedOverlay
        );
        poseStack.popPose();
    }
}
