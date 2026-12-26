package dev.riftgun.acid;

import dev.riftgun.core.config.RiftConfig;
import dev.riftgun.core.config.RiftConfigs;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import java.util.IdentityHashMap;
import java.util.Map;

public record CorrosionPolicy(double speed, int cap) {
    private static final CorrosionPolicy NORMAL = new CorrosionPolicy(1, 10);
    private static final CorrosionPolicy IMMUNE = new CorrosionPolicy(0, 0);
    private static final Map<EntityType<?>, CorrosionPolicy> CACHE = new IdentityHashMap<>();
    private static RiftConfig.CorrosionConfig snapshot;

    public static boolean validTarget(Object value) {
        return value instanceof String id && id.matches("#?[a-z0-9_.-]+:[a-z0-9_./-]+");
    }

    public static boolean validRule(Object value) {
        if (!(value instanceof String rule)) return false;
        String[] parts = rule.split(",", -1);
        if (parts.length != 3 || !validTarget(parts[0])) return false;
        try {
            double speed = Double.parseDouble(parts[1]);
            int cap = Integer.parseInt(parts[2]);
            return Double.isFinite(speed) && speed > 0 && cap >= 1 && cap <= 10;
        } catch (NumberFormatException invalid) {
            return false;
        }
    }

    public static void invalidate() {
        CACHE.clear();
    }

    public static CorrosionPolicy forType(EntityType<?> type) {
        var config = RiftConfigs.server().corrosion();
        if (!config.enabled()) return IMMUNE;
        if (config != snapshot) {
            invalidate();
            snapshot = config;
        }
        return CACHE.computeIfAbsent(type, CorrosionPolicy::resolve);
    }

    private static CorrosionPolicy resolve(EntityType<?> type) {
        String id = BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();
        if (id.equals("riftgun:acid_drowned") || id.equals("riftgun:acid_silverfish")) return IMMUNE;
        for (String target : snapshot.immuneEntities()) {
            if (matches(type, id, target)) return IMMUNE;
        }
        CorrosionPolicy tagRule = null;
        for (String rule : snapshot.resistances()) {
            String[] parts = rule.split(",");
            if (!matches(type, id, parts[0])) continue;
            var policy = new CorrosionPolicy(Double.parseDouble(parts[1]), Integer.parseInt(parts[2]));
            if (id.equals(parts[0])) return policy;
            if (tagRule == null) tagRule = policy;
        }
        return tagRule == null ? NORMAL : tagRule;
    }

    private static boolean matches(EntityType<?> type, String id, String target) {
        if (!target.startsWith("#")) return target.equals(id);
        //? if >=1.21.11 {
        /*var key = net.minecraft.resources.Identifier.parse(target.substring(1));
        for (var holder : BuiltInRegistries.ENTITY_TYPE.getTagOrEmpty(TagKey.create(Registries.ENTITY_TYPE, key))) {
            if (holder.value() == type) return true;
        }
        return false;
        *///?} else {
        var key = net.minecraft.resources.ResourceLocation.parse(target.substring(1));
        return type.is(TagKey.create(Registries.ENTITY_TYPE, key));
        //?}
    }
}
