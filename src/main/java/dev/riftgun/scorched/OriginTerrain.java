package dev.riftgun.scorched;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

public final class OriginTerrain {
    public static final int FLOOR=80;
    private OriginTerrain() {}

    public static int surface(int x,int z,int natural) {
        if (Math.abs(x)>=256 || Math.abs(z)>=256) return natural;
        double distance=Math.hypot(x,z);
        if (distance>=256) return natural;
        if (distance<=32) return FLOOR;
        double dunes=4*Math.sin(x*.086+z*.032)+2*Math.cos(z*.125-x*.024);
        double target=FLOOR+dunes*Math.min(1,(distance-32)/40);
        double t=Math.max(0,(distance-104)/152);
        return (int)Math.round(target+(natural-target)*t*t*(3-2*t));
    }

    // Before decoration: leave plants, stairways and the outpost to their own passes.
    public static void shape(ChunkAccess chunk) {
        int left=chunk.getPos().getMinBlockX(), north=chunk.getPos().getMinBlockZ();
        if (left>=256 || left< -256 || north>=256 || north< -256) return;
        var pos=new BlockPos.MutableBlockPos();
        for(int x=left;x<left+16;x++) for(int z=north;z<north+16;z++) {
            // Neighbouring patches can already have placed a bush across the chunk edge.
            // Use the live surface for clearing, but never copy a plant into the terrain cap.
            int highest=chunk.getHeight(Heightmap.Types.WORLD_SURFACE,x,z);
            int top=highest;
            while (chunk.getBlockState(pos.set(x,top,z)).is(Blocks.DEAD_BUSH)) top--;
            int y=surface(x,z,top);
            boolean sand=OriginBiomes.desertAt(x,z);
            if (top==y && !sand) continue;
            var cap=chunk.getBlockState(pos.set(x,top,z));
            for(int h=Math.min(y-3,top);h<=Math.max(y,highest);h++) {
                var state=h>y ? Blocks.AIR.defaultBlockState() : h<y-2 ? Blocks.SANDSTONE.defaultBlockState()
                    : sand ? Blocks.SAND.defaultBlockState() : cap;
                //? if >=1.21.11 {
                /*chunk.setBlockState(pos.set(x,h,z),state);
                *///?} else {
                chunk.setBlockState(pos.set(x,h,z),state,false);
                //?}
            }
        }
    }
}
