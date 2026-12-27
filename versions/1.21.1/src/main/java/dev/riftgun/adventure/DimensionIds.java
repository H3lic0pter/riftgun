package dev.riftgun.adventure;

import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

public final class DimensionIds {
    private DimensionIds() {}

    public static ResourceLocation of(ResourceKey<Level> dimension) {
        return dimension.location();
    }

    public static ResourceLocation parse(String id) {
        return ResourceLocation.parse(id);
    }
}
