package com.fdimo.shulkerpistons.mixin;

import com.fdimo.shulkerpistons.block.entity.ShulkerPhysics;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Consumer;

@Mixin(Level.class)
public abstract class MixinLevel {

    @Inject(method = "guardEntityTick", at = @At("HEAD"), cancellable = true)
    private <T extends Entity> void shulkerPistons$bounceProjectileOffBarrier(Consumer<T> tick, T entity, CallbackInfo ci) {
        if (entity instanceof Projectile projectile && ShulkerPhysics.tryBounceProjectile((Level) (Object) this, projectile)) {
            ci.cancel();
        }
    }
}
