package dev.riftgun.scorched;

import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.Fluids;

/** Remember only blocked outlets, without retaining their chunks or polling water every tick. */
public final class WaterBoundary {
    private static final WeakHashMap<LevelChunk,Int2ObjectOpenHashMap<IntOpenHashSet>> OUTLETS=new WeakHashMap<>();

    private static int column(BlockPos pos) {
        return (pos.getX() & 15) | ((pos.getZ() & 15) << 4);
    }

    public static boolean exposed(ServerLevel level,BlockPos pos) {
        var chunk=level.getChunkSource().getChunkNow(pos.getX()>>4,pos.getZ()>>4);
        if (chunk==null) return true;
        // A waterlogged roof is itself exposed, just as it is in Sunlight.evaporate.
        if (((Sunlight.ShadeCache)chunk).riftgun$roof(pos.getX(),pos.getZ())>pos.getY()) return false;
        OUTLETS.computeIfAbsent(chunk,k->new Int2ObjectOpenHashMap<>())
            .computeIfAbsent(column(pos),k->new IntOpenHashSet()).add(pos.getY());
        return true;
    }

    public static void roofAdded(ServerLevel level,BlockPos roof) {
        if (OUTLETS.isEmpty()) return;
        var chunk=level.getChunkSource().getChunkNow(roof.getX()>>4,roof.getZ()>>4);
        var columns=OUTLETS.get(chunk);
        if (columns==null) return;
        int key=column(roof);
        var heights=columns.get(key);
        if (heights==null) return;
        for (var it=heights.iterator();it.hasNext();) {
            int y=it.nextInt();
            if (y>=roof.getY()) continue;
            it.remove();
            var outlet=new BlockPos(roof.getX(),y,roof.getZ());
            for (var side:Direction.Plane.HORIZONTAL) {
                var source=outlet.relative(side);
                var neighbor=level.getChunkSource().getChunkNow(source.getX()>>4,source.getZ()>>4);
                if (neighbor==null) continue;
                var fluid=neighbor.getFluidState(source).getType();
                if (fluid.isSame(Fluids.WATER)) level.scheduleTick(source,fluid,fluid.getTickDelay(level));
            }
        }
        if (heights.isEmpty()) columns.remove(key);
        if (columns.isEmpty()) OUTLETS.remove(chunk);
    }

    private WaterBoundary() {}
}
