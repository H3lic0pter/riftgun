package dev.riftgun.service;

import dev.riftgun.adventure.DimensionIds;
import dev.riftgun.core.config.RiftConfig;
import dev.riftgun.core.config.RiftConfigs;
import dev.riftgun.core.msg.Msg;
import dev.riftgun.data.Destination;
import dev.riftgun.data.PortalDataStore;
import dev.riftgun.data.PortalPlacementMode;
import dev.riftgun.data.PortalPlayerData;
import dev.riftgun.module.PortalGunCapabilities;
import dev.riftgun.navigation.DimensionalTraversalTargets;
import dev.riftgun.fuel.PortalFuelManager;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ChunkPos;

/** Incremental random-destination search. At most one candidate is loaded per player per server tick. */
public final class RandomRiftManager {
    private static final int PREPARATION_TIMEOUT_TICKS = 100;
    private static final int PREPARATION_TICKET_RADIUS = 3;
//? if >=1.21.11 {
    /*private static final TicketType PREPARATION_TICKET =
        dev.riftgun.portal.PortalChunkTickets.RANDOM_RIFT_PREPARATION.get();
*///?} else {
    private static final TicketType<UUID> PREPARATION_TICKET =
        TicketType.create("riftgun_random_rift_preparation", UUID::compareTo);
//?}
    private static final Map<MinecraftServer, Map<UUID, Search>> SEARCHES = new IdentityHashMap<>();
    private static final Map<MinecraftServer, Map<UUID, Long>> COOLDOWNS = new IdentityHashMap<>();
    private static final Map<MinecraftServer, ReferenceCountedLeaseTracker<PreparationTicketKey>>
        PREPARATION_LEASES = new IdentityHashMap<>();

    public static void request(ServerPlayer player, PortalGunLocator.LocatedGun gun) {
        RiftConfig.RandomRiftConfig config = RiftConfigs.server().randomRift();
        if (!config.enabled()) {
            message(player, "message.riftgun.random_rift_disabled");
            return;
        }
        PortalPlayerData data = PortalDataStore.load(player);
        if (!PortalGunCapabilities.resolve(gun.stack(), data.settings().smartDistance()).coordinateOverride()) {
            message(player, "message.riftgun.coordinate_module_required");
            return;
        }
        startSearch(player, gun, config, () -> Search.local(
            player.level().dimension(), player.getX(), player.getZ(), gun.saveReference()));
    }

    /** Saved searches and text destinations share the bounded, cancelable tick lifecycle. */
    public static boolean requestSaved(ServerPlayer player, PortalPlayerData data, Destination destination,
                                       PortalPlacementMode mode, PortalGunLocator.LocatedGun gun,
                                       boolean fromGui, PrecisionPlacementIntent precision) {
        if (destination.adventure()) {
            requestAdventure(player, gun, destination.dimension(), mode, fromGui, precision);
            return true;
        }
        if (!destination.automaticSearch() && destination.infinityText() == null) return false;
        var capabilities = PortalGunCapabilities.resolve(gun.stack(), data.settings().smartDistance());
        String error = SearchKind.DIMENSIONAL.authorizationError(capabilities);
        if (error != null) { message(player, error); return true; }
        if (destination.automaticSearch() && !dev.riftgun.adventure.AdventureAccess.canNavigate(player, gun.stack(), DimensionIds.of(destination.dimension()))) {
            message(player, dev.riftgun.adventure.AdventureAccess.LOCKED);
            return true;
        }
        if (destination.automaticSearch() && !RiftConfigs.server().randomRift().enabled()) {
            message(player, "message.riftgun.random_rift_disabled"); return true;
        }
        var policy = dev.riftgun.api.RiftGunPortalOpenPolicies.evaluate(player);
        if (!policy.allowed()) {
            Msg.displayClientMessage(player, policy.message(), true); return true;
        }
        var fuel = PortalFuelManager.plan(player, gun.stack(), destination.dimension());
        if (!fuel.successful()) { message(player, fuel.errorKey()); return true; }
        startSearch(player, gun, RiftConfigs.server().randomRift(), () -> {
            Search search = Search.dimensional(player.level().dimension(), destination.dimension(),
                0, 0, gun.saveReference());
            search.saved = destination;
            search.mode = mode;
            search.fromGui = fromGui;
            search.precision = precision;
            return search;
        });
        return true;
    }

