package dev.riftgun.portal;

import dev.riftgun.appearance.PortalGunSkin;
import dev.riftgun.module.PortalEntityTags;
import dev.riftgun.module.PortalGunModules;
import dev.riftgun.module.PortalModuleKind;
import dev.riftgun.module.PortalModuleRegistry;
import dev.riftgun.pairing.PortalFunctionMode;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.arrow.SpectralArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = "riftgun")
public final class GunProgress {
    private static final String RANDOM = "riftgun:random_destination";
    private static final String APERTURE = "riftgun:aperture_skin";
    private static final String EFFECTS = "riftgun:experienced_crises";
    private static final Map<ServerPlayer, TransitStreak> STREAKS = new WeakHashMap<>();

    private GunProgress() {}

    private static void grant(ServerPlayer player, String name) {
        grant(player, name, "get");
    }

    private static void grant(ServerPlayer player, String name, String criterion) {
        var level = player.level();
        if (level == null) return;
        var server = level.getServer();
        var entry = server.getAdvancements().get(Identifier.fromNamespaceAndPath("riftgun", "gun/" + name));
        if (entry != null) player.getAdvancements().award(entry, criterion);
    }

    private static EnumMap<PortalModuleKind, Integer> counts(List<ItemStack> items) {
        var counts = new EnumMap<PortalModuleKind, Integer>(PortalModuleKind.class);
        for (var item : items) {
            if (item.isEmpty()) continue;
            PortalModuleRegistry.find(item).ifPresent(module ->
                counts.merge(module.kind(), item.getCount(), Integer::sum));
        }
        return counts;
    }

    public static void installed(ServerPlayer player, List<ItemStack> before, List<ItemStack> after) {
        var current = counts(after);
        var previous = counts(before);
        boolean added = current.entrySet().stream().anyMatch(entry ->
            entry.getValue() > previous.getOrDefault(entry.getKey(), 0));
        if (!added) return;
        grant(player, "modules");
        current.remove(PortalModuleKind.CREATIVE);
        if (current.size() >= 12) grant(player, "many");
    }

    public static void styled(ServerPlayer player) {
        grant(player, "style");
    }

    public static void opened(ServerPlayer player, ItemStack gun, boolean paired) {
        grant(player, "open");
        if (paired) grant(player, "pair");
        var installed = counts(PortalGunModules.load(gun));
        if (installed.containsKey(PortalModuleKind.ZERO_POINT_FUEL)) grant(player, "perpetual");
        var mode = paired ? PortalFunctionMode.PORTAL_PAIRING : PortalFunctionMode.COORDINATE_TRAVEL;
        boolean aperture = "riftgun:aperture_ish".equals(PortalGunSkin.current(gun));
        for (var portal : PortalInstances.opened(player, mode)) {
            portal.getPersistentData().putBoolean(APERTURE, aperture);
        }
    }

    static void checkSize(ServerPlayer player, PortalGeometry... opened) {
        for (var geometry : opened) {
            if (geometry.expanded()) {
                grant(player, "bigger");
                return;
            }
        }
    }

    static void copyOpening(PortalEntity entry, PortalEntity exit) {
        exit.getPersistentData().putBoolean(APERTURE, entry.getPersistentData().getBooleanOr(APERTURE, false));
        exit.getPersistentData().putBoolean(RANDOM, entry.getPersistentData().getBooleanOr(RANDOM, false));
    }

    public static void markRandom(ServerPlayer player) {
        for (var portal : PortalInstances.opened(player, PortalFunctionMode.COORDINATE_TRAVEL)) {
            portal.getPersistentData().putBoolean(RANDOM, true);
        }
    }

