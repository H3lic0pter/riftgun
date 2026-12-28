package dev.riftgun.scorched;

import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.biome.MobSpawnSettings;

public final class ScorchedTestApi {
    public static Identifier id(String namespace, String path) {
        return Identifier.fromNamespaceAndPath(namespace,path);
    }

    public static String path(ResourceKey<?> key) {
        return key.identifier().getPath();
    }

    static EntityType<?> entity(net.minecraft.util.random.Weighted<MobSpawnSettings.SpawnerData> entry) {
        return entry.value().type();
    }

    private ScorchedTestApi() {}
}