    public static void requestDimensional(ServerPlayer player, PortalGunLocator.LocatedGun gun,
                                          String dimensionId) {
        RiftConfig config = RiftConfigs.server();
        if (!config.dimensionalTraversal().enabled()) {
            message(player, "message.riftgun.dimensional_traversal_disabled");
            return;
        }
        if (!config.randomRift().enabled()) {
            message(player, "message.riftgun.random_rift_disabled");
            return;
        }
        PortalPlayerData data = PortalDataStore.load(player);
        if (!PortalGunCapabilities.resolve(gun.stack(), data.settings().smartDistance())
            .dimensionalTraversal()) {
            message(player, "message.riftgun.dimensional_traversal_module_required");
            return;
        }
        ServerLevel target = DimensionalTraversalTargets.resolve(player, dimensionId).orElse(null);
        if (target == null) {
            message(player, "message.riftgun.dimension_unavailable");
            return;
        }
        if (!dev.riftgun.adventure.AdventureAccess.canNavigate(player, gun.stack(), DimensionIds.of(target.dimension()))) {
            message(player, dev.riftgun.adventure.AdventureAccess.LOCKED);
            return;
        }
        startSearch(player, gun, config.randomRift(), () -> {
            PortalFuelManager.Plan fuel = PortalFuelManager.plan(
                player, gun.stack(), target.dimension());
            if (!fuel.successful()) {
                message(player, fuel.errorKey());
                return null;
            }
            double centerX = DimensionalTraversalTargets.mapCoordinate(
                player.getX(), player.level(), target);
            double centerZ = DimensionalTraversalTargets.mapCoordinate(
                player.getZ(), player.level(), target);
            return Search.dimensional(player.level().dimension(), target.dimension(),
                centerX, centerZ, gun.saveReference());
        });
    }

    public static void requestAdventure(ServerPlayer player, PortalGunLocator.LocatedGun gun,
                                        net.minecraft.resources.ResourceKey<Level> dimension, PortalPlacementMode mode,
                                        boolean fromGui, PrecisionPlacementIntent precision) {
        var id = DimensionIds.of(dimension);
        var def = dev.riftgun.adventure.AdventureDimensions.all().get(id);
        var target = DimensionalTraversalTargets.resolve(player, id.toString()).orElse(null);
        if (def == null || target == null || !dev.riftgun.adventure.AdventureAccess.has(player, id,
                dev.riftgun.adventure.AdventureAccess.Scope.ENTRANCE)) {
            message(player, "message.riftgun.dimension_unavailable");
            return;
        }
        var policy = dev.riftgun.api.RiftGunPortalOpenPolicies.evaluate(player);
        if (!policy.allowed()) {
            Msg.displayClientMessage(player, policy.message(), true);
            return;
        }
        startSearch(player, gun, RiftConfigs.server().randomRift(), () -> {
            var fuel = PortalFuelManager.plan(player, gun.stack(), target.dimension());
            if (!fuel.successful()) {
                message(player, fuel.errorKey());
                return null;
            }
            Search search = new Search(player.level().dimension(), target.dimension(),
                def.centerX(), def.centerZ(), gun.saveReference(), SearchKind.ADVENTURE);
            search.landing = new LandingSearch.Entrance(def);
            search.mode = mode;
            search.fromGui = fromGui;
            search.precision = precision;
            return search;
        });
    }

