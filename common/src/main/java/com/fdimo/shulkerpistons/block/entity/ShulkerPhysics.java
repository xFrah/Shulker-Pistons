package com.fdimo.shulkerpistons.block.entity;

import com.fdimo.shulkerpistons.block.ShulkerPistonBlock;
import com.fdimo.shulkerpistons.block.ShulkerPistonExtensionBlock;
import com.fdimo.shulkerpistons.compat.VersionCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;
import java.util.Optional;

public final class ShulkerPhysics {

    private static final ThreadLocal<Boolean> NOCLIP = ThreadLocal.withInitial(() -> Boolean.FALSE);
    private static final ThreadLocal<Integer> BARRIER_RAYCAST_DEPTH = ThreadLocal.withInitial(() -> 0);

    private ShulkerPhysics() {
    }

    public static boolean isNoclip() {
        return Boolean.TRUE.equals(NOCLIP.get());
    }

    public static boolean isBarrierRaycast() {
        return BARRIER_RAYCAST_DEPTH.get() > 0;
    }

    public static void beginBarrierRaycast() {
        BARRIER_RAYCAST_DEPTH.set(BARRIER_RAYCAST_DEPTH.get() + 1);
    }

    public static void endBarrierRaycast() {
        int depth = BARRIER_RAYCAST_DEPTH.get();
        BARRIER_RAYCAST_DEPTH.set(Math.max(0, depth - 1));
    }

    public static BlockHitResult filterBarrierHit(Level level, Vec3 from, Vec3 to, BlockHitResult hit) {
        if (hit.getType() != HitResult.Type.BLOCK) {
            return hit;
        }
        BlockPos pos = hit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        VoxelShape barrierShape;
        VoxelShape solidShape;
        if (state.getBlock() instanceof ShulkerPistonExtensionBlock) {
            barrierShape = ShulkerPistonExtensionBlock.getBarrierSliceShape(state, level, pos);
            solidShape = ShulkerPistonExtensionBlock.getLidOutlineShape(state, level, pos);
        } else if (state.getBlock() instanceof ShulkerPistonBlock) {
            barrierShape = ShulkerPistonBlock.getBarrierSliceShape(state, level, pos);
            solidShape = ShulkerPistonBlock.getSolidOutlineShape(state, level, pos);
        } else {
            return hit;
        }
        if (barrierShape.isEmpty()) {
            return hit;
        }
        BlockHitResult barrierHit = barrierShape.clip(from, to, pos);
        if (barrierHit == null) {
            return hit;
        }
        BlockHitResult solidHit = solidShape.isEmpty() ? null : solidShape.clip(from, to, pos);
        if (solidHit == null || barrierHit.getLocation().distanceToSqr(from) < solidHit.getLocation().distanceToSqr(from) - 1.0E-5) {
            return BlockHitResult.miss(barrierHit.getLocation(), barrierHit.getDirection(), pos);
        }
        return solidHit;
    }

