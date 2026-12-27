package dev.riftgun.mixin;

import dev.riftgun.client.render.IrisSeaLighting;
import java.util.Properties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.shaderpack.ShaderPack", remap = false)
abstract class IrisDimensionMixin {
    // Only intercept the known Iris parser signature. Other versions keep their own routing.
    @ModifyVariable(method = "parseDimensionMap(Ljava/util/Properties;Ljava/lang/String;Ljava/lang/String;)Ljava/util/Map;",
        at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private static Properties riftgun$seaLighting(Properties properties) {
        return IrisSeaLighting.withNetherLighting(properties);
    }
}
