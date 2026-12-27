package dev.riftgun.adventure.structure;

import dev.riftgun.scorched.OriginTerrain;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

public final class ScorchedOutpost {
    public static final String NAME="scorched/outpost";
    private ScorchedOutpost() {}

    public static void generate(WorldGenLevel level, ChunkAccess chunk) {
        var cp=chunk.getPos();
        int left=cp.getMinBlockX(), north=cp.getMinBlockZ();
        if (left < -16 || left>0 || north < -16 || north>0) return;
        int y=OriginTerrain.FLOOR;
        var clip=new BoundingBox(left,y,north,left+15,y+7,north+15);
        var origin=new BlockPos(0,y,0);
        var plan=new PlatformPlan(origin,Rotation.NONE,level.getSeed(),false,false);
        for(int x=Math.max(left,-9);x<=Math.min(left+15,9);x++)
            for(int z=Math.max(north,-9);z<=Math.min(north+15,9);z++)
                for(int h=1;h<=7;h++) level.setBlock(origin.offset(x,h,z),Blocks.AIR.defaultBlockState(),PlatformPlan.FLAGS);
        try {
            var t=BuildTemplate.room(level.getLevel().getServer().getResourceManager(),NAME);
            for(var cell:t.cells()) {
                var pos=plan.world(cell.offset());
                if (clip.isInside(pos)) plan.placeCell(level,pos,cell);
            }
        } catch (java.io.IOException | RuntimeException error) {
            com.mojang.logging.LogUtils.getLogger().error("Cannot build outpost, placing fallback shelter",error);
            for(var pos:BlockPos.betweenClosed(-4,y+5,-4,4,y+5,4))
                if (clip.isInside(pos)) level.setBlock(pos,Blocks.SANDSTONE.defaultBlockState(),PlatformPlan.FLAGS);
        }
    }
}
