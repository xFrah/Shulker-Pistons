package com.fdimo.shulkerpistons.client;

import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import org.jetbrains.annotations.Nullable;

public class ShulkerMovingBlockRenderState extends BlockEntityRenderState {

    @Nullable
    public MovingBlockRenderState movingBlock;
    public float xOffset;
    public float yOffset;
    public float zOffset;
}
