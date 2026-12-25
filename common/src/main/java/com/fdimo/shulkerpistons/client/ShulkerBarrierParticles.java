package com.fdimo.shulkerpistons.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public final class ShulkerBarrierParticles {

    private static final Map<BlockPos, List<Particle>> ACTIVE_PARTICLES = new HashMap<>();

    private ShulkerBarrierParticles() {
    }

    public static void spawnAmbient(BlockPos basePos, double x, double y, double z, double vx, double vy, double vz) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.particleEngine == null) {
            return;
        }
        Particle particle = mc.particleEngine.createParticle(ParticleTypes.END_ROD, x, y, z, vx, vy, vz);
        if (particle != null) {
            List<Particle> list = ACTIVE_PARTICLES.computeIfAbsent(basePos.immutable(), k -> new ArrayList<>());
            list.removeIf(p -> !p.isAlive());
            list.add(particle);
            if (ACTIVE_PARTICLES.size() > 64) {
                pruneDeadEntries();
            }
        }
    }

    /**
     * Removes only particles that the retracting shulker lid has swept past,
     * letting particles still inside the remaining barrier decay naturally.
     */
    public static void trimBeyond(BlockPos basePos, Direction facing, float extension) {
        List<Particle> list = ACTIVE_PARTICLES.get(basePos);
        if (list == null) {
            return;
        }
        double lidInnerEdge = 0.25 + extension;
        Iterator<Particle> it = list.iterator();
        while (it.hasNext()) {
            Particle particle = it.next();
            if (!particle.isAlive()) {
                it.remove();
                continue;
            }
            Vec3 center = particle.getBoundingBox().getCenter();
            double distAlongFacing = switch (facing) {
                case UP -> center.y - basePos.getY();
                case DOWN -> (basePos.getY() + 1.0) - center.y;
                case SOUTH -> center.z - basePos.getZ();
                case NORTH -> (basePos.getZ() + 1.0) - center.z;
                case EAST -> center.x - basePos.getX();
                case WEST -> (basePos.getX() + 1.0) - center.x;
            };
            if (distAlongFacing >= lidInnerEdge) {
                particle.remove();
                it.remove();
            }
        }
        if (list.isEmpty()) {
            ACTIVE_PARTICLES.remove(basePos);
        }
    }

    private static void pruneDeadEntries() {
        Iterator<Map.Entry<BlockPos, List<Particle>>> it = ACTIVE_PARTICLES.entrySet().iterator();
        while (it.hasNext()) {
            List<Particle> particles = it.next().getValue();
            particles.removeIf(p -> !p.isAlive());
            if (particles.isEmpty()) {
                it.remove();
            }
        }
    }
}
