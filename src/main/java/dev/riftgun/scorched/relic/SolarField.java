package dev.riftgun.scorched.relic;

import dev.riftgun.scorched.Sunlight;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Server thread only. Index light sources by the chunks they can reach. */
public final class SolarField {
    private static final Map<ServerLevel,Map<Long,Set<BlockPos>>> SOURCES=new WeakHashMap<>();
    private static final Map<ServerLevel,Set<BlockPos>> DIRTY=new WeakHashMap<>();

    public static void changed(ServerLevel level,BlockPos pos,BlockState old,BlockState next) {
        var map=SOURCES.get(level);
        if (map==null || map.isEmpty()) return;
        //? if <1.21.11 {
        var nearby=map.get(ChunkPos.asLong(pos));
        //?} else {
        /*var nearby=map.get(ChunkPos.pack(pos));
        *///?}
        if (nearby==null || old.getBlock()==next.getBlock() || next.is(Relics.LIGHT.get())) return;
        for (var at:nearby) {
            if (at.getY()==pos.getY() && at.distManhattan(pos)<=12 && !pos.equals(at))
                DIRTY.computeIfAbsent(level,k->new HashSet<>()).add(at);
        }
    }
    static boolean dirty(ServerLevel world,BlockPos at) {
        var positions=DIRTY.get(world);
        return positions!=null && positions.remove(at);
    }
    static void index(ServerLevel level,BlockPos at,boolean on) {
        dirty(level,at);
        var map=SOURCES.computeIfAbsent(level,k->new HashMap<>());
        for (int x=(at.getX()>>4)-1;x<=(at.getX()>>4)+1;x++)
            for (int z=(at.getZ()>>4)-1;z<=(at.getZ()>>4)+1;z++) {
                //? if <1.21.11 {
                long k=ChunkPos.asLong(x,z);
                //?} else {
                /*long k=ChunkPos.pack(x,z);
                *///?}
                if (on) map.computeIfAbsent(k,n->new HashSet<>()).add(at);
                else {
                    var set=map.get(k);
                    if (set!=null && set.remove(at) && set.isEmpty()) map.remove(k);
                }
            }
    }
    public static boolean lit(ServerLevel level,Vec3 point) {
        var map=SOURCES.get(level);
        if (map==null) return false;
        //? if <1.21.11 {
        var positions=map.get(ChunkPos.asLong(BlockPos.containing(point)));
        //?} else {
        /*var positions=map.get(ChunkPos.pack(BlockPos.containing(point)));
        *///?}
        if (positions!=null) for (var at:positions) {
            var source=Vec3.atCenterOf(at);
            if (source.distanceToSqr(point)<=256 && level.hasChunkAt(at) && clear(level,source,point)) return true;
        }
        return false;
    }
    static boolean blocks(BlockState s) {
        return !s.isAir() && (Sunlight.shades(s) || s.is(Blocks.TINTED_GLASS));
    }
    static boolean clear(Level level,Vec3 a,Vec3 b) {
        var from=BlockPos.containing(a);
        var to=BlockPos.containing(b);
        return BlockGetter.traverseBlocks(a,b,level,(world,p)-> {
            if (from.equals(p)||to.equals(p)) return null;
            return !world.hasChunkAt(p)||blocks(world.getBlockState(p)) ? Boolean.FALSE:null;
        },world->Boolean.TRUE);
    }
    public static boolean crop(BlockState s) {
        Block b=s.getBlock();
        return s.is(BlockTags.CROPS) || s.is(BlockTags.SAPLINGS) || b instanceof CropBlock || b instanceof StemBlock
            || b instanceof SugarCaneBlock || b instanceof CactusBlock || b instanceof BambooStalkBlock
            || b instanceof BambooSaplingBlock || b instanceof SweetBerryBushBlock || b instanceof CocoaBlock
            || b instanceof NetherWartBlock || b instanceof KelpBlock;
    }
}
