package dev.riftgun.adventure.structure;

import dev.riftgun.core.nbt.Nbt;

import static dev.riftgun.adventure.structure.LabyrinthPlan.*;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
//? if <1.21.11 {
import net.minecraft.resources.ResourceLocation;
//?} else {
/*import net.minecraft.resources.Identifier;
*///?}
import net.minecraft.util.Mth;
import java.io.IOException;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

final class AcidLabyrinth extends Structure {
    static final MapCodec<AcidLabyrinth> CODEC=simpleCodec(AcidLabyrinth::new);

    AcidLabyrinth(StructureSettings settings) { super(settings); }
    @Override public StructureType<?> type() { return Industry.RUIN.get(); }

    private static final ResourceKey<NormalNoise.NoiseParameters> FLOOR=ResourceKey.create(
        //? if <1.21.11 {
        Registries.NOISE,ResourceLocation.parse("riftgun:corrosive_sea/floor"));
        //?} else {
        /*Registries.NOISE,Identifier.parse("riftgun:corrosive_sea/floor"));
        *///?}

    // The sea's y=8..24 linear gradient crosses zero at 16+8*floorNoise. Use its
    // four-block lattice, exactly as terrain.json does. No 256-high noise columns on loot rolls.
    private static int bed(GenerationContext c,int x,int z) {
        var noise=c.randomState().getOrCreateNoise(FLOOR);
        int u=x&~3,v=z&~3;
        double sample=Mth.lerp2((x-u)/4.0,(z-v)/4.0,
            floor(noise,u,v),floor(noise,u+4,v),floor(noise,u,v+4),floor(noise,u+4,v+4));
        return Mth.ceil(16+8*sample)-1;
    }

    private static double floor(NormalNoise noise,int x,int z) {
        return Mth.clamp(noise.getValue(x,0,z),-0.95,0.95);
    }

    @Override protected Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
        int x=c.chunkPos().getMiddleBlockX(), z=c.chunkPos().getMiddleBlockZ();
        if (dev.riftgun.adventure.OriginIsland.excludesStructure(x, z, RADIUS)) return Optional.empty();
        int[] heights=new int[9];
        int i=0;
        // Evaluate the same sea-level density for generation and maps, unaffected by high islands.
        var density=c.randomState().router().finalDensity();
        for (int dx=-20;dx<=20;dx+=10) for (int dz=-20;dz<=20;dz+=10) {
            if (density.compute(new DensityFunction.SinglePointContext(x+dx,64,z+dz))>0) return Optional.empty();
        }
        for (int dx=-20;dx<=20;dx+=20) for (int dz=-20;dz<=20;dz+=20) {
            int y=bed(c,x+dx,z+dz);
            if (y>25 || y<6) return Optional.empty();
            heights[i++]=y;
        }
        Arrays.sort(heights);
        int base=heights[4]-2;
        BlockPos center=new BlockPos(x,base,z);
        long seed=c.random().nextLong();
        for (int attempt=0;attempt<4;attempt++) {
            Rotation rotation=Rotation.values()[((int)seed+attempt)&3];
            boolean clear=true;
            approach: for (int side=-2;side<=2;side++) for (int depth=RADIUS+1;depth<=RADIUS+3;depth++) {
                var p=center.offset(new BlockPos(side,0,-depth).rotate(rotation));
                if (bed(c,p.getX(),p.getZ())>=base+2) { clear=false; break approach; }
            }
            if (clear) return Optional.of(new GenerationStub(center,pieces->pieces.addPiece(new Piece(center,seed,rotation))));
        }
        return Optional.empty();
    }

    static final class Piece extends StructurePiece {
        private final long seed;
        private final Rotation turn;
        private volatile LabyrinthPlan layout;

        Piece(BlockPos center,long seed,Rotation turn) {
            super(Industry.RUIN_PIECE.get(),0,new BoundingBox(center.getX()-RADIUS,1,center.getZ()-RADIUS,
                center.getX()+RADIUS,center.getY()+H-1,center.getZ()+RADIUS));
            this.seed=seed;
            this.turn=turn;
        }

        Piece(StructurePieceSerializationContext context,CompoundTag tag) {
            super(Industry.RUIN_PIECE.get(),tag);
            seed=Nbt.getLong(tag, "LabyrinthSeed");
            turn=Rotation.values()[Nbt.getInt(tag, "LabyrinthTurn")&3];
        }

        @Override protected void addAdditionalSaveData(StructurePieceSerializationContext context,CompoundTag tag) {
            tag.putInt("LabyrinthVersion",2);
            tag.putLong("LabyrinthSeed",seed);
            tag.putInt("LabyrinthTurn",turn.ordinal());
        }

        private BlockPos origin() {
            int height=boundingBox.getXSpan()==59?23:H;
            return boundingBox.getCenter().atY(boundingBox.maxY()-height+1);
        }

        boolean inside(BlockPos pos) {
            // Ignore the foundations, roof ornaments and swimmers passing over the spire.
            int y=pos.getY()-origin().getY();
            return y>=2 && y<=BODY-3 && pos.getX()>=boundingBox.minX()+2 && pos.getX()<=boundingBox.maxX()-2
                && pos.getZ()>=boundingBox.minZ()+2 && pos.getZ()<=boundingBox.maxZ()-2;
        }

        BlockPos spire() {
            return origin().offset(new BlockPos(0,H-1,SPIRE_Z-RADIUS).rotate(turn));
        }

        private synchronized LabyrinthPlan layout(WorldGenLevel level) {
            if (layout==null) try {
                layout=new LabyrinthPlan(level.getLevel().getServer(),seed,false,false);
            } catch (IOException ex) {
                throw new IllegalStateException("Cannot read labyrinth rooms",ex);
            }
            return layout;
        }

        @Override public void postProcess(WorldGenLevel level, StructureManager manager,ChunkGenerator generator,
                RandomSource random,BoundingBox clip,ChunkPos chunk,BlockPos pivot) {
            BlockPos center=origin();
            layout(level).place(level,clip,center,turn);
        }
    }
}
