package com.fdimo.shulkerpistons.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;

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
        }
    }

    public static void clearFor(BlockPos basePos) {
        List<Particle> list = ACTIVE_PARTICLES.remove(basePos);
        if (list != null) {
            for (Particle particle : list) {
                if (particle.isAlive()) {
                    particle.remove();
                }
            }
        }
        if (ACTIVE_PARTICLES.size() > 64) {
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
}
