package dev.riftgun.adventure;

import dev.riftgun.acid.CorrosionController;
import dev.riftgun.adventure.progression.AcidProgress;
import dev.riftgun.adventure.progression.TradeProgress;
import dev.riftgun.flora.Flora;
import dev.riftgun.scorched.CityContent;
import dev.riftgun.scorched.ScorchedVillager;
import dev.riftgun.adventure.structure.AdventureCharts;
import dev.riftgun.portal.GunProgress;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.TradeWithVillagerEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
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

    @SubscribeEvent public static void trade(TradeWithVillagerEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getAbstractVillager() instanceof ScorchedVillager vendor)
            TradeProgress.trade(player, vendor, event.getMerchantOffer());
    }

    @SubscribeEvent public static void consume(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (event.getItem().is(Flora.STEW.get())) CorrosionController.eatStew(player);
        else if (event.getItem().is(CityContent.CONCENTRATE.get())) TradeProgress.drink(player);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void harvest(BlockDropsEvent event) {
        if (event.getBreaker() instanceof ServerPlayer player) TradeProgress.harvest(player, event.getState());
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

    @SubscribeEvent public static void warm(net.neoforged.neoforge.event.level.ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof net.minecraft.server.level.ServerLevel level)
                || level.dimension()!=dev.riftgun.scorched.ScorchedWorld.KEY) return;
        if (!event.isNewChunk() && level.getServer().isSameThread())
            dev.riftgun.scorched.Sunlight.loaded(level, event.getChunk());
        dev.riftgun.adventure.structure.ChartRequests.loaded(level,event.getChunk());
    }

    @SubscribeEvent public static void draw(ServerTickEvent.Post event) {
        AdventureCharts.tick(event.getServer());
    }

    @SubscribeEvent public static void stop(ServerStoppedEvent event) {
        AdventureCharts.stop();
    }
}
