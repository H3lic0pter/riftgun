package dev.riftgun.scorched;

import static dev.riftgun.RiftGun.SUNBURN;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

public final class ScorchedWorld {
    public static long time(net.minecraft.world.level.Level level) {
        //? if >=1.21.11 {
        /*return level.getDefaultClockTime();
        *///?} else {
        return dev.riftgun.scorched.relic.NightSky.time(level);
        //?}
    }

    public static final String ID = "riftgun:scorched_world";
    public static final float SUN_SCALE = 5.0F;
    public static final float SECONDARY_SCALE = 3.0F;
    // The 26.1.2 sprite fills 24/64 of its canvas versus 8/32 for the vanilla sun.
    public static final float SECONDARY_RADIUS = 30f * SECONDARY_SCALE * (8f / 32f) / (24f / 64f);
    //? if >=1.21.11 {
    /*private static net.minecraft.resources.Identifier id(String name) {
        return net.minecraft.resources.Identifier.parse(name);
    }
    *///?} else {
    private static net.minecraft.resources.ResourceLocation id(String name) {
        return net.minecraft.resources.ResourceLocation.parse(name);
    }
    //?}
    public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION, id(ID));
    public static final ResourceKey<Biome> SPIRES = ResourceKey.create(Registries.BIOME, id("riftgun:scorched_spires"));

    private ScorchedWorld() {}

    /** Returns consecutive exposed ticks. Only the server's fire animation flag consumes this value. */
    public static int tick(LivingEntity entity, ServerLevel level, int elapsed) {
        //? if <1.21.11 {
        if (Wetness.tick(entity,level)) return 0;
        //?}
        // A transferred entity can arrive with a persisted effect and no local counter.
        if (!KEY.equals(level.dimension()) && elapsed == 0 && entity.tickCount > 1) return 0;
        boolean active = entity.hasEffect(SUNBURN);
        if (!KEY.equals(level.dimension()) || !entity.isAlive() || entity.fireImmune()
                || entity.hasEffect(MobEffects.FIRE_RESISTANCE)
                || entity instanceof Player player && (player.isCreative() || player.isSpectator())
                || dev.riftgun.scorched.sky.SolarCycle.eclipse(time(level))
                || !Sunlight.exposed(level, entity.getX(), entity.getEyeY(), entity.getZ())) {
            if (active) entity.removeEffect(SUNBURN);
            return 0;
        }
        if (!active) {
            // Reapply after milk, and bypass bosses' ordinary potion restrictions.
            entity.forceAddEffect(new MobEffectInstance(SUNBURN, MobEffectInstance.INFINITE_DURATION,
                0, false, false, true), null);
            elapsed = 0;
        }
        boolean player = entity instanceof Player;
        int period = player ? 80 : 20;
        if (++elapsed % period == 0) {
            var source = level.damageSources().onFire();
            //? if >=1.21.11 {
            /*entity.hurtServer(level, source, player ? 1.0F : 2.0F);
            *///?} else {
            entity.hurt(source, player ? 1.0F : 2.0F);
            //?}
        }
        return elapsed;
    }
}
