package dev.riftgun.mixin;

import dev.riftgun.client.render.TintableSplashParticle;
import dev.riftgun.core.registry.RiftContent;
import dev.riftgun.scorched.fluid.GlowJuice;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
abstract class JuiceSplashMixin {
    @Unique private boolean riftgun$inJuice;

    // 26 also generates blue splashes for water-like fluids. Replace only the client visual.
    //? if >=1.21.11 {
    /*@Inject(method = "doWaterSplashEffect", at = @At("HEAD"), cancellable = true)
    private void riftgun$waterSplash(CallbackInfo ci) {
        var e = (Entity) (Object) this;
        if (e.level().isClientSide() && e.getFluidHeight(GlowJuice.TYPE.get()) > 0) ci.cancel();
    }
    *///?}

    @Inject(method = "baseTick", at = @At("TAIL"))
    private void riftgun$splash(CallbackInfo ci) {
        var e = (Entity) (Object) this;
        if (!e.level().isClientSide()) return;
        //? if >=1.21.11 {
        /*double depth = e.getFluidHeight(GlowJuice.TYPE.get());
        *///?} else {
        double depth = e.getFluidTypeHeight(GlowJuice.TYPE.get());
        //?}
        boolean entered = !riftgun$inJuice && depth > 0;
        riftgun$inJuice = depth > 0;
        if (!entered || e.tickCount < 2) return;
        var rng = e.getRandom();
        for (int i = 0; i < Math.min(32, 4 + e.getBbWidth() * 15); i++) {
            double x = (rng.nextDouble() - 0.5) * e.getBbWidth();
            double z = (rng.nextDouble() - 0.5) * e.getBbWidth();
            var particle = Minecraft.getInstance().particleEngine.createParticle(RiftContent.PORTAL_SPLASH.get(),
                e.getX() + x, e.getY() + depth, e.getZ() + z, x * 0.3, rng.nextDouble() * 0.25, z * 0.3);
            if (particle instanceof TintableSplashParticle splash) splash.setColor(1f, 0.74f, 0.18f);
        }
    }
}
