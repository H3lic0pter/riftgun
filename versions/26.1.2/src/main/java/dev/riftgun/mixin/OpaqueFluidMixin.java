package dev.riftgun.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.riftgun.fuel.PortalFluids;
import dev.riftgun.scorched.fluid.GlowJuice;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.block.FluidStateModelSet;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.world.level.material.Fluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FluidStateModelSet.class)
abstract class OpaqueFluidMixin {
    // Water sprites imply translucency in 26. Keep their animation but use the original solid layer.
    @ModifyReturnValue(method = "bake", at = @At("RETURN"))
    private static Map<Fluid, FluidModel> riftgun$opaqueFluids(Map<Fluid, FluidModel> baked) {
        var models = new HashMap<>(baked);
        riftgun$solid(models, GlowJuice.SOURCE.get(), GlowJuice.FLOWING.get());
        riftgun$solid(models, PortalFluids.UNSTABLE.get(), PortalFluids.FLOWING_UNSTABLE.get());
        riftgun$solid(models, PortalFluids.PORTAL.get(), PortalFluids.FLOWING_PORTAL.get());
        riftgun$solid(models, PortalFluids.DIMENSIONAL.get(), PortalFluids.FLOWING_DIMENSIONAL.get());
        return Map.copyOf(models);
    }

    @Unique
    private static void riftgun$solid(Map<Fluid, FluidModel> models, Fluid source, Fluid flowing) {
        var model = models.get(source);
        var solid = new FluidModel(ChunkSectionLayer.SOLID, model.stillMaterial(), model.flowingMaterial(),
            model.overlayMaterial(), model.fluidTintSource(), model.customRenderer());
        models.put(source, solid);
        models.put(flowing, solid);
    }
}
