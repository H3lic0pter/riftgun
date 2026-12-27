package dev.riftgun.adventure;

import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;

public final class DimensionIds {
    private DimensionIds() {}

    public static Identifier of(ResourceKey<Level> dimension) {
        return dimension.identifier();
    }

    public static Identifier parse(String id) {
        return Identifier.parse(id);
    }
}
