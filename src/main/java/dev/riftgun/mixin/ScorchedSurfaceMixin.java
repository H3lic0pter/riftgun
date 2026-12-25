package dev.riftgun.mixin;

import dev.riftgun.scorched.ScorchedWorld;
import dev.riftgun.scorched.Sunlight;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChunkGenerator.class)
abstract class ScorchedSurfaceMixin {
    // Carvers run after surface rules. Dry the rare open aquifer and cap exposed
    // stone at the bottom of ravines, never modifying already inhabited chunks.
    @Inject(method = "applyBiomeDecoration", at = @At("TAIL"))
    private void riftgun$finishSurface(WorldGenLevel level, ChunkAccess chunk, StructureManager structures, CallbackInfo ci) {
        if (!ScorchedWorld.KEY.equals(level.getLevel().dimension())) return;
        var pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 256; i++) {
            int x = chunk.getPos().getMinBlockX() + (i & 15);
            int z = chunk.getPos().getMinBlockZ() + (i >> 4);
            int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
            while (y >= level.dimensionType().minY()) {
                var state = chunk.getBlockState(pos.set(x, y--, z));
                if (state.isAir() || state.is(Blocks.DEAD_BUSH)) continue;
                boolean wet = Sunlight.water(state);
                if (!wet && !state.is(BlockTags.BASE_STONE_OVERWORLD)) break;
                var replacement = wet ? Blocks.AIR : Blocks.SANDSTONE;
                //? if >=1.21.11 {
                /*chunk.setBlockState(pos, replacement.defaultBlockState());
                *///?} else {
                chunk.setBlockState(pos, replacement.defaultBlockState(), false);
                //?}
                if (!wet) break;
            }
        }
    }
}
