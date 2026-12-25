package dev.riftgun.acid;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

public final class CorrosiveSea {
    public static final String ID = "riftgun:corrosive_sea";
    public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION,
        //? if >=1.21.11 {
        /*net.minecraft.resources.Identifier.parse(ID));
        *///?} else {
        net.minecraft.resources.ResourceLocation.parse(ID));
        //?}

    private CorrosiveSea() {}
}
