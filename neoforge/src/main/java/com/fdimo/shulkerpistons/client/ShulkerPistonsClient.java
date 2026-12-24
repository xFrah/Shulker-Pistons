package com.fdimo.shulkerpistons.client;

import com.fdimo.shulkerpistons.Constants;
import com.fdimo.shulkerpistons.ModRegistry;
import com.fdimo.shulkerpistons.block.entity.ShulkerMovingBlockEntity;
import com.fdimo.shulkerpistons.block.entity.ShulkerPistonBlockEntity;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.CLIENT)
public final class ShulkerPistonsClient {

    private ShulkerPistonsClient() {
    }

    @SubscribeEvent
    public static void onRegister(RegisterEvent event) {
        event.register(ClientRegistries.BLOCK_ENTITY_RENDERER, helper -> {
            helper.register(
                    ModRegistry.SHULKER_PISTON_ID,
                    (BlockEntityRendererProvider<ShulkerPistonBlockEntity, ShulkerPistonRenderState>) ShulkerPistonRenderer::new
            );
            helper.register(
                    ModRegistry.SHULKER_MOVING_BLOCK_ID,
                    (BlockEntityRendererProvider<ShulkerMovingBlockEntity, ShulkerMovingBlockRenderState>) ShulkerMovingBlockRenderer::new
            );
        });
    }
}
