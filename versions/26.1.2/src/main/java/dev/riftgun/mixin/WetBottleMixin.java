package dev.riftgun.mixin;

import dev.riftgun.scorched.Wetness;
import net.minecraft.world.entity.projectile.throwableitemprojectile.AbstractThrownPotion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractThrownPotion.class)
abstract class WetBottleMixin {
    @Inject(method="onHitAsWater",at=@At("TAIL"))
    private void riftgun$wet(CallbackInfo ci) {
        Wetness.splash((AbstractThrownPotion)(Object)this);
    }
}