    public static void crisis(ServerPlayer player, Identifier id) {
        if (!id.getNamespace().equals("riftgun")) return;
        int bit = switch (id.getPath()) {
            case "high_altitude_fall" -> 1;
            case "lava_hazard" -> 2;
            case "spatial_tear" -> 4;
            case "weakness" -> 8;
            case "nausea" -> 16;
            default -> 0;
        };
        if (bit == 0) return;
        // Vanilla counts three milestones. Keep the identities across player respawns.
        var saved = player.getPersistentData().getCompoundOrEmpty(Player.PERSISTED_NBT_TAG);
        var entry = player.level().getServer().getAdvancements().get(Identifier.parse("riftgun:gun/lucky"));
        if (entry == null) return;
        var progress = player.getAdvancements().getOrStartProgress(entry);
        if (progress.isDone()) return;
        int mask = progress.hasProgress() ? saved.getIntOr(EFFECTS, 0) : 0;
        if ((mask & bit) != 0 || Integer.bitCount(mask) >= 3) return;
        saved.putInt(EFFECTS, mask | bit);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, saved);
        grant(player, "lucky", switch (Integer.bitCount(mask)) {
            case 0 -> "first";
            case 1 -> "second";
            default -> "third";
        });
    }

    static void travel(PortalEntity portal, Entity moved, Vec3 departure, boolean falling) {
        boolean cross = portal.level() != moved.level();
        if (!(moved instanceof ServerPlayer player)) {
            transferred(moved, portal.ownerId(), cross, portal.getPersistentData().getBooleanOr(APERTURE, false));
            return;
        }
        if (!cross && departure.distanceToSqr(player.position()) >= 10000.0 * 10000.0) grant(player, "distance");
        if (portal.crisis().configuration().unstable()) grant(player, "unstable");
        if (portal.getPersistentData().getBooleanOr(RANDOM, false)) grant(player, "random");
        var destination = player.level().dimension();
        if (destination == Level.OVERWORLD) grant(player, "tourist", "overworld");
        if (destination == Level.NETHER) grant(player, "tourist", "nether");
        if (destination == Level.END) grant(player, "tourist", "end");

        var streak = STREAKS.computeIfAbsent(player, ignored -> new TransitStreak());
        long now = player.level().getServer().overworld().getGameTime();
        streak.watchBorder(destination, now);
        checkBorder(player, streak, now);
        boolean drop = falling && portal.orientation() != PortalOrientation.VERTICAL;
        if (drop) grant(player, "fall");
        if (streak.fall(drop)) grant(player, "terminal");
        if (streak.repeat(portal.pairId(), now)) grant(player, "deja");
    }

    private static void checkBorder(ServerPlayer player, TransitStreak streak, long now) {
        if (!streak.watchingBorder(player.level().dimension(), now)) return;
        double distance = player.level().getWorldBorder().getDistanceToBorder(player);
        if (streak.reachedBorder(distance, player.requestedViewDistance(), player.level().getServer().getPlayerList().getViewDistance())) {
            grant(player, "edge");
        }
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || STREAKS.isEmpty()) return;
        var streak = STREAKS.get(player);
        if (streak == null) return;
        if (player.onGround()) streak.fall(false);
        long now = player.level().getServer().overworld().getGameTime();
        if (!player.isAlive() || streak.expired(now)) STREAKS.remove(player);
        else checkBorder(player, streak, now);
    }

    public static void transferred(Entity moved, UUID ownerId, boolean cross, boolean aperture) {
        if (moved instanceof Player || !(moved instanceof ItemEntity || moved instanceof LivingEntity)) return;
        if (ownerId == null || moved.level().getServer() == null) return;
        var owner = moved.level().getServer().getPlayerList().getPlayer(ownerId);
        if (owner == null) return;
        if (moved instanceof ItemEntity item) {
            grant(owner, "delivery");
            if (aperture && item.getItem().is(Items.CAKE)) grant(owner, "cake");
        } else if (moved instanceof LivingEntity) {
            if (moved.getType().builtInRegistryHolder().is(PortalEntityTags.BOSSES)) {
                if (cross) grant(owner, "boss");
            } else {
                grant(owner, moved instanceof Enemy ? "hostile" : "cute");
            }
        }
    }

    @SubscribeEvent
    public static void hit(LivingDamageEvent.Post event) {
        if (event.getHealthDamage() <= 0 || !(event.getEntity() instanceof Enemy)) return;
        var direct = event.getSource().getDirectEntity();
        if (!(direct instanceof Arrow || direct instanceof SpectralArrow)) return;
        if (direct instanceof net.minecraft.world.entity.projectile.Projectile arrow
                && event.getSource().getEntity() instanceof ServerPlayer shooter
                && PortalProjectileState.count(arrow) > 0) grant(shooter, "arrow");
    }
}
