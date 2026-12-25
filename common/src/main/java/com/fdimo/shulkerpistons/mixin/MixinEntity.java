package com.fdimo.shulkerpistons.mixin;

import com.fdimo.shulkerpistons.block.entity.ShulkerPhysics;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class MixinEntity {

    @Inject(method = "pick", at = @At("HEAD"))
    private void shulkerPistons$beginBarrierPick(double hitDistance, float partialTicks, boolean hitFluids, CallbackInfoReturnable<HitResult> cir) {
        ShulkerPhysics.beginBarrierRaycast();
    }

    @Inject(method = "pick", at = @At("RETURN"), cancellable = true)
    private void shulkerPistons$endBarrierPick(double hitDistance, float partialTicks, boolean hitFluids, CallbackInfoReturnable<HitResult> cir) {
        ShulkerPhysics.endBarrierRaycast();
        if (cir.getReturnValue() instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            Entity self = (Entity) (Object) this;
            Vec3 from = self.getEyePosition(partialTicks);
            Vec3 view = self.getViewVector(partialTicks);
            Vec3 to = from.add(view.x * hitDistance, view.y * hitDistance, view.z * hitDistance);
            BlockHitResult filtered = ShulkerPhysics.filterBarrierHit(self.level(), from, to, hit);
            if (filtered != hit) {
                cir.setReturnValue(filtered);
            }
        }
    }
}
