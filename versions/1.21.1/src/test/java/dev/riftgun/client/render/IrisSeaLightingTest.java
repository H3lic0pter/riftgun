package dev.riftgun.client.render;

import java.util.Properties;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class IrisSeaLightingTest {
    @Test
    void extendsPackSpecificNetherRouteWithoutChangingSource() {
        Properties pack = new Properties();
        pack.setProperty("dimension.world0", "*");
        pack.setProperty("dimension.hot", "minecraft:the_nether\tminecraft:nether");
        Properties result = IrisSeaLighting.withNetherLighting(pack);
        assertEquals("minecraft:the_nether\tminecraft:nether riftgun:corrosive_sea", result.getProperty("dimension.hot"));
        assertEquals("*", result.getProperty("dimension.world0"));
        assertEquals("minecraft:the_nether\tminecraft:nether", pack.getProperty("dimension.hot"));
        assertSame(result, IrisSeaLighting.withNetherLighting(result));
    }

    @Test
    void preservesExplicitSeaRoute() {
        Properties pack = new Properties();
        pack.setProperty("dimension.world-1", "minecraft:the_nether");
        pack.setProperty("dimension.custom", "example:other  riftgun:corrosive_sea");
        assertSame(pack, IrisSeaLighting.withNetherLighting(pack));
    }

    @Test
    void leavesPacksWithoutNetherRouteAlone() {
        Properties pack = new Properties();
        pack.setProperty("dimension.world0", "*");
        pack.setProperty("unrelated", "minecraft:the_nether");
        assertSame(pack, IrisSeaLighting.withNetherLighting(pack));
    }
}
