package dev.riftgun.client;

import dev.riftgun.acid.AcidContent;
import dev.riftgun.acid.CorrosiveSea;
import dev.riftgun.client.particle.ParticleEffectManager;
import dev.riftgun.core.particle.ParticleDynamics;
import dev.riftgun.particle.RiftParticles;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;

/** All mutable state belongs to the client thread. Never retains the mutable animateTick position. */
final class CorrosiveSeaAmbient {
    private static final int SURFACE_Y = 64;
    private static final int MAX_BOILS = 3;
    private static final int MAX_LIVE = 256;
    private static final ParticleDynamics SPORE = new ParticleDynamics(
        56, 0.055F, 0.02F, 0xFFDFFF79, 0x00BDFF45, 0.006F, 0.99F, 0, false, true);
    private static final ParticleDynamics MOTE = new ParticleDynamics(
        52, 0.115F, 0.031F, 0xFFFAFFAA, 0x0089ED36, -0.005F, 0.98F, 0, false, true);
    private static final ParticleDynamics BUBBLE = new ParticleDynamics(
        10, 0.035F, 0.16F, 0xCDD9FF9F, 0xF6F0FFC9, 0, 1, 0, false, true);
    private static final ParticleDynamics POP = new ParticleDynamics(
        5, 0.048F, 0.015F, 0xFFE3FF82, 0x0088F733, 0.4F, 1, 0, false, true);
    private static final ParticleDynamics SPLASH = new ParticleDynamics(
        24, 0.126F, 0.04F, 0xFFE0FF62, 0xDF64CF22, 0.75F, 0.98F, 0, true, true);

    private record Live(ParticleEffectManager.Handle particle, ParticleDynamics style, long start, double surface) {}
    private record Boil(BlockPos center, int radius, long start, int duration) {}
    private static final List<Boil> boils = new ArrayList<>();
    private static final List<Live> particles = new ArrayList<>();
    private static final AcidSoundLimiter sounds = new AcidSoundLimiter();
    private static Level world;
    private static Vec3 eye;
    private static long now;
    private static int density;

    /** Vanilla samples exposed fluid in every dimension, including small player-made pools. */
    static void sample(Level level, BlockPos pos, FluidState fluid, RandomSource random) {
        if (world != level || eye == null) return;
        int roll = random.nextInt(200);
        if (roll > 2) return;
        Vec3 surface = new Vec3(pos.getX() + random.nextDouble(), pos.getY() + fluid.getHeight(level, pos),
            pos.getZ() + random.nextDouble());
        if (surface.distanceToSqr(eye) > 16 * 16) return;
        if (roll == 2) {
            rumble(surface, false);
        } else if (roll == 1) {
            splash(surface);
        } else {
            bubbles(surface);
        }
    }

    static void tick(Level level, Entity camera, int setting) {
        if (level != world || level == null || camera == null) {
            clearParticles();
            boils.clear();
            sounds.reset();
            eye = null;
            world = level;
        }
        if (level == null || camera == null) return;
        eye = camera.getEyePosition();
        now = level.getGameTime();
        density = setting;
        if (density == 0) clearParticles();
        else advanceParticles();
        if (!level.dimension().equals(CorrosiveSea.KEY) || Math.abs(eye.y - SURFACE_Y) > 32) return;
        var random = level.getRandom();
        if (density > 0) {
            // Fixed sample count regardless of view distance. No per-block ocean scan.
            for (int i = 0; i < 2; i++) {
                double radius = i == 0 ? 3 + random.nextDouble() * 10 : 13 + random.nextDouble() * 17;
                Vec3 point = surface(eye, radius);
                if (point != null && point.distanceToSqr(eye) <= 32 * 32 && random.nextInt(3) != 0) {
                    emit(point, new Vec3(0.005, 0.061, -0.004), MOTE);
                }
            }
        }
        // Keep the sound schedule running even when decorative particles are disabled.
        if (boils.size() < MAX_BOILS && random.nextInt(65) == 0) {
            Vec3 point = surface(eye, 4 + random.nextDouble() * 23);
            if (point != null && point.distanceToSqr(eye) <= 32 * 32) {
                boils.add(new Boil(BlockPos.containing(point.x, SURFACE_Y, point.z), 1 + random.nextInt(3), now, 80 + random.nextInt(81)));
            }
        }
        for (int i = boils.size() - 1; i >= 0; i--) {
            Boil boil = boils.get(i);
            Vec3 center = Vec3.atBottomCenterOf(boil.center);
            double progress = (now - boil.start) / (double) boil.duration;
            if (progress >= 1 || center.distanceToSqr(eye) > 32 * 32 || !exposed(boil.center)) {
                boils.remove(i);
                continue;
            }
            if (now - boil.start == 15 && center.distanceToSqr(eye) <= 16 * 16) rumble(center, true);
            if (now % (progress < 0.2 || progress > 0.75 ? 6 : 2) != 0) continue;
            Vec3 point = surface(center, Math.sqrt(random.nextDouble()) * boil.radius);
            if (point == null) continue;
            if (point.distanceToSqr(eye) <= 16 * 16) {
                if (progress > 0.2 && progress < 0.6 && random.nextInt(4) == 0) splash(point);
                else bubbles(point);
            } else if (density > 0) {
                emit(point, new Vec3(0, 0.012, 0), BUBBLE);
            }
        }
    }

