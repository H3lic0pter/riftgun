package dev.riftgun.scorched;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.Fluids;

public final class WaterBoundary {
    public static boolean exposed(ServerLevel level, BlockPos pos) {
        var chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        // A waterlogged roof is itself exposed, just as in Sunlight.evaporate.
        return chunk == null || ((Sunlight.ShadeCache) chunk).riftgun$roof(pos.getX(), pos.getZ()) <= pos.getY();
    }

    // Reconstruct possible outlets from the newly shaded span. A stationary source may
    // have no scheduled tick or remembered outlet after its chunk was reloaded.
    static void roofAdded(ServerLevel level, LevelChunk chunk, BlockPos roof) {
        if (!Sunlight.shades(chunk.getBlockState(roof))) return;
        var cursor = roof.mutable();
        //? if >=1.21.11 {
        /*int bottom = chunk.getMinY();
        *///?} else {
        int bottom = chunk.getMinBuildHeight();
        //?}
        int x = roof.getX(), z = roof.getZ();
        // Resolve each neighboring chunk at most once, even for very high roofs.
        int lower = roof.getY();
        while (lower > bottom && !Sunlight.shades(chunk.getBlockState(cursor.set(x, lower - 1, z)))) lower--;
        if (lower >= roof.getY()) return;
        for (var side : Direction.Plane.HORIZONTAL) {
            cursor.set(roof).move(side);
            int sx = cursor.getX(), sz = cursor.getZ();
            var neighbor = (sx >> 4) == (x >> 4) && (sz >> 4) == (z >> 4)
                ? chunk : level.getChunkSource().getChunkNow(sx >> 4, sz >> 4);
            if (neighbor == null) continue;
            for (int y = roof.getY() - 1; y >= lower; y--) {
                var fluid = neighbor.getFluidState(cursor.set(sx, y, sz)).getType();
                if (fluid.isSame(Fluids.WATER) && chunk.getFluidState(cursor.set(x, y, z)).isEmpty())
                    level.scheduleTick(cursor.set(sx, y, sz).immutable(), fluid, fluid.getTickDelay(level));
            }
        }
    }

    private WaterBoundary() {}
}
