package dev.riftgun.adventure;

import com.google.gson.JsonParser;
import dev.riftgun.adventure.structure.ScorchedLibrary;
import dev.riftgun.scorched.worldgen.settlement.Network;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ScorchedResourcesTest {
    private static final Path LOOT=Path.of("versions",System.getProperty("riftgun.node"),
        "src/main/resources/data/riftgun/loot_table/chests/scorched");

    @Test void editorOnlyOffersInstalledTables() {
        for (String id:ScorchedLibrary.TABLES)
            assertTrue(Files.isRegularFile(LOOT.resolve(id+".json")),id);
        assertTrue(ScorchedLibrary.TABLES.contains("outpost"));
    }

    @Test void mapsUseIncrementalPreviews() throws IOException {
        for (String name:List.of("outpost","survey","lighthouse_map")) {
            var file=LOOT.resolve(name+".json");
            if (!Files.exists(file) && !name.equals("outpost")) continue;
            String text=Files.readString(file);
            assertTrue(text.contains("riftgun:scorched_map"),name);
            assertFalse(text.contains("minecraft:exploration_map"),name);
        }
    }

    @Test void digCellsTileWithoutGaps() throws IOException {
        for (String name:List.of("stone_passage","settlement_mine")) {
            var file=Path.of("src/main/resources/data/riftgun/worldgen/structure_set",name+".json");
            var grid=JsonParser.parseString(Files.readString(file)).getAsJsonObject().getAsJsonObject("placement");
            int spacing=grid.get("spacing").getAsInt();
            assertEquals(Network.CELL,16*spacing);
            assertEquals(spacing-1,grid.get("separation").getAsInt());
        }
    }
}
