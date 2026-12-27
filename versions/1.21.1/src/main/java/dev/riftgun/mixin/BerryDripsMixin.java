package dev.riftgun.mixin;

import dev.riftgun.scorched.ScorchedWorld;
import dev.riftgun.scorched.ecology.BerryDrips;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
abstract class BerryDripsMixin {
    // Reuse the client's local random animation sample. Never poll unloaded columns.
    @Inject(method = "doAnimateTick", at = @At("TAIL"))
    private void riftgun$drip(int x, int y, int z, int radius, RandomSource random, Block marker,
                              BlockPos.MutableBlockPos pos, CallbackInfo ci) {
        ClientLevel level = (ClientLevel) (Object) this;
        if (level.dimension().equals(ScorchedWorld.KEY) && random.nextInt(3) == 0 && BerryDrips.aboveJuice(level, pos)) {
            level.addParticle(ParticleTypes.FALLING_HONEY, pos.getX() + 0.5, pos.getY() + 0.08,
                pos.getZ() + 0.5, 0, -0.02, 0);
        }
    }
}
