package com.fdimo.shulkerpistons.client;

import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.resources.model.sprite.SpriteGetter;
import net.minecraft.resources.Identifier;

public final class ClientVersionCompat {

    private ClientVersionCompat() {
    }

    public static ModelPart bakeVanillaShulkerLid(EntityModelSet modelSet) {
        return modelSet.bakeLayer(ModelLayers.SHULKER_BOX).getChild("lid");
    }

    public static SpriteGetter getSprites(BlockEntityRendererProvider.Context context) {
        return context.sprites();
    }

    public static RenderType entityCutoutRenderType(Identifier texture) {
        return RenderTypes.entityCutout(texture);
    }
}
