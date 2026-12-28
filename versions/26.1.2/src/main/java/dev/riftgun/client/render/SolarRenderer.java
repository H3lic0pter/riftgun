package dev.riftgun.client.render;

import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import dev.riftgun.scorched.relic.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.rendertype.*;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.*;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.joml.Quaternionf;

@EventBusSubscriber(modid="riftgun",value=Dist.CLIENT)
public final class SolarRenderer implements BlockEntityRenderer<SolarDevice,SolarRenderer.State> {
    private static final int FULL_BRIGHT=0xf000f0;
    private static Identifier texture(String name) { return Identifier.parse("riftgun:textures/block/"+name+".png"); }
    private static final Identifier SUN=texture("artificial_sun"), COLD=texture("cold_sun"),
        CORONA=texture("corona"), BEAM=texture("solar_beam"), STARS=texture("reflection"),
        PROJECTION=texture("star_projection");

    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers e) {
        e.registerBlockEntityRenderer(Relics.DEVICE.get(),ctx->new SolarRenderer(false));
    }
    // Both variants share render state. Only a locked tower can project across sections.
    public static final SolarRenderer BEAMS = new SolarRenderer(true);
    private final boolean beams;

    private SolarRenderer(boolean beams) { this.beams = beams; }

    public static boolean projectsBeam(net.minecraft.world.level.block.state.BlockState state) {
        return state.getBlock() instanceof SolarBlock && state.getValue(SolarBlock.LOCK) != 0;
    }

    @Override public boolean shouldRenderOffScreen() { return beams; }
    @Override public AABB getRenderBoundingBox(SolarDevice be) {
        var bounds = new AABB(be.getBlockPos());
        var state = be.getBlockState();
        if (state.is(Relics.SUN.get())) {
            // Include the rotating corona, but only extend to the bottom lens for a beam.
            return (beams ? bounds.expandTowards(0,-be.depth(0),0) : bounds).inflate(.45);
        }
        if (state.is(Relics.LENS.get())) return beams ? bounds.inflate(7,1,7) : bounds;
        return bounds.expandTowards(0,1,0).inflate(.12,0,.12);
    }
    @Override public int getViewDistance() { return 160; }

    public static final class State extends BlockEntityRenderState {
        net.minecraft.world.level.block.state.BlockState block;
        float time, water;
        final int[] depth=new int[4];
        final Vec3[] rays=new Vec3[3];
    }
    @Override public State createRenderState() { return new State(); }
    @Override public void extractRenderState(SolarDevice be,State out,float partial,Vec3 camera,
            ModelFeatureRenderer.CrumblingOverlay damage) {
        BlockEntityRenderer.super.extractRenderState(be,out,partial,camera,damage);
        var level=be.getLevel();
        var s=out.block=be.getBlockState();
        out.time=level.getGameTime()%24000+partial;
        out.water=0;
        if (s.is(Relics.MIRROR.get()) || s.is(Relics.RESTORED.get())) {
            var above=be.getBlockPos().above();
            boolean separate=level.getFluidState(above).is(net.minecraft.tags.FluidTags.WATER);
            var water=separate ? above : be.getBlockPos();
            if (separate || !s.getFluidState().isEmpty())
                out.water=(separate?1:0)+level.getFluidState(water).getHeight(level,water);
        } else if (s.is(Relics.SUN.get())) {
            for(int i=0;i<4;i++) out.depth[i]=be.depth(i);
        } else if (s.is(Relics.LENS.get()) && s.getValue(SolarBlock.LIT) && s.getValue(SolarBlock.LOCK)!=0) {
            int n=SolarDevice.count(s);
            for(int i=0;i<n;i++) out.rays[i]=SolarDevice.ray(level,be.getBlockPos(),n,i,partial);
        }
    }
    @Override public void submit(State state,PoseStack pose,SubmitNodeCollector buffers,CameraRenderState camera) {
        var s=state.block;
        float t=state.time;
        int light=state.lightCoords;
        pose.pushPose();
        pose.translate(.5,.5,.5);
        if (s.is(Relics.MIRROR.get()) || s.is(Relics.RESTORED.get())) {
            if (state.water>0) {
                pose.pushPose();
                pose.translate(0,state.water-.5+.026,0);
                pose.mulPose(Axis.YP.rotationDegrees(t*.3f));
                pose.mulPose(Axis.XP.rotationDegrees(-90));
                face(pose,buffers,RenderTypes.eyes(PROJECTION),.61f,0,-1,FULL_BRIGHT);
                pose.popPose();
            }
            // Register the specular highlights to the inlay, even when viewed obliquely through water.
            pose.translate(0,-.373,0);
            pose.mulPose(Axis.XP.rotationDegrees(-90));
            int glow=190+(int)(35*Math.sin(t*.055));
            face(pose,buffers,RenderTypes.eyes(STARS),.5f,0,0xff000000|glow*0x10101,FULL_BRIGHT);
        } else if (s.is(Relics.LENS.get())) {
            if (s.getValue(SolarBlock.LIT) && s.getValue(SolarBlock.LOCK)!=0) {
                int count=SolarDevice.count(s);
                for(int i=0;i<count;i++) beam(pose,buffers,state.rays[i],t,.085f);
            }
        } else if (s.is(Relics.SUN.get())) {
            boolean on=s.getValue(SolarBlock.LIT);
            if (on) {
                int locks=s.getValue(SolarBlock.LOCK);
                for (int i=0;i<3 && locks!=0;i++) {
                    float radius=SolarDevice.radius(locks,i);
                    if (radius==0) continue;
                    pose.pushPose();
                    pose.translate(0,-state.depth[i],0);
                    beam(pose,buffers,new Vec3(0,state.depth[i]-state.depth[i+1],0),t,radius);
                    pose.popPose();
                }
                pose.translate(0,.075*Math.sin(t*Math.PI/40),0);
            }
            pose.pushPose();
            if (on) pose.mulPose(Axis.YP.rotationDegrees(t*.75f));
            cube(pose,buffers,RenderTypes.entitySolid(on?SUN:COLD),.375f,-1,on?FULL_BRIGHT:light);
            // The solid pass writes depth. EYES now uses alpha blending, so preserve the full texture color.
            if (on) cube(pose,buffers,RenderTypes.eyes(SUN),.375f,-1,FULL_BRIGHT);
            pose.popPose();
            if (on) {
                pose.mulPose(camera.orientation);
                var flare=RenderTypes.entityTranslucentEmissive(CORONA);
                for (int i=0;i<8;i++) {
                    pose.pushPose();
                    pose.mulPose(Axis.ZP.rotationDegrees(i*45));
                    pose.translate(-.405,.385+.025*Math.sin(t*.09+i*Math.PI/4),.18);
                    face(pose,buffers,flare,.215f,0,-1,FULL_BRIGHT);
                    pose.popPose();
                }
            }
        }
        pose.popPose();
    }

    private static void beam(PoseStack pose,SubmitNodeCollector buffers,Vec3 delta,float t,float width) {
        pose.pushPose();
        pose.mulPose(new Quaternionf().rotationTo(0,1,0,(float)delta.x,(float)delta.y,(float)delta.z));
        // Vanilla beacon tubes have open ends. Close the core in the same rotating frame.
        pose.pushPose();
        pose.translate(0,delta.length(),0);
        pose.mulPose(Axis.YP.rotationDegrees((t%40)*2.25f));
        pose.mulPose(Axis.XP.rotationDegrees(-90));
        face(pose,buffers,RenderTypes.eyes(BEAM),width*.707107f,0,0xffffda73,FULL_BRIGHT);
        pose.popPose();
        pose.scale(1,(float)delta.length()/8,1);
        pose.translate(-.5,0,-.5);
        BeaconRenderer.submitBeaconBeam(pose,buffers,BEAM,1,t,0,8,0xffffda73,width,width*2.3f);
        pose.popPose();
    }
    private static void cube(PoseStack p,SubmitNodeCollector buffers,RenderType type,float r,int color,int light) {
        p.pushPose();
        for(int i=0;i<4;i++) {
            face(p,buffers,type,r,r,color,light);
            p.mulPose(Axis.YP.rotationDegrees(90));
        }
        p.mulPose(Axis.XP.rotationDegrees(90));
        face(p,buffers,type,r,r,color,light);
        p.mulPose(Axis.XP.rotationDegrees(180));
        face(p,buffers,type,r,r,color,light);
        p.popPose();
    }
    private static void face(PoseStack pose,SubmitNodeCollector buffers,RenderType type,float r,float z,int color,int light) {
        buffers.submitCustomGeometry(pose,type,(transform,v)-> {
            for (int i=0;i<4;i++) {
                int u=i==1||i==2?1:0, w=i<2?1:0;
                v.addVertex(transform,(2*u-1)*r,(1-2*w)*r,z).setColor(color).setUv(u,w)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(transform,0,0,1);
            }
        });
    }
}
