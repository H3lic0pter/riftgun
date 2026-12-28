package dev.riftgun.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.riftgun.scorched.ScorchedWorld;
import dev.riftgun.scorched.relic.NightSky;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.MoonPhase;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyRenderer.class)
abstract class ScorchedSunMixin {
    @Shadow @Final private TextureAtlas celestialsAtlas;
    @Unique private GpuBuffer riftgun$phases;
    @Unique private static final RenderPipeline RIFTGUN_ECLIPSE = RenderPipelines.CELESTIAL.toBuilder()
        .withLocation(Identifier.parse("riftgun:pipeline/eclipse"))
        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT)).build();

    @Unique private static boolean riftgun$active() {
        var level = Minecraft.getInstance().level;
        return level != null && level.dimension().equals(ScorchedWorld.KEY);
    }

    @ModifyConstant(method = "renderSun", constant = @Constant(floatValue = 30.0F), require = 2, allow = 2)
    private float riftgun$sunRadius(float radius) {
        if (!riftgun$active()) return radius;
        var level = Minecraft.getInstance().level;
        // Hide the oversized disc as it crosses the horizon during a forced eclipse.
        float visibility = NightSky.covered(level) ? 1 - NightSky.transition(level) : 1;
        return radius * ScorchedWorld.SUN_SCALE * visibility;
    }

    @ModifyConstant(method = "renderMoon", constant = @Constant(floatValue = 20.0F), require = 2, allow = 2)
    private float riftgun$secondary(float radius) {
        return riftgun$active() ? ScorchedWorld.SECONDARY_RADIUS : radius;
    }

    @ModifyExpressionValue(method = "renderMoon", at = @At(value = "FIELD",
        target = "Lnet/minecraft/client/renderer/RenderPipelines;CELESTIAL:Lcom/mojang/blaze3d/pipeline/RenderPipeline;"))
    private RenderPipeline riftgun$blend(RenderPipeline original) {
        return riftgun$active() ? RIFTGUN_ECLIPSE : original;
    }

    @ModifyExpressionValue(method = "renderMoon", at = @At(value = "FIELD",
        target = "Lnet/minecraft/client/renderer/SkyRenderer;moonBuffer:Lcom/mojang/blaze3d/buffers/GpuBuffer;"))
    private GpuBuffer riftgun$moon(GpuBuffer original) {
        if (!riftgun$active()) return original;
        if (riftgun$phases != null) return riftgun$phases;
        var format = DefaultVertexFormat.POSITION_TEX;
        try (var bytes = ByteBufferBuilder.exactlySized(32 * format.getVertexSize())) {
            var vertices = new BufferBuilder(bytes, VertexFormat.Mode.QUADS, format);
            for (var phase : MoonPhase.values()) {
                var s = celestialsAtlas.getSprite(Identifier.parse("riftgun:second_sun/" + phase.index()));
                vertices.addVertex(-1, 0, -1).setUv(s.getU1(), s.getV1());
                vertices.addVertex(1, 0, -1).setUv(s.getU0(), s.getV1());
                vertices.addVertex(1, 0, 1).setUv(s.getU0(), s.getV0());
                vertices.addVertex(-1, 0, 1).setUv(s.getU1(), s.getV0());
            }
            try (var mesh = vertices.buildOrThrow()) {
                riftgun$phases = RenderSystem.getDevice().createBuffer(() -> "RiftGun second sun",
                    GpuBuffer.USAGE_VERTEX, mesh.vertexBuffer());
            }
        }
        return riftgun$phases;
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void riftgun$night(net.minecraft.client.multiplayer.ClientLevel level, float partial,
            net.minecraft.client.Camera camera, net.minecraft.client.renderer.state.level.SkyRenderState state, CallbackInfo ci) {
        if (level.dimension()!=ScorchedWorld.KEY && level.dimension()!=net.minecraft.world.level.Level.OVERWORLD) return;
        float turn=(float)(2*Math.PI);
        float angle=NightSky.skyAngle(level,state.sunAngle/turn)*turn;
        float delta=angle-state.sunAngle;
        state.sunAngle=angle;
        state.moonAngle+=delta;
        state.starAngle+=delta;
    }

    @Inject(method = "close", at = @At("HEAD"))
    private void riftgun$close(CallbackInfo ci) {
        if (riftgun$phases != null) riftgun$phases.close();
        riftgun$phases = null;
    }
}
