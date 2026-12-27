package dev.riftgun.adventure;

import dev.riftgun.adventure.progression.AcidProgress;
import dev.riftgun.adventure.structure.LabyrinthMap;
import dev.riftgun.portal.GunProgress;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid = "riftgun")
public final class AdventureEvents {
    private AdventureEvents() {}

    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) AcidProgress.login(player);
    }

    @SubscribeEvent public static void tick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            AcidProgress.explore(player);
            GunProgress.tick(player);
        }
    }

    @SubscribeEvent public static void target(LivingChangeTargetEvent event) {
        AcidProgress.encounter(event.getEntity(), event.getNewAboutToBeSetTarget());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void expired(MobEffectEvent.Expired event) {
        if (event.getEntity() instanceof ServerPlayer player) AcidProgress.expired(player, event.getEffectInstance());
    }

    @SubscribeEvent public static void damage(LivingDamageEvent.Post event) {
        if (event.getHealthDamage() > 0) GunProgress.hit(event.getEntity(), event.getSource());
    }

    @SubscribeEvent public static void draw(ServerTickEvent.Post event) {
        LabyrinthMap.tick(event.getServer());
    }

    @SubscribeEvent public static void stop(ServerStoppedEvent event) {
        LabyrinthMap.stop();
    }
}
