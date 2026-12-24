package com.fdimo.shulkerpistons.block.entity;

import com.fdimo.shulkerpistons.compat.VersionCompat;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public final class ShulkerPhysics {

    private static final ThreadLocal<Boolean> NOCLIP = ThreadLocal.withInitial(() -> Boolean.FALSE);

    private ShulkerPhysics() {
    }

    public static boolean isNoclip() {
        return Boolean.TRUE.equals(NOCLIP.get());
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
