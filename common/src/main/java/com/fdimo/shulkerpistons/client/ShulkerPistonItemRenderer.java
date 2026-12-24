package com.fdimo.shulkerpistons.client;

import com.fdimo.shulkerpistons.ModRegistry;
import com.fdimo.shulkerpistons.block.ShulkerPistonBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

public class ShulkerPistonItemRenderer extends BlockEntityWithoutLevelRenderer {

    private static ShulkerPistonItemRenderer instance;

    private ShulkerPistonItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    public static ShulkerPistonItemRenderer getInstance() {
        if (instance == null) {
            instance = new ShulkerPistonItemRenderer();
        }
        return instance;
    }

    @Override
    public void renderByItem(
            ItemStack stack,
            ItemDisplayContext displayContext,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay
    ) {
        boolean sticky = stack.is(ModRegistry.STICKY_SHULKER_PISTON_ITEM);
        ShulkerPistonBlock block = sticky ? ModRegistry.STICKY_SHULKER_PISTON_BLOCK : ModRegistry.SHULKER_PISTON_BLOCK;
        BlockState closedState = block.defaultBlockState()
                .setValue(ShulkerPistonBlock.FACING, Direction.UP)
                .setValue(ShulkerPistonBlock.EXTENDED, false);

        poseStack.pushPose();
        ClientVersionCompat.renderSingleBlock(closedState, poseStack, bufferSource, packedLight, packedOverlay);
        poseStack.popPose();
    }

    public static void renderItem(
            ItemStack stack,
            ItemDisplayContext displayContext,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay
    ) {
        getInstance().renderByItem(stack, displayContext, poseStack, bufferSource, packedLight, packedOverlay);
    }
}