    private static boolean exposed(BlockPos air) {
        return world.hasChunkAt(air) && world.isEmptyBlock(air)
            && world.getBlockState(air.below()).is(AcidContent.BLOCK.get());
    }

    private static Vec3 surface(Vec3 center, double radius) {
        double angle = world.getRandom().nextDouble() * Math.TAU;
        Vec3 point = new Vec3(center.x + radius * Math.cos(angle), SURFACE_Y - 0.10,
            center.z + radius * Math.sin(angle));
        return exposed(BlockPos.containing(point.x, SURFACE_Y, point.z)) ? point : null;
    }

    private static void splash(Vec3 pos) {
        var random = world.getRandom();
        if (sounds.pop(now, random.nextInt(21))) {
            sound(pos, SoundEvents.LAVA_POP, 0.19F, 1.15F + random.nextFloat() * 0.25F);
        }
        if (density != 0) emit(pos, new Vec3(random.nextGaussian() * 0.025,
            0.16 + random.nextDouble() * 0.18, random.nextGaussian() * 0.025), SPLASH);
    }

    private static void bubbles(Vec3 pos) {
        var random = world.getRandom();
        if (sounds.pop(now, random.nextInt(21))) {
            sound(pos, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, 0.14F, 0.8F + random.nextFloat() * 0.4F);
        }
        if (density == 0) return;
        for (int i = 0; i < 2; i++) {
            emit(pos.add(random.nextDouble() * 0.24 - 0.12, 0.025, random.nextDouble() * 0.24 - 0.12),
                new Vec3(0, 0.012, 0), BUBBLE);
        }
    }

    private static void rumble(Vec3 pos, boolean boiling) {
        var random = world.getRandom();
        if (sounds.rumble(now, random.nextInt(81))) {
            float pitch = boiling ? 0.85F + random.nextFloat() * 0.2F : 1.15F + random.nextFloat() * 0.15F;
            sound(pos, SoundEvents.LAVA_AMBIENT, boiling ? 0.23F : 0.13F, pitch);
        }
    }

    private static void sound(Vec3 pos, SoundEvent sound, float volume, float pitch) {
        world.playLocalSound(pos.x, pos.y, pos.z, sound, SoundSource.BLOCKS, volume, pitch, false);
    }

    static void spore(Level level, BlockPos pos) {
        if (density == 0 || level != world || eye == null || !pos.closerToCenterThan(eye, 16)) return;
        int count = 0;
        for (Live live : particles) if (live.style == SPORE && ++count >= 64) return;
        var random = level.getRandom();
        emit(new Vec3(pos.getX() + random.nextDouble(), pos.getY() - 0.08, pos.getZ() + random.nextDouble()),
            new Vec3(random.nextGaussian() * 0.012, -0.014, random.nextGaussian() * 0.012), SPORE);
    }

    private static void emit(Vec3 pos, Vec3 velocity, ParticleDynamics style) {
        if (particles.size() >= MAX_LIVE || density == 0 || (density < 100 && world.getRandom().nextInt(100) >= density)) return;
        SimpleParticleType type = style == BUBBLE ? RiftParticles.ACID_BUBBLE.get()
            : RiftParticles.ACID_DROP.get();
        var handle = ParticleEffectManager.spawnAcid(type, pos, velocity, style);
        if (handle != null) particles.add(new Live(handle, style, now, pos.y));
    }

    private static void advanceParticles() {
        for (int i = particles.size() - 1; i >= 0; i--) {
            var live = particles.get(i);
            long age = now - live.start;
            boolean expired = age >= live.style.lifetimeTicks();
            if (expired || !live.particle.isAlive()) {
                particles.remove(i);
                live.particle.remove();
                if (live.style == BUBBLE && expired) {
                    Vec3 p = live.particle.getPos();
                    for (int j = 0; j < 3; j++) {
                        double angle = Math.TAU * j / 3;
                        emit(p, new Vec3(Math.cos(angle) * 0.05, 0.06, Math.sin(angle) * 0.05), POP);
                    }
                }
            } else if (live.style == SPLASH && age > 1 && live.particle.getPos().y <= live.surface) {
                live.particle.remove();
                particles.remove(i);
            }
        }
    }

    private static void clearParticles() {
        for (var live : particles) live.particle.remove();
        particles.clear();
    }

    private CorrosiveSeaAmbient() {}
}
