package dev.riftgun.mixin;

import dev.riftgun.scorched.ScorchedWorld;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SkyRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(SkyRenderer.class)
abstract class ScorchedSunMixin {
    @ModifyConstant(method = "renderSun", constant = @Constant(floatValue = 30.0F), require = 2, allow = 2)
    private float riftgun$sunRadius(float radius) {
        var level = Minecraft.getInstance().level;
        return level != null && level.dimension().equals(ScorchedWorld.KEY) ? radius * ScorchedWorld.SUN_SCALE : radius;
    }
}
