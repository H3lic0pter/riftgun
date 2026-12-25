package dev.riftgun.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.riftgun.scorched.ScorchedWorld;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.SurfaceSystem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SurfaceSystem.class)
abstract class ScorchedSpiresMixin {
    // Vanilla gates the pillar generator on a single biome key, before surface rules run.
    @WrapOperation(method = "buildSurface", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/core/Holder;is(Lnet/minecraft/resources/ResourceKey;)Z"))
    private boolean riftgun$includeSpires(Holder<Biome> biome, ResourceKey<Biome> key, Operation<Boolean> original) {
        return original.call(biome, key) || (key == Biomes.ERODED_BADLANDS && biome.is(ScorchedWorld.SPIRES));
    }
}