    private static void startSearch(ServerPlayer player, PortalGunLocator.LocatedGun gun,
                                    RiftConfig.RandomRiftConfig config,
                                    Supplier<Search> searchFactory) {
        UUID playerId = player.getUUID();
        MinecraftServer server = playerServer(player);
        Map<UUID, Search> serverSearches = searches(server);
        if (serverSearches.containsKey(playerId)) {
            message(player, "message.riftgun.random_rift_searching");
            return;
        }
        int cooldown = cooldownTicks(player);
        if (cooldown > 0) {
            message(player, "message.riftgun.random_rift_cooldown", (cooldown + 19) / 20);
            return;
        }
        if (!RandomRiftSearchPolicy.hasCapacity(
            serverSearches.size(), config.maximumConcurrentSearches())) {
            message(player, "message.riftgun.random_rift_too_many_searches");
            return;
        }
        Search search = searchFactory.get();
        if (search == null) return;
        serverSearches.put(playerId, search);
        message(player, "message.riftgun.random_rift_search_started");
        PortalClientSync.snapshot(player, false, gun);
    }

    public static void tick(MinecraftServer server) {
        if (searches(server).isEmpty()) return;
        DimensionGenerationBudget generationBudget = new DimensionGenerationBudget();
        for (UUID playerId : new ArrayList<>(searches(server).keySet())) {
            Search search = searches(server).get(playerId);
            ServerPlayer player = server.getPlayerList().getPlayer(playerId);
            if (search == null || player == null) {
                cancel(server, playerId);
                continue;
            }
            tickSearch(player, search, generationBudget);
        }
    }

    public static Snapshot snapshot(ServerPlayer player) {
        return new Snapshot(RiftConfigs.server().randomRift().enabled(),
            searches(playerServer(player)).containsKey(player.getUUID()), cooldownTicks(player));
    }

    public static void recheckNavigation(ServerPlayer player) {
        MinecraftServer server = playerServer(player);
        Search search = searches(server).get(player.getUUID());
        if (search == null) return;
        if (!search.validEntrance(player)) {
            cancel(server, player.getUUID());
            return;
        }
        if (!search.requiresNavigation()) return;
        var gun = PortalGunLocator.resolveReference(player, search.gunReference).orElse(null);
        if (gun == null || !dev.riftgun.adventure.AdventureAccess.canNavigate(
                player, gun.stack(), DimensionIds.of(search.targetDimension))) {
            cancel(server, player.getUUID());
        }
    }

    public static void playerLeft(ServerPlayer player) {
        cancel(playerServer(player), player.getUUID());
        cooldowns(playerServer(player)).remove(player.getUUID());
    }

    public static void playerChangedDimension(ServerPlayer player) {
        cancel(playerServer(player), player.getUUID());
    }

    public static void cancelAll(MinecraftServer server) {
        Map<UUID, Search> searches = SEARCHES.remove(server);
        if (searches != null) {
            for (Search search : searches.values()) releasePreparation(server, search);
        }
        PREPARATION_LEASES.remove(server);
    }

    public static void reset() {
        for (MinecraftServer server : new ArrayList<>(SEARCHES.keySet())) {
            cancelAll(server);
        }
        SEARCHES.clear();
        COOLDOWNS.clear();
        PREPARATION_LEASES.clear();
    }

    private static boolean matchesSaved(Search search, PortalPlayerData data) {
        return search.saved == null || search.saved.equals(data.destination(search.saved.id()).orElse(null));
    }

