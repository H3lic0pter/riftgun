package dev.riftgun;

import dev.riftgun.fuel.PortalFuelProfileReloadListener;
import dev.riftgun.compat.immersiveportal.ImmersivePortalServerCompat;
import dev.riftgun.lifecycle.RiftLifecycle;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
//? if >=1.21.11 {
/*import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
*///?} else {
import net.neoforged.neoforge.event.AddReloadListenerEvent;
//?}
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid = RiftGun.MOD_ID)
public final class CommonEvents {
    @SubscribeEvent
    public static void noLocalInfection(net.neoforged.neoforge.event.entity.living.LivingConversionEvent.Pre event) {
        if (event.getEntity() instanceof dev.riftgun.scorched.ScorchedVillager
                && event.getOutcome()==net.minecraft.world.entity.EntityType.ZOMBIE_VILLAGER) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void finiteWater(net.neoforged.neoforge.event.level.block.CreateFluidSourceEvent event) {
        if (event.getLevel().dimension().equals(dev.riftgun.scorched.ScorchedWorld.KEY)
                && event.getFluidState().getType().isSame(net.minecraft.world.level.material.Fluids.WATER))
            event.setCanConvert(false);
    }

    @SubscribeEvent
    public static void preventSeaBedExplosion(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock event) {
        var level = event.getLevel();
        if (level.dimension().equals(dev.riftgun.acid.CorrosiveSea.KEY)
                && level.getBlockState(event.getPos()).is(net.minecraft.tags.BlockTags.BEDS)) {
            event.setUseBlock(net.neoforged.neoforge.common.util.TriState.FALSE);
        }
    }

    @SubscribeEvent
//? if >=1.21.11 {
    /*public static void addReloadListeners(AddServerReloadListenersEvent event) {
*///?} else {
    public static void addReloadListeners(AddReloadListenerEvent event) {
//?}
        event.addListener(new PortalFuelProfileReloadListener(event.getRegistryAccess()));
        event.addListener(new dev.riftgun.adventure.AdventureDimensions());
    }

    @SubscribeEvent
    public static void serverAboutToStart(ServerAboutToStartEvent event) {
        dev.riftgun.scorched.worldgen.settlement.Network.validate(event.getServer().registryAccess());
        RiftLifecycle.serverStarting(event.getServer());
        dev.riftgun.adventure.structure.ScorchedLibrary.reload(event.getServer());
    }

    @SubscribeEvent
    public static void tagsUpdated(TagsUpdatedEvent event) {
        if (event.getUpdateCause() == TagsUpdatedEvent.UpdateCause.SERVER_DATA_LOAD) {
            dev.riftgun.acid.CorrosionPolicy.invalidate();
            RiftLifecycle.tagsUpdated(event.getRegistryAccess());
        }
    }

    @SubscribeEvent
    public static void clonePlayer(PlayerEvent.Clone event) {
        if (event.getOriginal() instanceof ServerPlayer original && event.getEntity() instanceof ServerPlayer replacement) {
            RiftLifecycle.playerCloned(original, replacement);
        }
    }

    @SubscribeEvent
    public static void adventureReload(net.neoforged.neoforge.event.OnDatapackSyncEvent event) {
        var recipients = event.getPlayer() == null ? event.getPlayerList().getPlayers() : java.util.List.of(event.getPlayer());
        for (ServerPlayer player : recipients) {
            dev.riftgun.network.PortalNetworking.sendAnalysisCatalog(player);
        }
        if (event.getPlayer() != null) return;
        dev.riftgun.adventure.structure.ScorchedLibrary.reload(event.getPlayerList().getServer());
        for (ServerPlayer player : event.getPlayerList().getPlayers()) {
            dev.riftgun.service.RandomRiftManager.recheckNavigation(player);
            dev.riftgun.service.PortalClientSync.snapshot(player, false);
        }
    }

    @SubscribeEvent
    public static void playerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            RiftLifecycle.playerJoined(player);
        }
    }

    @SubscribeEvent
    public static void playerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ImmersivePortalServerCompat.playerLeft(player);
            RiftLifecycle.playerLeft(player);
        }
    }

    @SubscribeEvent
    public static void playerDeath(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            RiftLifecycle.playerRespawned(player);
        }
    }

    @SubscribeEvent
    public static void playerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            dev.riftgun.adventure.AdventureAccess.arrived(player);
            RiftLifecycle.playerChangedDimension(player);
        }
    }

    @SubscribeEvent
    public static void serverTick(ServerTickEvent.Post event) {
        RiftLifecycle.serverTick(event.getServer());
        ImmersivePortalServerCompat.tick(event.getServer());
    }

    @SubscribeEvent
    public static void levelTick(LevelTickEvent.Pre event) {
        RiftLifecycle.levelTickBeforeEntities(event.getLevel());
    }

    @SubscribeEvent
    public static void acidBoat(net.neoforged.neoforge.event.tick.EntityTickEvent.Post event) {
        if (event.getEntity() instanceof net.minecraft.world.entity.vehicle.Boat boat
                && boat.level() instanceof net.minecraft.server.level.ServerLevel
                && dev.riftgun.acid.CorrosionController.inAcid(boat)) {
            boat.lavaHurt();
        }
    }

    @SubscribeEvent
    public static void beginBackgroundTick(ServerTickEvent.Pre event) {
        dev.riftgun.lifecycle.BackgroundBudget.begin();
    }

    @SubscribeEvent
    public static void environmentTick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof net.minecraft.server.level.ServerLevel level) {
            dev.riftgun.acid.CorrosionController.flush(level);
            if (dev.riftgun.scorched.ScorchedWorld.KEY.equals(level.dimension())) {
                dev.riftgun.lifecycle.BackgroundBudget.run(1_000_000,1_000_000,until->dev.riftgun.scorched.Sunlight.flush(level,until));
            }
        }
    }

    @SubscribeEvent
    public static void entityJoined(EntityJoinLevelEvent event) {
        RiftLifecycle.entityJoined(event.getEntity());
        ImmersivePortalServerCompat.entityJoined(event.getEntity());
    }

    @SubscribeEvent
    public static void entityLeft(EntityLeaveLevelEvent event) {
        dev.riftgun.acid.CorrosionController.leave(event.getEntity());
        ImmersivePortalServerCompat.entityLeft(event.getEntity());
        RiftLifecycle.entityLeft(event.getEntity());
    }

    @SubscribeEvent
    public static void projectileImpact(ProjectileImpactEvent event) {
        if (RiftLifecycle.projectileImpact(event.getProjectile(), event.getRayTraceResult())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void acidUnload(net.neoforged.neoforge.event.level.LevelEvent.Unload event) {
        if (event.getLevel() instanceof net.minecraft.server.level.ServerLevel level) {
            dev.riftgun.acid.CorrosionController.unload(level);
            dev.riftgun.portal.SweptPortalIndex.unload(level);
        }
    }

    @SubscribeEvent
    public static void serverStopped(ServerStoppedEvent event) {
        dev.riftgun.adventure.AnalysisCatalog.clear(event.getServer());
        ImmersivePortalServerCompat.clear();
        dev.riftgun.acid.CorrosionController.clear();
        RiftLifecycle.serverStopped(event.getServer());
    }

    @SubscribeEvent
    public static void serverStopping(ServerStoppingEvent event) {
        RiftLifecycle.serverStopping(event.getServer());
    }

    private CommonEvents() {}
}
