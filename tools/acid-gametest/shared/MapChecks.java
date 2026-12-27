package dev.riftgun.adventure.structure;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Rotation;

public final class MapChecks {
    public static void run(ServerLevel sea) {
        var template = BuildTemplate.platform(sea.getServer().getResourceManager());
        var deck = new BlockPos(-8, PlatformPlan.DECK_Y, 8);
        for (var rotation : Rotation.values()) {
            int count = 0;
            for (int x=-2;x<=0;x++) for (int z=-1;z<=1;z++) {
                var chunk = new ChunkPos(x,z);
                var slice = PlatformSlices.cells(template, rotation, deck, chunk);
                for (var cell : slice) {
                    var pos = deck.offset(cell.offset().rotate(rotation));
                    if ((pos.getX()>>4)!=x || (pos.getZ()>>4)!=z) throw new AssertionError("wrong chunk");
                }
                count += slice.size();
            }
            if (count != template.cells().size()) throw new AssertionError("missing template cells");
        }
        var map = net.minecraft.world.item.MapItem.create(sea, 1024, 1024, (byte) 2, true, true);
        var id = java.util.Objects.requireNonNull(map.get(net.minecraft.core.component.DataComponents.MAP_ID));
        var data = java.util.Objects.requireNonNull(sea.getMapData(id));
        var charts = new LabyrinthMap.Charts();
        charts.enqueue(id);
        long elapsed = 0;
        int batches = 0;
        while (data.colors[data.colors.length - 1] == 0 && batches < 128) {
            long started = System.nanoTime();
            charts.draw(sea);
            elapsed += System.nanoTime() - started;
            batches++;
        }
        for (byte color : data.colors) if (color == 0) throw new AssertionError("missing map pixel");
        System.out.println("Stress draw 128x128: " + elapsed/1000 + " us in " + batches + " batches");

        for (int run = 0; run < 2; run++) {
            long start = System.nanoTime();
            int found = 0;
            for (int i = 1; i <= 8; i++)
                if (LabyrinthMap.locateCandidate(sea, new BlockPos(8000*i, 71, 1024)).isPresent()) found++;
            if (found == 0) throw new AssertionError("map search returned no candidates");
            System.out.println("Stress 8 map lookups pass " + run + ": " + (System.nanoTime()-start)/1000 + " us, found " + found);
        }
    }
}