    private static void tickSearch(ServerPlayer player, Search search,
                                   DimensionGenerationBudget generationBudget) {
        RiftConfig.RandomRiftConfig config = RiftConfigs.server().randomRift();
        PortalGunLocator.LocatedGun gun = PortalGunLocator.resolveReference(player, search.gunReference)
            .orElse(null);
        if ((!config.enabled() && search.kind != SearchKind.ADVENTURE
                && (search.saved == null || search.saved.automaticSearch()))
            || !player.isAlive() || !player.level().dimension().equals(search.sourceDimension) || gun == null) {
            cancel(playerServer(player), player.getUUID());
            message(player, "message.riftgun.random_rift_canceled");
            return;
        }
        PortalPlayerData data = search.validateData(player);
        if (!matchesSaved(search, data)) {
            cancel(playerServer(player), player.getUUID());
            message(player, "message.riftgun.random_rift_canceled");
            PortalClientSync.snapshot(player, false, gun);
            return;
        }
        PortalGunCapabilities capabilities = PortalGunCapabilities.resolve(
            gun.stack(), data.settings().smartDistance());
        String authorizationError = search.kind.authorizationError(capabilities);
        if (!search.validEntrance(player)) {
            cancel(playerServer(player), player.getUUID());
            message(player, "message.riftgun.random_rift_canceled");
            PortalClientSync.snapshot(player, false, gun);
            return;
        }
        if (search.requiresNavigation()
                && !dev.riftgun.adventure.AdventureAccess.canNavigate(player, gun.stack(), DimensionIds.of(search.targetDimension))) {
            cancel(playerServer(player), player.getUUID());
            message(player, dev.riftgun.adventure.AdventureAccess.LOCKED);
            PortalClientSync.snapshot(player, false, gun);
            return;
        }
        if (authorizationError != null) {
            cancel(playerServer(player), player.getUUID());
            message(player, authorizationError);
            return;
        }

        if (search.saved != null && !search.dimensionPrepared) {
            var policy = dev.riftgun.api.RiftGunPortalOpenPolicies.evaluate(player);
            var fuel = PortalFuelManager.plan(player, gun.stack(), search.targetDimension);
            if (!policy.allowed() || !fuel.successful()) {
                cancel(playerServer(player), player.getUUID());
                if (!policy.allowed()) Msg.displayClientMessage(player, policy.message(), true);
                else message(player, fuel.errorKey());
                PortalClientSync.snapshot(player, false, gun);
                return;
            }
            try {
                if (search.saved.infinityText() != null
                    && !dev.riftgun.compat.infinity.InfiniteDimensionsCompat.prepare(
                        player, search.saved, search.dimensionPreparation, generationBudget)) {
                    return;
                }
                search.dimensionPrepared = true;
            } catch (RuntimeException error) {
                cancel(playerServer(player), player.getUUID());
                String key = error.getMessage();
                message(player, key != null && (key.startsWith("message.riftgun.") || key.startsWith("error.infinity."))
                    ? key : "message.riftgun.infinity_generation_failed");
                com.mojang.logging.LogUtils.getLogger().warn("Deferred Rift Gun destination failed", error);
                PortalClientSync.snapshot(player, false, gun);
                return;
            }
        }
        ServerLevel level = playerServer(player).getLevel(search.targetDimension);
        if (level == null) {
            cancel(playerServer(player), player.getUUID());
            message(player, "message.riftgun.dimension_unavailable");
            return;
        }
        long now = level.getGameTime();
        if (search.saved != null && !search.saved.automaticSearch()) {
            searches(playerServer(player)).remove(player.getUUID());
            data = PortalDataStore.load(player);
            if (!matchesSaved(search, data)) {
                message(player, "message.riftgun.random_rift_canceled");
                PortalClientSync.snapshot(player, false, gun);
                return;
            }
            boolean opened = PortalOpenCoordinator.openResolvedSaved(player, data, search.saved,
                search.saved, search.mode, gun, search.fromGui, search.precision);
            PortalClientSync.snapshot(player, false, gun);
            if (opened && search.fromGui) PortalClientSync.portalOpened(player);
            return;
        }
        if (search.saved != null && !search.centerInitialized) {
            search.centerX = DimensionalTraversalTargets.mapCoordinate(player.getX(), player.level(), level);
            search.centerZ = DimensionalTraversalTargets.mapCoordinate(player.getZ(), player.level(), level);
            search.centerInitialized = true;
        }
        if (!search.preparing()) {
            beginCandidate(level, search, config, now);
            if (!search.preparing()) finishIfExhausted(player, gun, search);
            return;
        }
        RandomRiftSearchPolicy.CandidateProbe probe = RandomRiftSearchPolicy.candidateProbe(
            search.candidateX >> 4, search.candidateZ >> 4, minimumBuildHeight(level));
        if (!level.isPositionEntityTicking(new BlockPos(probe.x(), probe.y(), probe.z()))) {
            if (now - search.preparationStartedAt >= PREPARATION_TIMEOUT_TICKS) {
                removePreparationTicket(level, search);
                search.clearCandidate();
                finishIfExhausted(player, gun, search);
            }
            return;
        }

        removePreparationTicket(level, search);
        BlockPos target = search.landing.inspect(level, search.candidateX, search.candidateZ);
        search.clearCandidate();
        if (target != null) {
            long time = now;
            Destination destination = new Destination(UUID.randomUUID(), "Unknown Rift",
                PortalPlayerData.DEFAULT_GROUP_ID, level.dimension(), target.getX() + 0.5,
                target.getY(), target.getZ() + 0.5, player.getYRot(), time, 0L, false);
            searches(playerServer(player)).remove(player.getUUID());
            data = PortalDataStore.load(player);
            if (!matchesSaved(search, data)) {
                message(player, "message.riftgun.random_rift_canceled");
                PortalClientSync.snapshot(player, false, gun);
                return;
            }
            boolean opened;
            if (search.saved != null) {
                opened = PortalOpenCoordinator.openResolvedSaved(player, data, search.saved, destination,
                    search.mode, gun, search.fromGui, search.precision);
            } else if (search.precision != null) {
                opened = PortalOpenCoordinator.openTransientPrecision(player, data, destination,
                    search.mode, gun, search.precision);
            } else {
                opened = PortalOpenCoordinator.openTransient(player, data, destination, search.mode, gun, search.fromGui);
            }
            if (opened) {
                if (search.kind != SearchKind.ADVENTURE) dev.riftgun.portal.GunProgress.markRandom(player);
                int cooldownTicks = config.cooldownTicks();
                if (cooldownTicks > 0) cooldowns(playerServer(player)).put(player.getUUID(), time + cooldownTicks);
            }
            PortalClientSync.snapshot(player, false, gun);
            if (opened && search.fromGui) PortalClientSync.portalOpened(player);
            return;
        }
        finishIfExhausted(player, gun, search);
    }

