package dev.riftgun.mixin;

import dev.riftgun.scorched.ScorchedWorld;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(Entity.class)
abstract class SunburnMixin {
    @Unique private int riftgun$exposure;

    // Merge into vanilla's single server-side flag write. Never alter actual fire ticks,
    // fire spread, cooking drops, or burning caused by lava and other sources.
    @ModifyArg(method = "baseTick", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/Entity;setSharedFlagOnFire(Z)V"), index = 0)
    private boolean riftgun$sunburn(boolean burning) {
        if ((Object) this instanceof LivingEntity living && living.level() instanceof ServerLevel level) {
            riftgun$exposure = ScorchedWorld.tick(living, level, riftgun$exposure);
            return burning || riftgun$exposure > 0;
        }
        return burning;
    }
}
