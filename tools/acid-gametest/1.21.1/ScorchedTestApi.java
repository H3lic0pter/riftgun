package dev.riftgun.scorched;

import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.biome.MobSpawnSettings;

public final class ScorchedTestApi {
    public static ResourceLocation id(String namespace, String path) {
        return ResourceLocation.fromNamespaceAndPath(namespace,path);
    }

    public static String path(ResourceKey<?> key) {
        return key.location().getPath();
    }

    static EntityType<?> entity(MobSpawnSettings.SpawnerData entry) {
        return entry.type;
    }

    private ScorchedTestApi() {}
}
