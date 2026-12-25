package com.fdimo.shulkerpistons.block.entity;

import com.fdimo.shulkerpistons.block.ShulkerPistonBlock;
import com.fdimo.shulkerpistons.block.ShulkerPistonExtensionBlock;
import com.fdimo.shulkerpistons.compat.VersionCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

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
