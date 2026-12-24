package com.fdimo.shulkerpistons.client;

import com.fdimo.shulkerpistons.Constants;
import com.fdimo.shulkerpistons.ModRegistry;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.CLIENT)
public final class ShulkerPistonsClient {

    private ShulkerPistonsClient() {
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModRegistry.SHULKER_PISTON_BLOCK_ENTITY, ShulkerPistonRenderer::new);
        event.registerBlockEntityRenderer(ModRegistry.SHULKER_MOVING_BLOCK_ENTITY, ShulkerMovingBlockRenderer::new);
    }
}
