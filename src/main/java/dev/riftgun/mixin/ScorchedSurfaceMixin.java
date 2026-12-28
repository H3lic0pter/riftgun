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
    @Inject(method = "applyBiomeDecoration", at = @At("HEAD"))
    private void riftgun$origin(WorldGenLevel level, ChunkAccess chunk, StructureManager structures, CallbackInfo ci) {
        if (ScorchedWorld.KEY.equals(level.getLevel().dimension()))
            dev.riftgun.scorched.OriginTerrain.shape(chunk);
    }

    // Finish exposed columns after decoration, without touching existing builds.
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
                if (state.isAir()) continue;
                if (state.is(Blocks.DEAD_BUSH)) {
                    if (!state.canSurvive(level, pos)) {
                        //? if >=1.21.11 {
                        /*chunk.setBlockState(pos, Blocks.AIR.defaultBlockState());
                        *///?} else {
                        chunk.setBlockState(pos, Blocks.AIR.defaultBlockState(), false);
                        //?}
                    }
                    continue;
                }
                boolean wet = Sunlight.water(state);
                if (!wet && !state.is(BlockTags.BASE_STONE_OVERWORLD)
                        && !state.is(Blocks.GRAVEL) && !state.is(Blocks.CLAY)) break;
                var replacement = wet ? Blocks.AIR : Blocks.SANDSTONE;
                //? if >=1.21.11 {
                /*chunk.setBlockState(pos, replacement.defaultBlockState());
                *///?} else {
                chunk.setBlockState(pos, replacement.defaultBlockState(), false);
                //?}
                if (!wet) break;
            }
        }
        dev.riftgun.adventure.structure.ScorchedOutpost.generate(level,chunk);
    }
}
