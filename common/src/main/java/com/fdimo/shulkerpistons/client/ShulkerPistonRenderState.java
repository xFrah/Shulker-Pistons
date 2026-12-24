package com.fdimo.shulkerpistons.client;

import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.core.Direction;

public class ShulkerPistonRenderState extends BlockEntityRenderState {

    public Direction facing = Direction.UP;
    public boolean sticky = false;
    public boolean drawLid = false;
    public float extension = 0.0F;
    public int poweredMask = 0;
    public int lidLightCoords = 0;
}
