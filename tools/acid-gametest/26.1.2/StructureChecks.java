package dev.riftgun.adventure.structure;

import dev.riftgun.acid.CorrosiveSea;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntitySpawnReason;

public final class StructureChecks {
    public static void run(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var sea = server.getLevel(CorrosiveSea.KEY);
        var platform = BuildTemplate.platform(server.getResourceManager());
        helper.assertTrue(!platform.cells().isEmpty(), "Missing platform");
        try {
            for (long seed = 0; seed < 8; seed++) {
                var maze = new LabyrinthPlan(server, seed, false, false).template();
                helper.assertTrue(!maze.cells().isEmpty(), "Missing labyrinth");
                helper.assertTrue(!maze.guards().isEmpty(), "Missing guards");
            }
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
        var guard = Industry.DROWNED.get().create(sea, EntitySpawnReason.STRUCTURE);
        helper.assertTrue(guard != null && guard.getMaxHealth() == 20, "Guard health");
        helper.assertTrue(Industry.FISH.get().create(sea, EntitySpawnReason.TRIGGERED) != null, "Silverfish");
        helper.succeed();
    }
}
