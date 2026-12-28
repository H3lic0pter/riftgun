package dev.riftgun.scorched;

import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluids;

public final class Sunlight {
    // Column jobs use a Y outside the build range. Roof jobs retain the exact changed position.
    private static final int EVAPORATE = -2048;
    private static final Map<ServerLevel, LongLinkedOpenHashSet> PENDING = new WeakHashMap<>();

    public interface ShadeCache {
        int riftgun$roof(int x, int z);
    }

    public static boolean exposed(ServerLevel level, double x, double eyeY, double z) {
        int bx = Mth.floor(x), bz = Mth.floor(z);
        var chunk = level.getChunkSource().getChunkNow(bx >> 4, bz >> 4);
        return chunk != null && ((ShadeCache) chunk).riftgun$roof(bx, bz) < Mth.floor(eyeY);
    }

    public static boolean shades(BlockState state) {
        return state.canOcclude() || state.is(Blocks.TINTED_GLASS) || state.is(BlockTags.LEAVES)
            || state.is(BlockTags.SLABS) || state.is(BlockTags.STAIRS);
    }

    public static boolean water(BlockState state) {
        return state.getFluidState().getType().isSame(Fluids.WATER);
    }

    public static int findRoof(LevelChunk chunk, int x, int z) {
        int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        var cursor = new BlockPos.MutableBlockPos();
        //? if >=1.21.11 {
        /*int bottom = chunk.getMinY();
        *///?} else {
        int bottom = chunk.getMinBuildHeight();
        //?}
        while (y >= bottom && !shades(chunk.getBlockState(cursor.set(x, y, z)))) y--;
        return y;
    }

    public static void changed(ServerLevel level, BlockPos pos, BlockState old, BlockState state) {
        boolean covered = shades(state), wasCovered = shades(old);
        if (covered && !wasCovered) queue(level).add(pos.asLong());
        if (water(state) || (wasCovered && !covered))
            queue(level).add(BlockPos.asLong(pos.getX(), EVAPORATE, pos.getZ()));
    }

    private static LongLinkedOpenHashSet queue(ServerLevel level) {
        return PENDING.computeIfAbsent(level, ignored -> new LongLinkedOpenHashSet());
    }

    // Saving or unloading may interrupt evaporation. Only recheck existing wet chunks,
    // never acquire chunk tickets or scan blocks inside the chunk-load callback.
    public static void loaded(ServerLevel level, net.minecraft.world.level.chunk.ChunkAccess chunk) {
        for (var section : chunk.getSections()) {
            if (section.hasOnlyAir() || !section.maybeHas(Sunlight::water)) continue;
            var columns = queue(level);
            int x = chunk.getPos().getMinBlockX(), z = chunk.getPos().getMinBlockZ();
            for (int dx = 0; dx < 16; dx++) for (int dz = 0; dz < 16; dz++)
                columns.add(BlockPos.asLong(x + dx, EVAPORATE, z + dz));
            return;
        }
    }

    public static void flush(ServerLevel level) {
        flush(level,System.nanoTime()+1_000_000);
    }

    public static void flush(ServerLevel level,long deadline) {
        var columns=PENDING.get(level);
        if (columns==null) return;
        int effects=8;
        var regions=new it.unimi.dsi.fastutil.longs.LongOpenHashSet();
        // Remove before editing. Neighbour notifications can safely append new work.
        int left=columns.size();
        do {
            var pos=BlockPos.of(columns.removeFirstLong());
            int x=pos.getX()>>4,z=pos.getZ()>>4;
            var chunk=level.getChunkSource().getChunkNow(x,z);
            if (chunk == null) continue;
            if (pos.getY() != EVAPORATE) {
                WaterBoundary.roofAdded(level, chunk, pos);
                continue;
            }
            long region=BlockPos.asLong(x,0,z);
            if (evaporate(level,chunk,pos.getX(),pos.getZ(),effects>0 && !regions.contains(region))) {
                effects--;
                regions.add(region);
            }
        } while (--left>0 && System.nanoTime()<deadline);
        if (columns.isEmpty()) PENDING.remove(level);
    }

    private static boolean evaporate(ServerLevel level,LevelChunk chunk,int x,int z,boolean show) {
        var cursor = new BlockPos.MutableBlockPos();
        int roof = ((ShadeCache) chunk).riftgun$roof(x, z);
        boolean steam = false;
        // Include the roof itself: an exposed waterlogged slab shades the block below it.
        for (int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z); y >= roof; y--) {
            var state = chunk.getBlockState(cursor.set(x, y, z));
            if (!water(state)) continue;
            var dry = state.hasProperty(BlockStateProperties.WATERLOGGED)
                ? state.setValue(BlockStateProperties.WATERLOGGED, false) : Blocks.AIR.defaultBlockState();
            if (level.setBlock(cursor.immutable(), dry, Block.UPDATE_ALL) && show && !steam) {
                steam = true;
                level.playSound(null, cursor, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F,
                    2.6F + (level.getRandom().nextFloat() - level.getRandom().nextFloat()) * 0.8F);
                level.sendParticles(ParticleTypes.LARGE_SMOKE, x + 0.5, y + 0.5, z + 0.5, 8, 0.25, 0.25, 0.25, 0);
            }
        }
        return steam;
    }

    private Sunlight() {}
}
