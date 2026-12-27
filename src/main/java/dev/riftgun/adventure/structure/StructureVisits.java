package dev.riftgun.adventure.structure;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

/** Discovery is read-only except for the world-wide set used by explorer maps. */
public final class StructureVisits {
    private StructureVisits() {}

    public static @Nullable String discover(ServerLevel world, LevelChunk here, BlockPos pos) {
        // Only inspect loaded references. StructureManager's general queries can request chunks.
        for (var ref:here.getAllReferences().entrySet()) {
            var structure=ref.getKey();
            if (!(structure instanceof AcidPlatform || structure instanceof AcidLabyrinth)) continue;
            for (var it=ref.getValue().iterator();it.hasNext();) {
                long key=it.nextLong();
                var chunk=world.getChunkSource().getChunkNow(ChunkPos.getX(key),ChunkPos.getZ(key));
                if (chunk==null) continue;
                var start=chunk.getStartForStructure(structure);
                if (start==null || !start.isValid() || !start.getBoundingBox().isInside(pos)) continue;
                if (structure instanceof AcidPlatform) {
                    if (pos.getY()>=PlatformPlan.SEA_SURFACE) return "platform";
                } else if (start.getPieces().getFirst() instanceof AcidLabyrinth.Piece maze && maze.inside(pos)) {
                    LabyrinthVisits.get(world).enter(key);
                    return "labyrinth";
                }
            }
        }
        return null;
    }
}
