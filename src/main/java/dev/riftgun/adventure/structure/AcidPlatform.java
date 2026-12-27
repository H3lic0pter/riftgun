package dev.riftgun.adventure.structure;

import dev.riftgun.core.nbt.Nbt;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

final class AcidPlatform extends Structure {
    static final MapCodec<AcidPlatform> CODEC = simpleCodec(AcidPlatform::new);
    private static final int EXTENT = 19;

    AcidPlatform(StructureSettings settings) { super(settings); }
    @Override public StructureType<?> type() { return Industry.TYPE.get(); }

    private static boolean openSea(GenerationContext c, int x, int z) {
        // WORLD_SURFACE includes fluid and sky islands. The first air above a clear column is Y=64.
        return c.chunkGenerator().getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG,
            c.heightAccessor(), c.randomState()) == PlatformPlan.SEA_SURFACE + 1;
    }

    @Override protected Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
        int x = c.chunkPos().getMiddleBlockX(), z = c.chunkPos().getMiddleBlockZ();
        if (dev.riftgun.adventure.OriginIsland.excludesStructure(x, z, EXTENT)) return Optional.empty();
        if (!openSea(c,x,z)) return Optional.empty();
        // Only probe the randomly selected candidate chunks. Leave a buffer beyond the landings.
        long seed = c.random().nextLong();
        for (int u=-32; u<=32; u+=8) for (int v=-32; v<=32; v+=8) {
            if ((u!=0 || v!=0) && !openSea(c,x+u,z+v)) return Optional.empty();
        }
        BlockPos center = new BlockPos(x,PlatformPlan.DECK_Y,z);
        return Optional.of(new GenerationStub(center, pieces -> pieces.addPiece(new Piece(center, seed))));
    }

    static final class Piece extends StructurePiece {
        private final long seed;

        Piece(BlockPos c, long seed) {
            super(Industry.PIECE.get(), 0, new BoundingBox(c.getX()-EXTENT, 1, c.getZ()-EXTENT,
                c.getX()+EXTENT, 99, c.getZ()+EXTENT));
            this.seed = seed;
        }
        Piece(StructurePieceSerializationContext context, CompoundTag tag) {
            super(Industry.PIECE.get(), tag);
            seed = Nbt.getLong(tag, "StationSeed");
        }
        @Override protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
            tag.putLong("StationSeed", seed);
        }
        @Override public void postProcess(WorldGenLevel level, StructureManager manager, ChunkGenerator generator,
                RandomSource random, BoundingBox clip, ChunkPos chunk, BlockPos pivot) {
            BlockPos deck = boundingBox.getCenter().atY(PlatformPlan.DECK_Y);
            var template = BuildTemplate.platform(level.getLevel().getServer().getResourceManager());
            var turn = PlatformPlan.rotation(seed);
            new PlatformPlan(deck, turn, seed, false, true).place(level, clip,
                PlatformSlices.cells(template, turn, deck, chunk));
        }
    }
}