    private static void beginCandidate(ServerLevel level, Search search,
                                       RiftConfig.RandomRiftConfig config, long now) {
        var column = search.landing.sample(level, search.centerX, search.centerZ, search.attempts, config);
        if (column == null) {
            search.attempts++;
            return;
        }
        search.beginCandidate(column.x(), column.z(), now);
        addPreparationTicket(level, search);
    }

    static BlockPos inspectCandidate(ServerLevel level, int x, int z) {
        return LandingSearch.Random.INSTANCE.inspect(level, x, z);
    }

    private static void finishIfExhausted(ServerPlayer player, PortalGunLocator.LocatedGun gun,
                                          Search search) {
        int limit = RiftConfigs.server().randomRift().maximumAttempts();
        if (search.attempts < (search.kind == SearchKind.ADVENTURE ? Math.max(2, limit) : limit)) return;
        searches(playerServer(player)).remove(player.getUUID());
        message(player, "message.riftgun.random_rift_failed");
        PortalClientSync.snapshot(player, false, gun);
    }

    private static void addPreparationTicket(ServerLevel level, Search search) {
//? if >=1.21.11 {
        /*PreparationTicketKey lease = new PreparationTicketKey(
            level.dimension(), search.candidateChunk, PREPARATION_TICKET_RADIUS);
        if (preparationLeases(level.getServer()).acquire(lease)) {
            level.getChunkSource().addTicketWithRadius(
                PREPARATION_TICKET, search.candidateChunk, PREPARATION_TICKET_RADIUS);
        }
        search.preparationLease = lease;
*///?} else {
        level.getChunkSource().addRegionTicket(PREPARATION_TICKET, search.candidateChunk,
            PREPARATION_TICKET_RADIUS, search.ticketId, true);
//?}
    }

