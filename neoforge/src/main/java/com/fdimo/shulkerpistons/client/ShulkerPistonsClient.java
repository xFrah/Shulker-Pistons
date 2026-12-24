package com.fdimo.shulkerpistons.client;

import com.fdimo.shulkerpistons.Constants;
import com.fdimo.shulkerpistons.ModRegistry;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.CLIENT)
public final class ShulkerPistonsClient {

    private ShulkerPistonsClient() {
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModRegistry.SHULKER_PISTON_BLOCK_ENTITY, ShulkerPistonRenderer::new);
        event.registerBlockEntityRenderer(ModRegistry.SHULKER_MOVING_BLOCK_ENTITY, ShulkerMovingBlockRenderer::new);
    }

    @SubscribeEvent
    public static void onRegisterClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return ShulkerPistonItemRenderer.getInstance();
            }
        }, ModRegistry.SHULKER_PISTON_ITEM, ModRegistry.STICKY_SHULKER_PISTON_ITEM);
    }
}
