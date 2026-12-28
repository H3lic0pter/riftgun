package dev.riftgun.adventure;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfSystemProperty(named="riftgun.node",matches="1[.]21[.]1")
class ScorchedRelicLootTest {
    private static final Path ROOT=Path.of("versions/1.21.1/src/main/resources/data/riftgun/loot_table/chests/scorched");
    private static JsonObject table(String name) throws IOException {
        return JsonParser.parseString(Files.readString(ROOT.resolve(name+".json"))).getAsJsonObject();
    }
    private static void roll(String table,String target,double expected) throws IOException {
        int count=0;
        for(var element:table(table).getAsJsonArray("pools")) {
            var pool=element.getAsJsonObject();
            for(var entry:pool.getAsJsonArray("entries")) {
                var e=entry.getAsJsonObject();
                if (!e.has("value") || !e.get("value").getAsString().equals("riftgun:chests/scorched/"+target)) continue;
                count++;
                assertEquals(1,pool.get("rolls").getAsInt());
                var gate=pool.getAsJsonArray("conditions").get(0).getAsJsonObject();
                assertEquals("minecraft:random_chance",gate.get("condition").getAsString());
                assertEquals(expected,gate.get("chance").getAsDouble(),1e-6);
            }
        }
        assertEquals(1,count,table+" "+target);
    }

    @Test void mapRollsAreIndependentAndOnlyTheFirstCabinetHasThem() throws IOException {
        roll("camp","survey",.01);
        roll("deserted_camp","survey",.01);
        roll("camp","lighthouse_map",.20);
        roll("deserted_camp","lighthouse_map",.15);
        roll("unfinished","lighthouse_map",.10);
        for(String id:new String[]{"camp_supplies","deserted_camp_supplies","unfinished_supplies","keeper","maintenance","lantern"}) {
            assertFalse(table(id).toString().contains("lighthouse_map"));
            assertFalse(table(id).toString().contains("/survey"));
        }
    }
    @Test void firstWaterVaultGuaranteesOneReservoirMap() throws IOException {
        var pools=table("vault_water").getAsJsonArray("pools");
        int count=0;
        for(var element:pools) {
            var pool=element.getAsJsonObject();
            if(!pool.toString().contains("riftgun:chests/scorched/survey")) continue;
            count++;
            assertFalse(pool.has("conditions"));
            assertEquals(1,pool.get("rolls").getAsInt());
            assertEquals(1,pool.getAsJsonArray("entries").size());
        }
        assertEquals(1,count);
    }

    @Test void keeperOnlyHasTenPercentFireResistance() throws IOException {
        var pools=table("keeper").getAsJsonArray("pools");
        var potion=pools.get(pools.size()-1).getAsJsonObject();
        assertEquals(.1,potion.getAsJsonArray("conditions").get(0).getAsJsonObject().get("chance").getAsDouble());
        assertTrue(potion.toString().contains("minecraft:fire_resistance"));
    }
}
