package dev.riftgun.mixin;

import dev.riftgun.scorched.ScorchedWorld;
import dev.riftgun.scorched.relic.NightSky;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.riftgun.client.render.SecondSunRenderer;
import org.spongepowered.asm.mixin.injection.At;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(LevelRenderer.class)
abstract class ScorchedSunMixin {
    @ModifyExpressionValue(method="renderSky",at=@At(value="INVOKE",target="Lnet/minecraft/client/multiplayer/ClientLevel;getTimeOfDay(F)F"))
    private float riftgun$angle(float original) {
        return NightSky.skyAngle(Minecraft.getInstance().level,original);
    }

    @WrapOperation(method="renderSky",
        slice=@Slice(from=@At(value="FIELD",target="Lnet/minecraft/client/renderer/LevelRenderer;MOON_LOCATION:Lnet/minecraft/resources/ResourceLocation;")),
        at=@At(value="INVOKE",target="Lcom/mojang/blaze3d/vertex/BufferUploader;drawWithShader(Lcom/mojang/blaze3d/vertex/MeshData;)V",ordinal=0))
    private void riftgun$secondSun(MeshData moon,Operation<Void> original,@Local PoseStack poses) {
        var level=Minecraft.getInstance().level;
        if (level==null || level.dimension()!=ScorchedWorld.KEY) {
            original.call(moon);
            return;
        }
        moon.close();
        SecondSunRenderer.render(poses.last().pose(),NightSky.covered(level)?4:level.getMoonPhase());
    }

    @ModifyConstant(method = "renderSky", constant = @Constant(floatValue = 30.0F), require = 1, allow = 1)
    private float riftgun$sunRadius(float radius) {
        var level = Minecraft.getInstance().level;
        if (level == null || level.dimension() != ScorchedWorld.KEY) return radius;
        // The oversized primary would otherwise remain visible below the horizon through the first minutes.
        float visibility = NightSky.covered(level) ? 1 - NightSky.transition(level) : 1;
        return radius * ScorchedWorld.SUN_SCALE * visibility;
    }
}