    private static void removePreparationTicket(ServerLevel level, Search search) {
        if (!search.preparing()) return;
//? if >=1.21.11 {
        /*PreparationTicketKey lease = search.preparationLease;
        if (lease == null) return;
        if (preparationLeases(level.getServer()).release(lease)) {
            level.getChunkSource().removeTicketWithRadius(
                PREPARATION_TICKET, search.candidateChunk, PREPARATION_TICKET_RADIUS);
        }
        search.preparationLease = null;
*///?} else {
        level.getChunkSource().removeRegionTicket(PREPARATION_TICKET, search.candidateChunk,
            PREPARATION_TICKET_RADIUS, search.ticketId, true);
//?}
    }

    private static void releasePreparation(MinecraftServer server, Search search) {
        if (!search.preparing()) return;
        ServerLevel level = server.getLevel(search.targetDimension);
        if (level != null) removePreparationTicket(level, search);
//? if >=1.21.11 {
        /*else if (search.preparationLease != null) {
            preparationLeases(server).release(search.preparationLease);
            search.preparationLease = null;
        }
*///?}
        search.clearCandidate();
    }

    private static void cancel(MinecraftServer server, UUID playerId) {
        Search search = searches(server).remove(playerId);
        if (search != null && server != null) releasePreparation(server, search);
    }

    private static MinecraftServer playerServer(ServerPlayer player) {
//? if >=1.21.11 {
        /*return player.level().getServer();
*///?} else {
        return player.getServer();
//?}
    }

    private static Map<UUID, Search> searches(MinecraftServer server) {
        return SEARCHES.computeIfAbsent(server, ignored -> new LinkedHashMap<>());
    }

    private static Map<UUID, Long> cooldowns(MinecraftServer server) {
        return COOLDOWNS.computeIfAbsent(server, ignored -> new HashMap<>());
    }

    private static ReferenceCountedLeaseTracker<PreparationTicketKey> preparationLeases(
        MinecraftServer server
    ) {
        return PREPARATION_LEASES.computeIfAbsent(server,
            ignored -> new ReferenceCountedLeaseTracker<>());
    }

    private static int cooldownTicks(ServerPlayer player) {
        long remaining = cooldowns(playerServer(player)).getOrDefault(player.getUUID(), 0L) - player.level().getGameTime();
        if (remaining <= 0) {
            cooldowns(playerServer(player)).remove(player.getUUID());
            return 0;
        }
        return (int) Math.min(Integer.MAX_VALUE, remaining);
    }

    static int minimumBuildHeight(ServerLevel level) {
//? if >=1.21.11 {
        /*return level.dimensionType().minY();
*///?} else {
        return level.getMinBuildHeight();
//?}
    }

    static int maximumBuildHeight(ServerLevel level) {
//? if >=1.21.11 {
        /*return level.dimensionType().minY() + level.dimensionType().height();
*///?} else {
        return level.getMaxBuildHeight();
//?}
    }

    private static void message(ServerPlayer player, String key, Object... arguments) {
        Msg.displayClientMessage(player, Component.translatable(key, arguments), true);
    }

    public record Snapshot(boolean enabled, boolean searching, int cooldownTicks) {}

    private record PreparationTicketKey(net.minecraft.resources.ResourceKey<Level> dimension,
                                        ChunkPos chunk, int radius) {}

