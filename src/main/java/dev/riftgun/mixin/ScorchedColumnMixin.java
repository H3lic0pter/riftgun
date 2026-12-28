package dev.riftgun.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.riftgun.scorched.ScorchedWorld;
import dev.riftgun.scorched.Sunlight;
import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LevelChunk.class)
abstract class ScorchedColumnMixin implements Sunlight.ShadeCache {
    @Unique private int[] riftgun$roofs;

    @Unique
    private static int riftgun$column(int x, int z) {
        return (x & 15) | ((z & 15) << 4);
    }

    @Override
    public int riftgun$roof(int x, int z) {
        if (riftgun$roofs == null) {
            riftgun$roofs = new int[256];
            Arrays.fill(riftgun$roofs, Integer.MIN_VALUE);
        }
        int column = riftgun$column(x, z);
        if (riftgun$roofs[column] == Integer.MIN_VALUE) {
            riftgun$roofs[column] = Sunlight.findRoof((LevelChunk) (Object) this, x, z);
        }
        return riftgun$roofs[column];
    }

    @ModifyReturnValue(method = "setBlockState", at = @At("RETURN"))
    private BlockState riftgun$changed(BlockState old, BlockPos pos, BlockState state) {
        if (old != null && ((LevelChunk) (Object) this).getLevel() instanceof ServerLevel level) {
            //? if <1.21.11 {
            dev.riftgun.scorched.relic.SolarField.changed(level,pos,old,state);
            //?}
            if (!ScorchedWorld.KEY.equals(level.dimension())) return old;
            if (riftgun$roofs != null) riftgun$roofs[riftgun$column(pos.getX(), pos.getZ())] = Integer.MIN_VALUE;
            Sunlight.changed(level, pos, old, state);
        }
        return old;
    }
}
