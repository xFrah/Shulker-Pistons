package com.fdimo.shulkerpistons.client;

import com.fdimo.shulkerpistons.Constants;
import com.fdimo.shulkerpistons.ModRegistry;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Constants.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ShulkerPistonsClient {

    private ShulkerPistonsClient() {
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModRegistry.SHULKER_PISTON_BLOCK_ENTITY, ShulkerPistonRenderer::new);
        event.registerBlockEntityRenderer(ModRegistry.SHULKER_MOVING_BLOCK_ENTITY, ShulkerMovingBlockRenderer::new);
    }
}
