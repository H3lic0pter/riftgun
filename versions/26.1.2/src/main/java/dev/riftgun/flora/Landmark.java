package dev.riftgun.flora;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

final class Landmark extends Structure {
    static final MapCodec<Landmark> CODEC = simpleCodec(Landmark::new);
    Landmark(StructureSettings settings) { super(settings); }
    @Override public StructureType<?> type() { return Flora.LANDMARK.get(); }

    private static int ground(GenerationContext c, int x, int z) {
        var column = c.chunkGenerator().getBaseColumn(x, z, c.heightAccessor(), c.randomState());
        for (int y = 104; y >= 64; y--) if (column.getBlock(y).isSolid()) return y;
        return -1;
    }

    @Override protected Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
        int x = c.chunkPos().getMiddleBlockX(), z = c.chunkPos().getMiddleBlockZ();
        int y = ground(c,x,z);
        if (y < 64) return Optional.empty();
        for (int dx : new int[]{-2,2}) for (int dz : new int[]{-2,2})
            if (Math.abs(ground(c,x+dx,z+dz)-y) > 2) return Optional.empty();
        var root = new BlockPos(x,y+1,z);
        long seed = c.random().nextLong();
        return Optional.of(new GenerationStub(root, pieces -> pieces.addPiece(new Piece(root, seed))));
    }

    static final class Piece extends StructurePiece {
        private final long seed;
        Piece(BlockPos p, long seed) {
            super(Flora.PIECE.get(), 0, BoundingBox.fromCorners(p.offset(-16,-2,-16), p.offset(16,49,16)));
            this.seed = seed;
        }
        Piece(StructurePieceSerializationContext context, CompoundTag tag) {
            super(Flora.PIECE.get(), tag);
            seed = tag.getLongOr("ShapeSeed", 0L);
        }
        @Override protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
            tag.putLong("ShapeSeed", seed);
        }
        @Override public void postProcess(WorldGenLevel world, StructureManager manager, ChunkGenerator generator,
                                          RandomSource r, BoundingBox clip, ChunkPos chunk, BlockPos pivot) {
            var root = new BlockPos(boundingBox.minX()+16, boundingBox.minY()+2, boundingBox.minZ()+16);
            new MushroomPlan(root, RandomSource.create(seed), 3).place(world, clip);
            // The root is at (8,8) and the companion footprint extends at most seven blocks.
            if (clip.isInside(root)) GroveFeature.companions(world, root, RandomSource.create(~seed), 3);
        }
    }
}
