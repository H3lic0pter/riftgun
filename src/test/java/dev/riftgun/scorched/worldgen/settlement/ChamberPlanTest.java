package dev.riftgun.scorched.worldgen.settlement;

import java.util.Random;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ChamberPlanTest {
    @Test void reproducibleTerracesAndClearCentralAxes() {
        Random seeds = new Random(473);
        int[] sizes = new int[3];
        for (int i = 0; i < 180; i++) {
            var plan = new ChamberPlan(seeds.nextLong());
            var restored = new ChamberPlan(plan.seed);
            int size = plan.size.ordinal();
            sizes[size]++;
            assertTrue(plan.pillarCount() >= new int[]{0, 2, 4}[size]);
            assertNull(plan.column(plan.radius + 1, 0));
            for (int x = -plan.radius; x <= plan.radius; x++) {
                for (int z = -plan.radius; z <= plan.radius; z += 3) {
                    var c = plan.column(x, z);
                    assertEquals(c, restored.column(x, z));
                    if (c != null) assertTrue(c.floor() >= 0 && c.roof() <= plan.height && c.roof() - c.floor() >= 5);
                }
                if (Math.abs(x) <= plan.radius * 0.65) {
                    assertNotNull(plan.column(x, 0));
                    assertNotNull(plan.column(0, x));
                }
            }
            assertEquals(0, plan.column(0, 0).floor());
        }
        for (int count : sizes) assertTrue(count > 0);
    }
}
