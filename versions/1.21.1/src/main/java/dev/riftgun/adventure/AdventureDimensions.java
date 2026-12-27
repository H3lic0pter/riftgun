package dev.riftgun.adventure;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import dev.riftgun.config.ServerConfig;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;

public final class AdventureDimensions extends SimpleJsonResourceReloadListener {
    private static volatile Map<ResourceLocation, Definition> definitions = Map.of();

    public AdventureDimensions() {
        super(new Gson(), "riftgun/adventure_dimensions");
    }

    static boolean bypassRestrictions(net.minecraft.server.level.ServerPlayer player, net.minecraft.world.item.ItemStack gun) {
        var config = ServerConfig.VALUES;
        return !config.adventureRestrictions.get()
            || config.adventureCreativeBypass.get() && player.isCreative()
            || config.adventureModuleBypass.get() && dev.riftgun.module.PortalGunModules.hasCreativeModule(
                dev.riftgun.module.PortalGunModules.load(gun));
    }

    public static Map<ResourceLocation, Definition> all() {
        return definitions;
    }

    public record Definition(ResourceLocation dimension, ResourceLocation icon, int order,
                             int centerX, int centerZ, Integer radius, Integer maximumRadius, boolean sheltered) {
        public Definition(ResourceLocation dimension, ResourceLocation icon, int order, int centerX, int centerZ, Integer radius, Integer maximumRadius) {
            this(dimension,icon,order,centerX,centerZ,radius,maximumRadius,false);
        }
        // Server config can load after the first datapack reload.
        public int maximumSearchRadius() {
            return maximumRadius != null ? maximumRadius : ServerConfig.VALUES.adventureMaximumRadius.get();
        }

        public int searchRadius() {
            return Math.min(radius != null ? radius : ServerConfig.VALUES.adventureRadius.get(), maximumSearchRadius());
        }
    }

    private static Integer radius(JsonObject data, String key) {
        if (!data.has(key)) return null;
        int value = data.getAsJsonPrimitive(key).getAsBigDecimal().intValueExact();
        if (value < 1 || value > 30000000) throw new IllegalArgumentException(key);
        return value;
    }

    static Definition parse(JsonObject data) {
        var dimension = ResourceLocation.parse(GsonHelper.getAsString(data, "dimension"));
        var icon = ResourceLocation.parse(GsonHelper.getAsString(data, "icon"));
        var initial = GsonHelper.getAsJsonObject(data, "initial_destination");
        String strategy = GsonHelper.getAsString(initial, "landing_strategy");
        if (!"safe_ground".equals(strategy) && !"sheltered_ground".equals(strategy)) {
            throw new IllegalArgumentException("Unsupported landing strategy");
        }
        Integer radius = radius(initial, "search_radius");
        Integer maximum = radius(initial, "maximum_search_radius");
        if (radius != null && maximum != null && radius > maximum) {
            throw new IllegalArgumentException("Search radius exceeds maximum");
        }
        int x = initial.getAsJsonPrimitive("center_x").getAsBigDecimal().intValueExact();
        int z = initial.getAsJsonPrimitive("center_z").getAsBigDecimal().intValueExact();
        if (Math.abs((long) x) >= 30000000 || Math.abs((long) z) >= 30000000) {
            throw new IllegalArgumentException("Center outside world bounds");
        }
        return new Definition(dimension, icon, GsonHelper.getAsInt(data, "sort_order", 0), x, z, radius, maximum, "sheltered_ground".equals(strategy));
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> resources, ResourceManager manager, ProfilerFiller profiler) {
        var next = new LinkedHashMap<ResourceLocation, Definition>();
        resources.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(entry -> {
            try {
                var def = parse(entry.getValue().getAsJsonObject());
                if (!BuiltInRegistries.ITEM.containsKey(def.icon()) || def.icon().equals(ResourceLocation.withDefaultNamespace("air"))) {
                    throw new IllegalArgumentException("Invalid icon " + def.icon());
                }
                if (next.putIfAbsent(def.dimension(), def) != null) {
                    throw new IllegalArgumentException("Duplicate dimension " + def.dimension());
                }
            } catch (RuntimeException error) {
                LogUtils.getLogger().error("Ignoring invalid adventure dimension {}", entry.getKey(), error);
            }
        });
        definitions = Map.copyOf(next);
        LogUtils.getLogger().info("Loaded {} adventure dimensions", definitions.size());
    }
}
