package com.fdimo.shulkerpistons.client;

import com.fdimo.shulkerpistons.ModRegistry;
import com.fdimo.shulkerpistons.block.entity.ShulkerMovingBlockEntity;
import com.fdimo.shulkerpistons.block.entity.ShulkerPistonBlockEntity;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Registry;

public class ShulkerPistonsClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        Registry.register(
                BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
                ModRegistry.SHULKER_PISTON_ID,
                (BlockEntityRendererProvider<ShulkerPistonBlockEntity, ShulkerPistonRenderState>) ShulkerPistonRenderer::new
        );
        Registry.register(
                BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
                ModRegistry.SHULKER_MOVING_BLOCK_ID,
                (BlockEntityRendererProvider<ShulkerMovingBlockEntity, ShulkerMovingBlockRenderState>) ShulkerMovingBlockRenderer::new
        );
    }
}
