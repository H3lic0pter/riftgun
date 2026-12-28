package dev.riftgun.scorched.relic;

import dev.riftgun.scorched.TwilightStrider;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import dev.riftgun.scorched.fluid.GlowJuice;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Loader-facing hooks only. World and item rules live in shared sources. */
@EventBusSubscriber(modid="riftgun")
public final class ScorchedHooks {
    private ScorchedHooks() {}

    public static boolean canFarm(ServerLevel level, LivingEntity actor) {
        return net.neoforged.neoforge.event.EventHooks.canEntityGrief(level,actor);
    }

    public static boolean inWater(LivingEntity mob) {
        return mob.getFluidHeight(net.neoforged.neoforge.common.NeoForgeMod.WATER_TYPE.value()) > 0;
    }

    // Water-like swimming in juice must not grant immunity to the artificial sun.
    static boolean inWaterOrRain(Entity mob) {
        if (!mob.isInWaterOrRain()) return false;
        if (mob.getFluidHeight(GlowJuice.TYPE.get()) <= 0) return true;
        if (mob.getFluidHeight(net.neoforged.neoforge.common.NeoForgeMod.WATER_TYPE.value()) > 0) return true;
        var pos = mob.blockPosition();
        return mob.level().isRainingAt(pos) || mob.level().isRainingAt(
            BlockPos.containing(pos.getX(), mob.getBoundingBox().maxY, pos.getZ()));
    }

    public static boolean holdsWet(net.minecraft.world.effect.MobEffectInstance effect, LivingEntity mob) {
        return effect.getEffect()==dev.riftgun.RiftGun.WET && effect.getDuration()==400
            && mob.level().dimension()==dev.riftgun.scorched.ScorchedWorld.KEY && mob.isAlive() && inWater(mob);
    }

    @SubscribeEvent public static void operate(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock e) {
        if (e.getLevel() instanceof ServerLevel world && world.getBlockState(e.getPos()).isSignalSource())
            RelicEvents.remember(world,e.getPos(),e.getEntity());
    }
    @SubscribeEvent public static void disconnect(net.neoforged.neoforge.event.level.block.BreakBlockEvent e) {
        if (e.getLevel() instanceof ServerLevel world && e.getState().isSignalSource())
            RelicEvents.remember(world,e.getPos(),e.getPlayer());
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e) { enter(e); }
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent e) { enter(e); }
    @SubscribeEvent public static void travel(PlayerEvent.PlayerChangedDimensionEvent e) { enter(e); }
    private static void enter(PlayerEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) RelicEvents.enter(player);
    }
    @SubscribeEvent public static void burn(EntityTickEvent.Post event) { RelicEvents.burn(event.getEntity()); }
    @SubscribeEvent public static void stride(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) TwilightStrider.tick(player);
    }
}
