package dev.riftgun.adventure.structure;

import com.mojang.serialization.MapCodec;
import dev.riftgun.scorched.ScorchedWorld;
import dev.riftgun.scorched.worldgen.settlement.SiteSurvey;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.*;

public final class Lighthouse extends Structure {
    private static final MapCodec<Lighthouse> CODEC=simpleCodec(Lighthouse::new);
    public static final StructureType<Lighthouse> TYPE=()->CODEC;
    public static final StructurePieceType PIECE=(ctx,t)->new Tower(t);
    private Lighthouse(StructureSettings settings) { super(settings); }
    @Override public StructureType<?> type() { return TYPE; }

    @Override protected Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
        var survey=SiteSurvey.tower(c);
        if (survey==null) return Optional.empty();
        survey.advance(Long.MAX_VALUE);
        var at=survey.center();
        if (at==null) return Optional.empty();
        return Optional.of(new GenerationStub(at,b->b.addPiece(new Tower(at,c.seed()^at.asLong()))));
    }

    private static final class Tower extends StructurePiece {
        final long seed;
        Tower(BlockPos p,long seed) {
            super(PIECE,0,new BoundingBox(p.getX()-15,p.getY()-32,p.getZ()-14,p.getX()+15,p.getY()+41,p.getZ()+14));
            this.seed=seed;
        }
        //? if <1.21.11 {
        Tower(CompoundTag t) { super(PIECE,t); seed=t.getLong("Seed"); }
        //?} else {
        /*Tower(CompoundTag t) { super(PIECE,t); seed=t.getLongOr("Seed",0); }
        *///?}
        @Override protected void addAdditionalSaveData(StructurePieceSerializationContext c,CompoundTag t) { t.putLong("Seed",seed); }
        @Override public void postProcess(WorldGenLevel level,StructureManager sm,ChunkGenerator cg,RandomSource r,
                                         BoundingBox clip,ChunkPos chunk,BlockPos ref) {
            if (level.getLevel().dimension()!=ScorchedWorld.KEY) return;
            var center=new BlockPos(boundingBox.minX()+15,boundingBox.minY()+32,boundingBox.minZ()+14);
            var rotation=(seed&1)==0?Rotation.NONE:Rotation.CLOCKWISE_180;
            var plan=new PlatformPlan(center,rotation,seed,false,false);
            for(int x=-15;x<=15;x++) for(int z=-14;z<=14;z++) {
                var pos=plan.world(new BlockPos(x,0,z));
                if (!clip.isInside(pos)) continue;
                double d=Math.hypot(x*.92,z*1.09)+r.nextFloat()*1.5;
                if (d>15.2) continue;
                int drop=d<13.5 || x<=-4 && Math.abs(z)<=5 ? 1 : 2+r.nextInt(4);
                for(int j=drop;j<=32;j++) {
                    var q=pos.below(j);
                    if (level.getBlockState(q).isSolid()) break;
                    Block rock=(j==drop && d>12 && r.nextBoolean())?Blocks.SANDSTONE:
                            (j==5 && r.nextInt(3)>0?Blocks.RED_SANDSTONE:Blocks.SANDSTONE);
                    level.setBlock(q,rock.defaultBlockState(),PlatformPlan.FLAGS);
                }
            }
            var variant=ScorchedLibrary.pick("lighthouse","default",seed);
            var template=variant==null?LighthousePlan.base():variant.template();
            plan.place(level,clip,LighthousePlan.prepare(template,true).cells());
        }
    }
}
