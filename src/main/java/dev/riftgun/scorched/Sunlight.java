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
    // Only changed columns are queued. Never keep a chunk loaded just to evaporate water.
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
        //? if <1.21.11 {
        if (shades(state) && !shades(old)) WaterBoundary.roofAdded(level,pos);
        //?}
        if (water(state) || (shades(old) && !shades(state))) {
            PENDING.computeIfAbsent(level, ignored -> new LongLinkedOpenHashSet())
                .add(BlockPos.asLong(pos.getX(), 0, pos.getZ()));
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
            long region=BlockPos.asLong(x,0,z);
            if (chunk!=null && evaporate(level,chunk,pos.getX(),pos.getZ(),effects>0 && !regions.contains(region))) {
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
