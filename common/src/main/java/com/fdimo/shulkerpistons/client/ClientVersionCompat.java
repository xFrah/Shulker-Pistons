package com.fdimo.shulkerpistons.client;

import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;

public final class ClientVersionCompat {

    private ClientVersionCompat() {
    }

    public static ModelPart bakeVanillaShulkerLid(EntityModelSet modelSet) {
        return modelSet.bakeLayer(ModelLayers.SHULKER_BOX).getChild("lid");
    }

    public static TextureAtlasSprite getVanillaShulkerLidSprite(BlockEntityRendererProvider.Context context) {
        return context.materials().get(Sheets.DEFAULT_SHULKER_TEXTURE_LOCATION);
    }

    public static RenderType shulkerSheetRenderType() {
        return RenderTypes.entityCutoutNoCull(Sheets.SHULKER_SHEET);
    }

    public static RenderType entityCutoutRenderType(Identifier texture) {
        return RenderTypes.entityCutoutNoCull(texture);
    }
}