    private enum SearchKind {
        ADVENTURE {
            @Override
            String authorizationError(PortalGunCapabilities capabilities) {
                return null;
            }
        },
        LOCAL {
            @Override
            String authorizationError(PortalGunCapabilities capabilities) {
                return capabilities.coordinateOverride()
                    ? null : "message.riftgun.coordinate_module_required";
            }
        },
        DIMENSIONAL {
            @Override
            String authorizationError(PortalGunCapabilities capabilities) {
                if (!RiftConfigs.server().dimensionalTraversal().enabled()) {
                    return "message.riftgun.dimensional_traversal_disabled";
                }
                return capabilities.dimensionalTraversal()
                    ? null : "message.riftgun.dimensional_traversal_module_required";
            }
        };

        abstract String authorizationError(PortalGunCapabilities capabilities);
    }

    private static final class Search {
        private final net.minecraft.resources.ResourceKey<Level> sourceDimension;
        private final net.minecraft.resources.ResourceKey<Level> targetDimension;
        private double centerX;
        private double centerZ;
        private Destination saved;
        private PortalPlacementMode mode = PortalPlacementMode.FRONT;
        private boolean fromGui = true;
        private PrecisionPlacementIntent precision;
        private boolean dimensionPrepared;
        private boolean centerInitialized;
        private final DeferredDimensionPreparation dimensionPreparation = new DeferredDimensionPreparation();
        private final CompoundTag gunReference;
        private final SearchKind kind;
        private LandingSearch landing = LandingSearch.Random.INSTANCE;
        private Object revision;
        private PortalPlayerData validated;

        private PortalPlayerData validateData(ServerPlayer player) {
            Object current = PortalDataStore.revision(player);
            if (validated == null || current != revision) {
                validated = PortalDataStore.load(player);
                revision = current;
            }
            return validated;
        }

        private boolean validEntrance(ServerPlayer player) {
            if (!(landing instanceof LandingSearch.Entrance entrance)) return true;
            var id = DimensionIds.of(targetDimension);
            return entrance.definition().equals(dev.riftgun.adventure.AdventureDimensions.all().get(id))
                && dev.riftgun.adventure.AdventureAccess.has(player, id,
                    dev.riftgun.adventure.AdventureAccess.Scope.ENTRANCE);
        }
        private final UUID ticketId = UUID.randomUUID();
        private int attempts;
        private int candidateX;
        private int candidateZ;
        private ChunkPos candidateChunk;
        private PreparationTicketKey preparationLease;
        private long preparationStartedAt;

        private static Search local(net.minecraft.resources.ResourceKey<Level> dimension,
                                    double centerX, double centerZ, CompoundTag gunReference) {
            return new Search(dimension, dimension, centerX, centerZ, gunReference, SearchKind.LOCAL);
        }

        private static Search dimensional(
            net.minecraft.resources.ResourceKey<Level> sourceDimension,
            net.minecraft.resources.ResourceKey<Level> targetDimension,
            double centerX, double centerZ, CompoundTag gunReference
        ) {
            return new Search(sourceDimension, targetDimension, centerX, centerZ,
                gunReference, SearchKind.DIMENSIONAL);
        }

        private Search(net.minecraft.resources.ResourceKey<Level> sourceDimension,
                       net.minecraft.resources.ResourceKey<Level> targetDimension,
                       double centerX, double centerZ, CompoundTag gunReference,
                       SearchKind kind) {
            this.sourceDimension = sourceDimension;
            this.targetDimension = targetDimension;
            this.centerX = centerX;
            this.centerZ = centerZ;
            this.gunReference = gunReference;
            this.kind = kind;
        }

        private boolean preparing() {
            return candidateChunk != null;
        }

        private void beginCandidate(int x, int z, long now) {
            attempts++;
            candidateX = x;
            candidateZ = z;
            candidateChunk = new ChunkPos(x >> 4, z >> 4);
            preparationStartedAt = now;
        }

        private boolean requiresNavigation() {
            return kind == SearchKind.DIMENSIONAL && (saved == null || saved.automaticSearch());
        }

        private void clearCandidate() {
            candidateChunk = null;
            preparationStartedAt = 0L;
        }
    }

    private RandomRiftManager() {}
}
