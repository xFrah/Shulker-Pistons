package com.fdimo.shulkerpistons.mixin;

import com.fdimo.shulkerpistons.block.entity.ShulkerPhysics;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Item.class)
public abstract class MixinItem {

    @Inject(method = "getPlayerPOVHitResult", at = @At("HEAD"))
    private static void shulkerPistons$beginBarrierPovHit(Level level, Player player, ClipContext.Fluid fluidMode, CallbackInfoReturnable<BlockHitResult> cir) {
        ShulkerPhysics.beginBarrierRaycast();
    }

    @Inject(method = "getPlayerPOVHitResult", at = @At("RETURN"), cancellable = true)
    private static void shulkerPistons$endBarrierPovHit(Level level, Player player, ClipContext.Fluid fluidMode, CallbackInfoReturnable<BlockHitResult> cir) {
        ShulkerPhysics.endBarrierRaycast();
        BlockHitResult hit = cir.getReturnValue();
        if (hit != null && hit.getType() == HitResult.Type.BLOCK) {
            Vec3 from = player.getEyePosition();
            Vec3 view = player.getLookAngle();
            double reach = from.distanceTo(hit.getLocation()) + 2.0;
            Vec3 to = from.add(view.x * reach, view.y * reach, view.z * reach);
            BlockHitResult filtered = ShulkerPhysics.filterBarrierHit(level, from, to, hit);
            if (filtered != hit) {
                cir.setReturnValue(filtered);
            }
        }
    }
}
