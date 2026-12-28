package dev.riftgun.client.render;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/** Draw the vanilla sun at the moon's position. Its central 8 of 32 pixels form the disc. */
public final class SecondSunRenderer {
    private static final ResourceLocation SUN=ResourceLocation.withDefaultNamespace("textures/environment/sun.png");
    private static final float RADIUS=30f*4;
    private static final float LEFT=12/32f, RIGHT=20/32f;
    private static final int SUNLIGHT=0xffffce88;
    // Distances in the first sun's 24-pixel disc scale. Interpolate between falloff samples.
    private static final int[] DISTANCES={0,1,2,4,6,9,13,20};
    private static final int[] DAY_GLOW={206,162,125,76,46,22,8,0};
    private static final int[] ECLIPSE_GLOW={209,126,76,28,10,2,0,0};
    private static final int SHADOW=0xa0681916;

    public static void render(Matrix4f sky,int phase) {
        // The lunar plane rotates with the sky. Keep the cut vertical when viewed overhead too.
        float roll=(float)Math.atan2(sky.m01(),sky.m21());
        Matrix4f pose=sky.rotateY(roll,new Matrix4f());
        boolean waning=phase<=4;
        float fraction=Math.min(phase,8-phase)/4f;
        float start=waning?LEFT:RIGHT-fraction*(RIGHT-LEFT);
        float end=waning?LEFT+fraction*(RIGHT-LEFT):RIGHT;
        var tess=Tesselator.getInstance();
        if (phase!=4) {
            // Crop out vanilla's halo. Only the uncovered pixels of the sun use additive blending.
            RenderSystem.setShaderTexture(0,SUN);
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            var sun=tess.begin(VertexFormat.Mode.QUADS,DefaultVertexFormat.POSITION_TEX_COLOR);
            if (start>LEFT) region(sun,pose,LEFT,start);
            if (end<RIGHT) region(sun,pose,end,RIGHT);
            BufferUploader.drawWithShader(sun.buildOrThrow());
        }

        // Keep the halo additive so it remains luminous against the bright daytime sky.
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        var glow=tess.begin(VertexFormat.Mode.QUADS,DefaultVertexFormat.POSITION_COLOR);
        halo(glow,pose,phase,fraction);
        BufferUploader.drawWithShader(glow.buildOrThrow());
        if (phase!=0) {
            RenderSystem.defaultBlendFunc();
            var shade=tess.begin(VertexFormat.Mode.QUADS,DefaultVertexFormat.POSITION_COLOR);
            solid(shade,pose,start,LEFT,end,RIGHT,SHADOW);
            BufferUploader.drawWithShader(shade.buildOrThrow());
            RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA,GlStateManager.DestFactor.ONE,
                GlStateManager.SourceFactor.ONE,GlStateManager.DestFactor.ZERO);
        }
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
    }

    private static void solid(BufferBuilder b,Matrix4f pose,float u,float v,float right,float bottom,int tint) {
        b.addVertex(pose,-axis(right),-100,axis(bottom)).setColor(tint);
        b.addVertex(pose,-axis(u),-100,axis(bottom)).setColor(tint);
        b.addVertex(pose,-axis(u),-100,axis(v)).setColor(tint);
        b.addVertex(pose,-axis(right),-100,axis(v)).setColor(tint);
    }

    private static float axis(float uv) { return (2*uv-1)*RADIUS; }

    private static void halo(BufferBuilder b,Matrix4f pose,int phase,float fraction) {
        float brightness=.46f+.54f*fraction*fraction;
        float dim=brightness*(1-.36f*fraction);
        int[] alpha=phase==4?ECLIPSE_GLOW:DAY_GLOW;
        float left=phase<4?dim:brightness;
        float right=phase>4?dim:brightness;
        // The disc stays square. Only the light outside its four corners fans out radially.
        float r=axis(RIGHT);
        for (int i=1;i<DISTANCES.length && alpha[i-1]>0;i++) {
            float inner=r*DISTANCES[i-1]/12f;
            float outer=r*DISTANCES[i]/12f;
            int inL=glow(alpha[i-1],left), inR=glow(alpha[i-1],right);
            int outL=glow(alpha[i],left), outR=glow(alpha[i],right);
            for (int sign=-1;sign<=1;sign+=2) {
                b.addVertex(pose,-sign*r,-100,sign*(r+outer)).setColor(sign>0?outR:outL);
                b.addVertex(pose,sign*r,-100,sign*(r+outer)).setColor(sign>0?outL:outR);
                b.addVertex(pose,sign*r,-100,sign*(r+inner)).setColor(sign>0?inL:inR);
                b.addVertex(pose,-sign*r,-100,sign*(r+inner)).setColor(sign>0?inR:inL);
                int near=sign>0?inL:inR, far=sign>0?outL:outR;
                b.addVertex(pose,sign*(r+inner),-100,sign*r).setColor(near);
                b.addVertex(pose,sign*(r+outer),-100,sign*r).setColor(far);
                b.addVertex(pose,sign*(r+outer),-100,-sign*r).setColor(far);
                b.addVertex(pose,sign*(r+inner),-100,-sign*r).setColor(near);
                for (int z=-1;z<=1;z+=2) {
                    for (int k=0;k<QUARTER.length-1;k++) {
                        int a=sign==z?k+1:k, c=sign==z?k:k+1;
                        corner(b,pose,sign,z,r,inner,a,near);
                        corner(b,pose,sign,z,r,outer,a,far);
                        corner(b,pose,sign,z,r,outer,c,far);
                        corner(b,pose,sign,z,r,inner,c,near);
                    }
                }
            }
        }
    }

    private static final float[] QUARTER={0,.38268343f,.70710678f,.92387953f,1};
    private static void corner(BufferBuilder b,Matrix4f pose,int x,int z,float r,float d,int k,int color) {
        b.addVertex(pose,x*(r+d*QUARTER[4-k]),-100,z*(r+d*QUARTER[k])).setColor(color);
    }

    private static int glow(int alpha,float strength) {
        return (Math.round(alpha*strength)<<24) | 0xffb469;
    }

    private static void region(BufferBuilder b,Matrix4f pose,float u,float right) {
        b.addVertex(pose,-axis(right),-100,axis(RIGHT)).setUv(right,RIGHT).setColor(SUNLIGHT);
        b.addVertex(pose,-axis(u),-100,axis(RIGHT)).setUv(u,RIGHT).setColor(SUNLIGHT);
        b.addVertex(pose,-axis(u),-100,axis(LEFT)).setUv(u,LEFT).setColor(SUNLIGHT);
        b.addVertex(pose,-axis(right),-100,axis(LEFT)).setUv(right,LEFT).setColor(SUNLIGHT);
    }

    private SecondSunRenderer() {}
}