    public static boolean tryBounceProjectile(Level level, Projectile projectile) {
        if (!projectile.isAlive() || projectile.noPhysics) {
            return false;
        }
        Vec3 vel = projectile.getDeltaMovement();
        if (vel.lengthSqr() < 1.0E-7) {
            return false;
        }

        Vec3 from = projectile.position();
        Vec3 to = from.add(vel);

        BlockHitResult solidHit = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, projectile));
        Vec3 clipEnd = solidHit.getType() != HitResult.Type.MISS ? solidHit.getLocation() : to;

        BlockHitResult barrierHit = BlockGetter.traverseBlocks(from, clipEnd, null, (ctx, pos) -> {
            BlockState state = level.getBlockState(pos);
            VoxelShape barrierShape;
            if (state.getBlock() instanceof ShulkerPistonExtensionBlock) {
                barrierShape = ShulkerPistonExtensionBlock.getBarrierSliceShape(state, level, pos);
            } else if (state.getBlock() instanceof ShulkerPistonBlock) {
                barrierShape = ShulkerPistonBlock.getBarrierSliceShape(state, level, pos);
            } else {
                return null;
            }
            if (barrierShape.isEmpty()) {
                return null;
            }
            BlockHitResult hit = barrierShape.clip(from, clipEnd, pos);
            if (hit == null) {
                return null;
            }
            if (!hit.isInside()) {
                Direction face = hit.getDirection();
                double vn = vel.x * face.getStepX() + vel.y * face.getStepY() + vel.z * face.getStepZ();
                if (vn >= -1.0E-5) {
                    return null;
                }
            }
            return hit;
        }, ctx -> null);

        if (barrierHit == null) {
            return false;
        }

        Vec3 impactPos = barrierHit.getLocation();
        double barrierDistSq = from.distanceToSqr(impactPos);

        AABB searchBox = new AABB(from, impactPos).inflate(0.35);
        Entity owner = projectile.getOwner();
        for (Entity target : level.getEntities(projectile, searchBox, e -> e.isPickable() && !e.isSpectator() && e.isAlive())) {
            if (target == owner && projectile.tickCount < 2) {
                continue;
            }
            Optional<Vec3> entityHit = target.getBoundingBox().inflate(0.3).clip(from, impactPos);
            if (entityHit.isPresent() && from.distanceToSqr(entityHit.get()) < barrierDistSq) {
                return false;
            }
        }

        Vec3 reflectedVel;
        Vec3 bouncePos;
        if (barrierHit.isInside()) {
            BlockPos hitPos = barrierHit.getBlockPos();
            BlockState hitState = level.getBlockState(hitPos);
            Direction facing = hitState.hasProperty(ShulkerPistonExtensionBlock.FACING)
                    ? hitState.getValue(ShulkerPistonExtensionBlock.FACING)
                    : (hitState.hasProperty(ShulkerPistonBlock.FACING) ? hitState.getValue(ShulkerPistonBlock.FACING) : Direction.UP);
            Vec3 center = Vec3.atCenterOf(hitPos);
            double dx = facing.getAxis() == Direction.Axis.X ? 0.0 : from.x - center.x;
            double dy = facing.getAxis() == Direction.Axis.Y ? 0.0 : from.y - center.y;
            double dz = facing.getAxis() == Direction.Axis.Z ? 0.0 : from.z - center.z;
            double lenSq = dx * dx + dy * dy + dz * dz;
            if (lenSq < 1.0E-4) {
                Direction fallback = facing.getAxis() == Direction.Axis.Y ? Direction.NORTH : Direction.UP;
                dx = fallback.getStepX();
                dy = fallback.getStepY();
                dz = fallback.getStepZ();
                lenSq = 1.0;
            }
            double invLen = 1.0 / Math.sqrt(lenSq);
            double ox = dx * invLen;
            double oy = dy * invLen;
            double oz = dz * invLen;
            double speed = Math.max(vel.length(), 0.45);
            reflectedVel = new Vec3(ox * speed, oy * speed, oz * speed);
            bouncePos = from.add(ox * 0.15, oy * 0.15, oz * 0.15);
        } else {
            Direction hitFace = barrierHit.getDirection();
            double nx = hitFace.getStepX();
            double ny = hitFace.getStepY();
            double nz = hitFace.getStepZ();
            double vn = vel.x * nx + vel.y * ny + vel.z * nz;
            reflectedVel = new Vec3(
                    vel.x - 2.0 * vn * nx,
                    vel.y - 2.0 * vn * ny,
                    vel.z - 2.0 * vn * nz
            );
            bouncePos = impactPos.add(nx * 0.05, ny * 0.05, nz * 0.05);
        }

        projectile.setOldPosAndRot();
        projectile.tickCount++;
        projectile.setPos(bouncePos.x, bouncePos.y, bouncePos.z);
        projectile.setDeltaMovement(reflectedVel);
        updateProjectileRotation(projectile, reflectedVel);
        VersionCompat.markVelocityDirty(projectile);

        if (level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(
                    ParticleTypes.END_ROD,
                    impactPos.x, impactPos.y, impactPos.z,
                    6, 0.2, 0.2, 0.2, 0.06
            );
        }
        return true;
    }

    public static void updateProjectileRotation(Projectile projectile, Vec3 velocity) {
        double horiz = velocity.horizontalDistance();
        float yRot = (float) (Mth.atan2(velocity.x, velocity.z) * (180.0 / Math.PI));
        float xRot = (float) (Mth.atan2(velocity.y, horiz) * (180.0 / Math.PI));
        projectile.setYRot(yRot);
        projectile.setXRot(xRot);
        projectile.yRotO = yRot;
        projectile.xRotO = xRot;
    }

    public static void moveEntityNoclip(Entity entity, Vec3 delta) {
        NOCLIP.set(Boolean.TRUE);
        try {
            entity.move(MoverType.PISTON, delta);
        } finally {
            NOCLIP.set(Boolean.FALSE);
        }
    }

    public static void moveCollidedEntities(
            Level level,
            Direction moveDirection,
            AABB oldBox,
            AABB newBox,
            double stepDelta,
            boolean pushUnderside
    ) {
        if (stepDelta <= 1.0E-6) {
            return;
        }

        if (moveDirection == Direction.UP) {
            AABB searchBox = new AABB(
                    oldBox.minX, oldBox.maxY - 0.35, oldBox.minZ,
                    oldBox.maxX, newBox.maxY + 0.05, oldBox.maxZ
            );
            List<Entity> entities = level.getEntities(null, searchBox);
            for (Entity entity : entities) {
                if (VersionCompat.isIgnoredByPiston(entity) || entity.getY() < oldBox.maxY - 0.35) {
                    continue;
                }
                double lift = (newBox.maxY + 1.0E-4) - entity.getY();
                if (lift > 0.0) {
                    moveEntityNoclip(entity, new Vec3(0.0, lift, 0.0));
                    entity.resetFallDistance();
                    Vec3 vel = entity.getDeltaMovement();
                    if (vel.y <= 0.0) {
                        entity.setOnGround(true);
                        if (vel.y < 0.0) {
                            entity.setDeltaMovement(vel.x, 0.0, vel.z);
                        }
                    }
                }
            }
            return;
        }

        if (moveDirection == Direction.DOWN) {
            AABB riderBox = new AABB(
                    oldBox.minX, oldBox.maxY - 0.05, oldBox.minZ,
                    oldBox.maxX, oldBox.maxY + 0.08, oldBox.maxZ
            );
            List<Entity> riders = level.getEntities(null, riderBox);
            for (Entity entity : riders) {
                if (VersionCompat.isIgnoredByPiston(entity) || entity.isNoGravity()) {
                    continue;
                }
                if (entity.getY() >= oldBox.maxY - 0.15 && entity.getDeltaMovement().y <= 0.02) {
                    double drop = (newBox.maxY + 1.0E-4) - entity.getY();
                    if (drop < 0.0 && drop > -0.15) {
                        moveEntityNoclip(entity, new Vec3(0.0, drop, 0.0));
                        entity.setOnGround(true);
                        entity.resetFallDistance();
                    }
                }
            }

            if (!pushUnderside) {
                return;
            }

            AABB undersideBox = new AABB(
                    newBox.minX, newBox.minY - 0.02, newBox.minZ,
                    newBox.maxX, oldBox.minY + 0.02, newBox.maxZ
            );
            List<Entity> below = level.getEntities(null, undersideBox);
            for (Entity entity : below) {
                if (VersionCompat.isIgnoredByPiston(entity)) {
                    continue;
                }
                AABB entityBox = entity.getBoundingBox();
                if (entityBox.maxY <= oldBox.minY + 0.15) {
                    double pushDown = entityBox.maxY - newBox.minY;
                    if (pushDown > 0.0) {
                        double clamped = Math.min(pushDown + 0.002, stepDelta + 0.02);
                        moveEntityNoclip(entity, new Vec3(0.0, -clamped, 0.0));
                    }
                }
            }
            return;
        }

        AABB swept = oldBox.minmax(newBox).inflate(0.005);
        List<Entity> entities = level.getEntities(null, swept);
        for (Entity entity : entities) {
            if (VersionCompat.isIgnoredByPiston(entity)) {
                continue;
            }
            AABB entityBox = entity.getBoundingBox();
            double push = switch (moveDirection) {
                case NORTH -> newBox.minZ - entityBox.maxZ;
                case SOUTH -> newBox.maxZ - entityBox.minZ;
                case WEST -> newBox.minX - entityBox.maxX;
                case EAST -> newBox.maxX - entityBox.minX;
                default -> 0.0;
            };
            double signedPush = push * moveDirection.getAxisDirection().getStep();
            if (signedPush > 0.0) {
                double clamped = Math.min(signedPush + 0.002, stepDelta + 0.02);
                moveEntityNoclip(
                        entity,
                        new Vec3(
                                clamped * moveDirection.getStepX(),
                                clamped * moveDirection.getStepY(),
                                clamped * moveDirection.getStepZ()
                        )
                );
            }
        }
    }
}
