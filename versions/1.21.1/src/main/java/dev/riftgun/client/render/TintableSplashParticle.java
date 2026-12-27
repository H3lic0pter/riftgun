package dev.riftgun.client.render;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SplashParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;

/** Vanilla splash behavior with a tint-neutral sprite set. Do not override physics or rendering. */
public final class TintableSplashParticle extends SplashParticle {
    private TintableSplashParticle(ClientLevel level, double x, double y, double z,
                                   double xSpeed, double ySpeed, double zSpeed) {
        super(level, x, y, z, xSpeed, ySpeed, zSpeed);
    }

    public static void pressSplash(net.minecraft.core.BlockPos pos,net.minecraft.util.RandomSource rng) {
        var particles=net.minecraft.client.Minecraft.getInstance().particleEngine;
        for(int i=0;i<10;i++) {
            double x=(rng.nextDouble()-.5)*.6,z=(rng.nextDouble()-.5)*.6;
            var drop=particles.createParticle(dev.riftgun.core.registry.RiftContent.PORTAL_SPLASH.get(),
                pos.getX()+.5+x,pos.getY()+1,pos.getZ()+.5+z,x*.3,rng.nextDouble()*.25,z*.3);
            if (drop!=null) drop.setColor(1f,.74f,.18f);
        }
    }

    public static final class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level,
                                       double x, double y, double z,
                                       double xSpeed, double ySpeed, double zSpeed) {
            TintableSplashParticle particle = new TintableSplashParticle(
                level, x, y, z, xSpeed, ySpeed, zSpeed);
            particle.pickSprite(sprites);
            return particle;
        }
    }
}
