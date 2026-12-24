package com.fdimo.shulkerpistons.client;

import com.fdimo.shulkerpistons.ModRegistry;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

public class ShulkerPistonsClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        BlockEntityRenderers.register(ModRegistry.SHULKER_PISTON_BLOCK_ENTITY, ShulkerPistonRenderer::new);
        BlockEntityRenderers.register(ModRegistry.SHULKER_MOVING_BLOCK_ENTITY, ShulkerMovingBlockRenderer::new);
    }
}
