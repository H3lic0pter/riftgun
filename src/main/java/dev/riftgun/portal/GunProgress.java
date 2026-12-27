package dev.riftgun.portal;

import dev.riftgun.core.nbt.Nbt;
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
//? if <1.21.11 {
import net.minecraft.resources.ResourceLocation;
//?} else {
/*import net.minecraft.resources.Identifier;
*///?}
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
//? if <1.21.11 {
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.SpectralArrow;
//?} else {
/*import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.arrow.SpectralArrow;
*///?}
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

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
        //? if <1.21.11 {
        var server = player.getServer();
        if (server == null) return;
        var entry = server.getAdvancements().get(ResourceLocation.fromNamespaceAndPath("riftgun", "gun/" + name));
        //?} else {
        /*var level = player.level();
        if (level == null) return;
        var server = level.getServer();
        var entry = server.getAdvancements().get(Identifier.fromNamespaceAndPath("riftgun", "gun/" + name));
        *///?}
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
        exit.getPersistentData().putBoolean(APERTURE, Nbt.getBoolean(entry.getPersistentData(), APERTURE));
        exit.getPersistentData().putBoolean(RANDOM, Nbt.getBoolean(entry.getPersistentData(), RANDOM));
    }

    public static void markRandom(ServerPlayer player) {
        for (var portal : PortalInstances.opened(player, PortalFunctionMode.COORDINATE_TRAVEL)) {
            portal.getPersistentData().putBoolean(RANDOM, true);
        }
    }

    //? if <1.21.11 {
    public static void crisis(ServerPlayer player, ResourceLocation id) {
    //?} else {
    /*public static void crisis(ServerPlayer player, Identifier id) {
    *///?}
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
        //? if <1.21.11 {
        var saved = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        var entry = player.server.getAdvancements().get(ResourceLocation.parse("riftgun:gun/lucky"));
        //?} else {
        /*var saved = player.getPersistentData().getCompoundOrEmpty(Player.PERSISTED_NBT_TAG);
        var entry = player.level().getServer().getAdvancements().get(Identifier.parse("riftgun:gun/lucky"));
        *///?}
        if (entry == null) return;
        var progress = player.getAdvancements().getOrStartProgress(entry);
        if (progress.isDone()) return;
        int mask = progress.hasProgress() ? Nbt.getInt(saved, EFFECTS) : 0;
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
            transferred(moved, portal.ownerId(), cross, Nbt.getBoolean(portal.getPersistentData(), APERTURE));
            return;
        }
        if (!cross && departure.distanceToSqr(player.position()) >= 10000.0 * 10000.0) grant(player, "distance");
        if (portal.crisis().configuration().unstable()) grant(player, "unstable");
        if (Nbt.getBoolean(portal.getPersistentData(), RANDOM)) grant(player, "random");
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

    public static void tick(ServerPlayer player) {
        if (STREAKS.isEmpty()) return;
        var streak = STREAKS.get(player);
        if (streak == null) return;
        if (player.onGround()) streak.fall(false);
        long now = player.level().getServer().overworld().getGameTime();
        if (!player.isAlive() || streak.expired(now)) STREAKS.remove(player);
        else checkBorder(player, streak, now);
    }

    public static void transferred(Entity moved, UUID ownerId, boolean cross, boolean aperture) {
        if (moved instanceof Player || !(moved instanceof ItemEntity || moved instanceof LivingEntity)) return;
        //? if <1.21.11 {
        if (ownerId == null || moved.getServer() == null) return;
        var owner = moved.getServer().getPlayerList().getPlayer(ownerId);
        //?} else {
        /*if (ownerId == null || moved.level().getServer() == null) return;
        var owner = moved.level().getServer().getPlayerList().getPlayer(ownerId);
        *///?}
        if (owner == null) return;
        if (moved instanceof ItemEntity item) {
            grant(owner, "delivery");
            if (aperture && item.getItem().is(Items.CAKE)) grant(owner, "cake");
        } else if (moved instanceof LivingEntity) {
            //? if <1.21.11 {
            if (moved.getType().is(PortalEntityTags.BOSSES)) {
            //?} else {
            /*if (moved.getType().builtInRegistryHolder().is(PortalEntityTags.BOSSES)) {
            *///?}
                if (cross) grant(owner, "boss");
            } else {
                grant(owner, moved instanceof Enemy ? "hostile" : "cute");
            }
        }
    }

    public static void hit(LivingEntity victim, net.minecraft.world.damagesource.DamageSource source) {
        if (!(victim instanceof Enemy)) return;
        var direct = source.getDirectEntity();
        if (!(direct instanceof Arrow || direct instanceof SpectralArrow)) return;
        if (direct instanceof net.minecraft.world.entity.projectile.Projectile arrow
                && source.getEntity() instanceof ServerPlayer shooter
                && PortalProjectileState.count(arrow) > 0) grant(shooter, "arrow");
    }
}
