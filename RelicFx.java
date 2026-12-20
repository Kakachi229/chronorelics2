package com.chronorelics.util;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/** Server-side particle and sound helpers. Everything is sent to nearby clients by vanilla packets. */
public final class RelicFx {
    private RelicFx() {}

    /** A horizontal ring of particles, repeated at a few heights. */
    public static void ring(ServerLevel level, double cx, double cy, double cz,
                            double radius, int points, ParticleOptions particle) {
        for (int layer = 0; layer < 3; layer++) {
            double y = cy + 0.15 + layer * 0.9;
            for (int i = 0; i < points; i++) {
                double angle = (Math.PI * 2.0 * i) / points;
                level.sendParticles(particle,
                        cx + Math.cos(angle) * radius, y, cz + Math.sin(angle) * radius,
                        1, 0.0, 0.05, 0.0, 0.0);
            }
        }
    }

    /** A small cloud of particles around a point. */
    public static void burst(ServerLevel level, double x, double y, double z,
                             ParticleOptions particle, int count, double spread, double speed) {
        level.sendParticles(particle, x, y, z, count, spread, spread, spread, speed);
    }

    public static void sound(ServerLevel level, BlockPos pos, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, pos, sound, SoundSource.PLAYERS, volume, pitch);
    }
}
