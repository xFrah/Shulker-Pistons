package com.fdimo.shulkerpistons.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ShulkerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Cross-version client rendering shims for Minecraft 1.21.1.
 */
public final class ClientVersionCompat {

    private ClientVersionCompat() {
    }

    public static ModelPart bakeVanillaShulkerLid(EntityModelSet modelSet) {
        ShulkerModel<?> shulkerModel = new ShulkerModel<>(modelSet.bakeLayer(ModelLayers.SHULKER));
        return shulkerModel.getLid();
    }

    public static VertexConsumer getVanillaShulkerLidBuffer(MultiBufferSource bufferSource) {
        return Sheets.DEFAULT_SHULKER_TEXTURE_LOCATION.buffer(bufferSource, RenderType::entityCutoutNoCull);
    }

    public static VertexConsumer getEntityCutoutBuffer(MultiBufferSource bufferSource, ResourceLocation texture) {
        return bufferSource.getBuffer(RenderType.entityCutoutNoCull(texture));
    }

    public static void renderSingleBlock(
            BlockState state,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay
    ) {
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state, poseStack, bufferSource, packedLight, packedOverlay);
    }

    public static void renderMovingBlock(
            BlockRenderDispatcher blockRenderer,
            Level level,
            BlockPos pos,
            BlockState movedState,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedOverlay
    ) {
        ModelBlockRenderer.enableCaching();
        RenderType renderType = ItemBlockRenderTypes.getMovingBlockRenderType(movedState);
        VertexConsumer consumer = bufferSource.getBuffer(renderType);
        blockRenderer.getModelRenderer().tesselateBlock(
                level,
                blockRenderer.getBlockModel(movedState),
                movedState,
                pos,
                poseStack,
                consumer,
                false,
                RandomSource.create(),
                movedState.getSeed(pos),
                packedOverlay
        );
        ModelBlockRenderer.clearCache();
    }
}
