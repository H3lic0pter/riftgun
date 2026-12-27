package dev.riftgun.adventure.structure;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Rotation;

/** Natural platforms are anchored at chunk centre (8,8). Keep marker order inside each chunk. */
final class PlatformSlices {
    private static volatile PlatformSlices cached;
    private final BuildTemplate source;
    private final Map<Rotation, Map<Long, List<BuildTemplate.Cell>>> rotations = new EnumMap<>(Rotation.class);

    private PlatformSlices(BuildTemplate template) {
        source = template;
        for (var turn : Rotation.values()) {
            Map<Long, List<BuildTemplate.Cell>> chunks = new HashMap<>();
            for (var cell : template.cells()) {
                var offset = cell.offset().rotate(turn);
                long key = key((offset.getX()+8)>>4, (offset.getZ()+8)>>4);
                chunks.computeIfAbsent(key, ignored -> new ArrayList<>()).add(cell);
            }
            chunks.replaceAll((key, cells) -> List.copyOf(cells));
            rotations.put(turn, chunks);
        }
    }

    private static long key(int x, int z) {
        return ((long)x << 32) | (z & 0xffffffffL);
    }

    private static synchronized PlatformSlices prepare(BuildTemplate template) {
        if (cached == null || cached.source != template) cached = new PlatformSlices(template);
        return cached;
    }

    static List<BuildTemplate.Cell> cells(BuildTemplate template, Rotation turn, BlockPos deck, ChunkPos chunk) {
        if ((deck.getX() & 15) != 8 || (deck.getZ() & 15) != 8) return template.cells();
        var index = cached;
        if (index == null || index.source != template) index = prepare(template);
        long key = key((chunk.getMinBlockX() - deck.getX() + 8) >> 4,
                       (chunk.getMinBlockZ() - deck.getZ() + 8) >> 4);
        return index.rotations.get(turn).getOrDefault(key, List.of());
    }
}
